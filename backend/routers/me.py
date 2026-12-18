"""The signed in user's own account."""
import uuid
from datetime import datetime, timedelta

from fastapi import APIRouter, Depends, Query, Request, status
from sqlalchemy import and_, func, or_, select, update
from sqlalchemy.orm import Session

import storage
from auth import current_user, delete_supabase_user
from config import settings
from database import get_db
from models import CANCELLED, COMPLETED, FAILED, PUBLIC, Favorite, Generation, User, now
from schemas import (
    ActivityOut,
    ActivityPage,
    AuthorOut,
    LimitsOut,
    MeOut,
    MeUpdate,
    StatsOut,
    decode_cursor,
    encode_cursor,
    image_urls,
)

router = APIRouter(prefix="/api", tags=["account"])


def me_out(db: Session, user: User) -> MeOut:
    mine = select(func.count()).select_from(Generation).where(Generation.user_id == user.id)
    done = mine.where(Generation.status == COMPLETED)
    return MeOut(
        id=user.id,
        name=user.name,
        email=user.email,
        avatar_url=user.avatar_url,
        is_anonymous=user.is_anonymous,
        default_visibility=user.default_visibility,
        created_at=user.created_at,
        stats=StatsOut(
            images=db.scalar(done),
            public_images=db.scalar(done.where(Generation.visibility == PUBLIC)),
            favorites=db.scalar(select(func.count()).select_from(Favorite).where(Favorite.user_id == user.id)),
            spoken=db.scalar(done.where(Generation.input_type == "audio")),
        ),
        limits=LimitsOut(
            daily=settings.DAILY_IMAGE_LIMIT,
            used_today=db.scalar(mine.where(Generation.created_at >= now() - timedelta(days=1),
                                            Generation.status.notin_((FAILED, CANCELLED)))),
        ),
    )


@router.get("/me", response_model=MeOut)
def get_me(user: User = Depends(current_user), db: Session = Depends(get_db)) -> MeOut:
    return me_out(db, user)


@router.patch("/me", response_model=MeOut)
def update_me(payload: MeUpdate, user: User = Depends(current_user), db: Session = Depends(get_db)) -> MeOut:
    if payload.name is not None:
        user.name = payload.name
    if payload.default_visibility is not None:
        user.default_visibility = payload.default_visibility
    db.commit()
    return me_out(db, user)


@router.get("/me/activity", response_model=ActivityPage)
def get_activity(
    request: Request,
    limit: int = Query(30, ge=1, le=60),
    cursor: str | None = None,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> ActivityPage:
    """Hearts other people gave the user's images, newest first. The user's own hearts are left out."""
    query = (
        select(Favorite, Generation, User)
        .join(Generation, Generation.id == Favorite.generation_id)
        .join(User, User.id == Favorite.user_id)
        .where(Generation.user_id == user.id, Favorite.user_id != user.id, Generation.status == COMPLETED)
    )
    after = decode_cursor(cursor, 3)
    if after:
        at, image_id, by_id = datetime.fromisoformat(after[0]), uuid.UUID(after[1]), uuid.UUID(after[2])
        query = query.where(or_(
            Favorite.created_at < at,
            and_(Favorite.created_at == at, Favorite.generation_id < image_id),
            and_(Favorite.created_at == at, Favorite.generation_id == image_id, Favorite.user_id < by_id),
        ))
    query = query.order_by(Favorite.created_at.desc(), Favorite.generation_id.desc(), Favorite.user_id.desc())
    rows = list(db.execute(query.limit(limit + 1)))
    more = len(rows) > limit
    rows = rows[:limit]
    items = []
    for heart, image, person in rows:
        _, thumbnail_url = image_urls(image, request)
        items.append(ActivityOut(
            image_id=image.id,
            prompt=image.prompt,
            thumbnail_url=thumbnail_url or "",
            is_public=image.visibility == PUBLIC,
            by=AuthorOut(id=person.id, name=person.name, avatar_url=person.avatar_url),
            at=heart.created_at,
        ))
    next_cursor = None
    if more:
        last = rows[-1][0]
        next_cursor = encode_cursor(last.created_at.isoformat(), str(last.generation_id), str(last.user_id))
    return ActivityPage(items=items, next_cursor=next_cursor)


@router.delete("/me", status_code=status.HTTP_204_NO_CONTENT)
def delete_me(user: User = Depends(current_user), db: Session = Depends(get_db)) -> None:
    """Deletes the account with all its images, hearts, saved ideas and reports."""
    stored = list(db.execute(select(Generation.storage, Generation.image_public_id)
                             .where(Generation.user_id == user.id)))
    # Hearts this user gave other people's images stop counting
    liked = select(Favorite.generation_id).where(Favorite.user_id == user.id)
    db.execute(update(Generation).where(Generation.id.in_(liked), Generation.user_id != user.id,
                                        Generation.favorite_count > 0)
               .values(favorite_count=Generation.favorite_count - 1))
    user_id = user.id
    db.delete(user)
    db.commit()
    for name, public_id in stored:
        storage.delete_quietly(name, public_id)
    delete_supabase_user(user_id)
