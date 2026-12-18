"""Explore: public images, with their prompts, from everyone."""
import uuid
from datetime import datetime
from typing import Literal

from fastapi import APIRouter, Depends, HTTPException, Query, Request, status
from sqlalchemy import and_, exists, func, or_, select, update
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session, joinedload

from auth import current_user
from config import settings
from database import get_db
from models import COMPLETED, PUBLIC, Favorite, Generation, Report, User
from schemas import (
    FeedPage,
    ProfileOut,
    PublicImageOut,
    ReportedList,
    ReportedOut,
    ReportIn,
    decode_cursor,
    encode_cursor,
    favorite_ids,
    public_image_out,
)

router = APIRouter(prefix="/api", tags=["explore"])


def in_feed():
    """Images anyone may see."""
    return and_(Generation.visibility == PUBLIC, Generation.status == COMPLETED, Generation.is_hidden.is_(False))


def _matches(query: str):
    """Every word has to be in the prompt."""
    words = [word for word in query.lower().split() if word][:8]
    return and_(*(Generation.prompt.ilike(f"%{word}%") for word in words)) if words else None


def _page(db: Session, user: User, request: Request, query, limit: int, cursor: str | None,
          sort: str) -> FeedPage:
    query = query.options(joinedload(Generation.user), joinedload(Generation.model))
    if sort == "new":
        after = decode_cursor(cursor, 2)
        if after:
            published_at, last_id = datetime.fromisoformat(after[0]), uuid.UUID(after[1])
            query = query.where(or_(
                Generation.published_at < published_at,
                and_(Generation.published_at == published_at, Generation.id < last_id),
            ))
        query = query.order_by(Generation.published_at.desc(), Generation.id.desc())
        offset = 0
    else:
        after = decode_cursor(cursor, 1)
        offset = int(after[0]) if after and after[0].isdigit() else 0
        query = query.offset(offset)

    rows = list(db.scalars(query.limit(limit + 1)).unique())
    more = len(rows) > limit
    rows = rows[:limit]
    favorites = favorite_ids(db, user, (row.id for row in rows))
    next_cursor = None
    if more and sort == "new":
        next_cursor = encode_cursor(rows[-1].published_at.isoformat(), str(rows[-1].id))
    elif more:
        next_cursor = encode_cursor(str(offset + limit))
    return FeedPage(items=[public_image_out(row, request, favorites, user) for row in rows], next_cursor=next_cursor)


@router.get("/feed", response_model=FeedPage)
def get_feed(
    request: Request,
    sort: Literal["new", "top", "liked"] = "new",
    q: str | None = Query(None, max_length=100),
    user_id: uuid.UUID | None = None,
    limit: int = Query(30, ge=1, le=60),
    cursor: str | None = None,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> FeedPage:
    """sort=new: newest first. top: most liked first. liked: the ones this user gave a heart, latest heart first.
    user_id: only one person's images. q: words that have to be in the prompt.
    Images this user reported are left out for them."""
    reported = exists().where(Report.generation_id == Generation.id, Report.reporter_id == user.id)
    query = select(Generation).where(in_feed(), ~reported)
    if user_id is not None:
        query = query.where(Generation.user_id == user_id)
    if q and _matches(q) is not None:
        query = query.where(_matches(q))
    if sort == "top":
        query = query.order_by(Generation.favorite_count.desc(), Generation.published_at.desc(), Generation.id.desc())
    elif sort == "liked":
        query = (query.join(Favorite, and_(Favorite.generation_id == Generation.id, Favorite.user_id == user.id))
                 .order_by(Favorite.created_at.desc(), Generation.id.desc()))
    return _page(db, user, request, query, limit, cursor, sort)


@router.get("/feed/{generation_id}", response_model=PublicImageOut)
def get_public_image(
    generation_id: uuid.UUID,
    request: Request,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> PublicImageOut:
    generation = db.get(Generation, generation_id)
    mine = generation is not None and generation.user_id == user.id
    if generation is None or not (generation.in_feed or (mine and generation.status == COMPLETED)):
        raise HTTPException(status.HTTP_404_NOT_FOUND, "This image isn't shared any more.")
    return public_image_out(generation, request, favorite_ids(db, user, [generation.id]), user)


@router.post("/feed/{generation_id}/report", status_code=status.HTTP_204_NO_CONTENT)
def report_image(
    generation_id: uuid.UUID,
    payload: ReportIn,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> None:
    generation = db.get(Generation, generation_id)
    if generation is None or not generation.in_feed:
        raise HTTPException(status.HTTP_404_NOT_FOUND, "This image isn't shared any more.")
    if generation.user_id == user.id:
        raise HTTPException(status.HTTP_400_BAD_REQUEST, "You can't report your own image. Make it private instead.")
    db.add(Report(generation_id=generation.id, reporter_id=user.id, reason=payload.reason,
                  details=(payload.details or "").strip() or None))
    try:
        db.flush()
    except IntegrityError:
        # Reported before by this user: once is enough
        db.rollback()
        return
    db.execute(update(Generation).where(Generation.id == generation.id)
               .values(report_count=Generation.report_count + 1))
    db.refresh(generation)
    if settings.REPORTS_TO_HIDE > 0 and generation.report_count >= settings.REPORTS_TO_HIDE:
        generation.is_hidden = True
    db.commit()


@router.delete("/feed/{generation_id}/report", status_code=status.HTTP_204_NO_CONTENT)
def take_back_report(
    generation_id: uuid.UUID,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> None:
    """The image shows in Explore for this user again. An image already hidden by reports stays hidden."""
    report = db.scalar(select(Report).where(Report.generation_id == generation_id, Report.reporter_id == user.id))
    if report is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, "You haven't reported this image.")
    db.delete(report)
    db.execute(update(Generation).where(Generation.id == generation_id, Generation.report_count > 0)
               .values(report_count=Generation.report_count - 1))
    db.commit()


@router.get("/reports", response_model=ReportedList)
def get_reported(
    request: Request,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> ReportedList:
    """The public images this user reported, newest report first. Images made private since are left out."""
    rows = list(db.execute(
        select(Report, Generation)
        .join(Generation, Generation.id == Report.generation_id)
        .options(joinedload(Generation.user), joinedload(Generation.model))
        .where(Report.reporter_id == user.id, Generation.visibility == PUBLIC, Generation.status == COMPLETED)
        .order_by(Report.created_at.desc(), Report.id.desc())
        .limit(100)
    ).unique())
    favorites = favorite_ids(db, user, (image.id for _, image in rows))
    return ReportedList(items=[
        ReportedOut(image=public_image_out(image, request, favorites, user), reason=report.reason,
                    reported_at=report.created_at)
        for report, image in rows
    ])


@router.get("/users/{user_id}", response_model=ProfileOut)
def get_profile(
    user_id: uuid.UUID,
    _: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> ProfileOut:
    """What anyone can see about a person who shares images."""
    person = db.get(User, user_id)
    if person is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, "This person isn't here any more.")
    count, hearts = db.execute(
        select(func.count(Generation.id), func.coalesce(func.sum(Generation.favorite_count), 0))
        .where(Generation.user_id == user_id, in_feed())
    ).one()
    return ProfileOut(id=person.id, name=person.name, avatar_url=person.avatar_url, public_images=count,
                      favorites_received=hearts, joined_at=person.created_at)
