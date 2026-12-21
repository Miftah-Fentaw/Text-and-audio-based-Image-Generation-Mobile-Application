"""Making images and the user's own gallery."""
import uuid
from datetime import datetime, timedelta

from fastapi import APIRouter, BackgroundTasks, Depends, File, Form, HTTPException, Query, Request, UploadFile, status
from sqlalchemy import and_, func, or_, select
from sqlalchemy.orm import Session

import storage
from ai import transcription
from auth import current_user
from config import settings
from database import get_db
from models import CANCELLED, COMPLETED, FAILED, PENDING, PUBLIC, UNFINISHED, Generation, User, now
from schemas import (
    GenerationOut,
    GenerationPage,
    TextGenerationIn,
    VisibilityUpdate,
    decode_cursor,
    encode_cursor,
    favorite_ids,
    generation_out,
)
from services import generations as jobs
from services.models import resolve
from services.content import normalize_style
from styles import ASPECT_RATIOS

router = APIRouter(prefix="/api", tags=["generations"])


def _check_limits(db: Session, user: User) -> None:
    running = db.scalar(select(func.count()).select_from(Generation).where(
        Generation.user_id == user.id, Generation.status.in_(UNFINISHED)))
    if running >= settings.MAX_RUNNING_PER_USER:
        raise HTTPException(status.HTTP_429_TOO_MANY_REQUESTS,
                            f"{running} images are still being made. Wait for one to finish.")
    if settings.DAILY_IMAGE_LIMIT > 0:
        made = db.scalar(select(func.count()).select_from(Generation).where(
            Generation.user_id == user.id,
            Generation.created_at >= now() - timedelta(days=1),
            Generation.status.notin_((FAILED, CANCELLED)),
        ))
        if made >= settings.DAILY_IMAGE_LIMIT:
            raise HTTPException(status.HTTP_429_TOO_MANY_REQUESTS,
                                f"You've made {made} images in the last day, the most allowed. Try again later.")


def _own(db: Session, user: User, generation_id: uuid.UUID) -> Generation:
    generation = db.get(Generation, generation_id)
    if generation is None or generation.user_id != user.id:
        raise HTTPException(status.HTTP_404_NOT_FOUND, "This image isn't there any more.")
    return generation


def _answer(db: Session, user: User, generation: Generation, request: Request) -> GenerationOut:
    return generation_out(generation, request, favorite_ids(db, user, [generation.id]))


@router.post("/generate/text", response_model=GenerationOut, status_code=status.HTTP_202_ACCEPTED)
def generate_from_text(
    payload: TextGenerationIn,
    request: Request,
    background: BackgroundTasks,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> GenerationOut:
    model = resolve(db, payload.model)
    _check_limits(db, user)
    generation = Generation(
        user_id=user.id,
        model_id=model.id,
        input_type=payload.input_type,
        prompt=payload.prompt,
        negative_prompt=payload.negative_prompt,
        style=normalize_style(db, payload.style),
        aspect_ratio=payload.aspect_ratio,
        visibility=payload.visibility or user.default_visibility,
        status=PENDING,
    )
    db.add(generation)
    db.commit()
    background.add_task(jobs.run, generation.id)
    return _answer(db, user, generation, request)


@router.post("/generate/audio", response_model=GenerationOut, status_code=status.HTTP_202_ACCEPTED)
async def generate_from_audio(
    request: Request,
    background: BackgroundTasks,
    audio_file: UploadFile = File(...),
    style: str = Form("auto"),
    aspect_ratio: str = Form("1:1"),
    negative_prompt: str | None = Form(None),
    model: str | None = Form(None),
    visibility: str | None = Form(None),
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> GenerationOut:
    if transcription.service() is None:
        raise HTTPException(status.HTTP_503_SERVICE_UNAVAILABLE,
                            "Voice prompts aren't set up on the server. Type the prompt, "
                            "or let the phone turn speech into text in Settings.")
    if aspect_ratio not in ASPECT_RATIOS:
        raise HTTPException(status.HTTP_422_UNPROCESSABLE_CONTENT, "Pick one of the shapes " + ", ".join(ASPECT_RATIOS))
    if visibility not in (None, "", "private", "public"):
        raise HTTPException(status.HTTP_422_UNPROCESSABLE_CONTENT, "Visibility is private or public.")
    audio = await audio_file.read(settings.MAX_AUDIO_MB * 1024 * 1024 + 1)
    if len(audio) > settings.MAX_AUDIO_MB * 1024 * 1024:
        raise HTTPException(status.HTTP_413_REQUEST_ENTITY_TOO_LARGE, "The recording is too long.")
    if not audio:
        raise HTTPException(status.HTTP_422_UNPROCESSABLE_CONTENT, "The recording is empty.")

    chosen = resolve(db, model or None)
    _check_limits(db, user)
    generation = Generation(
        user_id=user.id,
        model_id=chosen.id,
        input_type="audio",
        prompt="",
        negative_prompt=(negative_prompt or "").strip()[:500] or None,
        style=normalize_style(db, style),
        aspect_ratio=aspect_ratio,
        visibility=visibility or user.default_visibility,
        status=PENDING,
    )
    db.add(generation)
    db.commit()
    # The recording stays in memory and is never stored
    background.add_task(jobs.run, generation.id, audio, audio_file.filename, audio_file.content_type)
    return _answer(db, user, generation, request)


@router.get("/generations/{generation_id}", response_model=GenerationOut)
def get_generation(
    generation_id: uuid.UUID,
    request: Request,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> GenerationOut:
    return _answer(db, user, _own(db, user, generation_id), request)


@router.post("/generations/{generation_id}/cancel", response_model=GenerationOut)
def cancel_generation(
    generation_id: uuid.UUID,
    request: Request,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> GenerationOut:
    generation = _own(db, user, generation_id)
    if generation.status in UNFINISHED:
        generation.status = CANCELLED
        generation.completed_at = now()
        db.commit()
    return _answer(db, user, generation, request)


@router.patch("/generations/{generation_id}", response_model=GenerationOut)
def change_visibility(
    generation_id: uuid.UUID,
    payload: VisibilityUpdate,
    request: Request,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> GenerationOut:
    generation = _own(db, user, generation_id)
    generation.visibility = payload.visibility
    if payload.visibility == PUBLIC and generation.status == COMPLETED and generation.published_at is None:
        generation.published_at = now()
    db.commit()
    return _answer(db, user, generation, request)


@router.delete("/generations/{generation_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_generation(
    generation_id: uuid.UUID,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> None:
    generation = _own(db, user, generation_id)
    stored = (generation.storage, generation.image_public_id)
    db.delete(generation)
    db.commit()
    storage.delete_quietly(*stored)


@router.get("/history", response_model=GenerationPage)
def get_history(
    request: Request,
    limit: int = Query(50, ge=1, le=100),
    cursor: str | None = None,
    status_filter: str | None = Query(None, alias="status"),
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
) -> GenerationPage:
    query = select(Generation).where(Generation.user_id == user.id)
    if status_filter:
        query = query.where(Generation.status == status_filter)
    after = decode_cursor(cursor, 2)
    if after:
        created_at, last_id = datetime.fromisoformat(after[0]), uuid.UUID(after[1])
        query = query.where(or_(
            Generation.created_at < created_at,
            and_(Generation.created_at == created_at, Generation.id < last_id),
        ))
    rows = list(db.scalars(query.order_by(Generation.created_at.desc(), Generation.id.desc()).limit(limit + 1)))
    more = len(rows) > limit
    rows = rows[:limit]
    favorites = favorite_ids(db, user, (row.id for row in rows))
    return GenerationPage(
        items=[generation_out(row, request, favorites) for row in rows],
        next_cursor=encode_cursor(rows[-1].created_at.isoformat(), str(rows[-1].id)) if more else None,
    )


@router.delete("/history", status_code=status.HTTP_204_NO_CONTENT)
def clear_history(user: User = Depends(current_user), db: Session = Depends(get_db)) -> None:
    rows = list(db.scalars(select(Generation).where(Generation.user_id == user.id)))
    stored = [(row.storage, row.image_public_id) for row in rows]
    for row in rows:
        db.delete(row)
    db.commit()
    for name, public_id in stored:
        storage.delete_quietly(name, public_id)
