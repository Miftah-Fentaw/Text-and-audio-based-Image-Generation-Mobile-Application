"""Making an image after the request has been answered.

The request adds a pending row and returns at once; the app then asks for the row until it is
completed or failed. This runs in FastAPI's background tasks, in the same process. Rows that
were unfinished when the server stopped are marked as failed on the next start.
"""
import logging
import uuid

from sqlalchemy import update
from sqlalchemy.orm import Session

import database
import storage
from ai import providers, transcription
from ai.images import image_info
from ai.providers import GenerationError, ImageRequest
from models import CANCELLED, COMPLETED, FAILED, PENDING, PROCESSING, PUBLIC, UNFINISHED, Generation, now
from services.content import style_words
from services.models import spec_of
from styles import apply_style, closest_ratio

log = logging.getLogger(__name__)

MAX_PROMPT = 1000


def _reload(db: Session, generation_id: uuid.UUID) -> Generation | None:
    """The row as it is now: the user may have cancelled or deleted it meanwhile."""
    return db.get(Generation, generation_id, populate_existing=True)


def run(generation_id: uuid.UUID, audio: bytes | None = None, filename: str | None = None,
        content_type: str | None = None) -> None:
    db = database.SessionLocal()
    try:
        _run(db, generation_id, audio, filename, content_type)
    except GenerationError as e:
        _fail(db, generation_id, str(e))
    except Exception:
        log.exception("Generation %s failed", generation_id)
        _fail(db, generation_id, "Something went wrong while making the image. Try again.")
    finally:
        db.close()


def _run(db: Session, generation_id: uuid.UUID, audio: bytes | None, filename: str | None,
         content_type: str | None) -> None:
    generation = _reload(db, generation_id)
    if generation is None or generation.status != PENDING:
        return
    generation.status = PROCESSING
    generation.started_at = now()
    db.commit()

    if audio is not None:
        words = transcription.transcribe(audio, filename or "prompt.m4a", content_type or "audio/mp4")
        generation = _reload(db, generation_id)
        if generation is None or generation.status == CANCELLED:
            return
        generation.prompt = words[:MAX_PROMPT]
        db.commit()

    model = generation.model
    if model is None:
        raise GenerationError("The model of this image isn't available any more. Pick another one.")
    final_prompt = apply_style(generation.prompt, style_words(db, generation.style))
    generation.final_prompt = final_prompt
    db.commit()

    request = ImageRequest(
        prompt=final_prompt,
        negative_prompt=generation.negative_prompt if model.supports_negative_prompt else None,
        aspect_ratio=closest_ratio(generation.aspect_ratio, model.aspect_ratios or []),
    )
    data = providers.generate(spec_of(model), request)
    image_format, _, _ = image_info(data)
    if image_format == "bin":
        raise GenerationError("The model returned something that isn't an image.")

    generation = _reload(db, generation_id)
    if generation is None or generation.status == CANCELLED:
        return
    store = storage.backend()
    stored = store.save(str(generation.id), data, image_format)

    generation = _reload(db, generation_id)
    if generation is None or generation.status == CANCELLED:
        # Cancelled or deleted while uploading
        storage.delete_quietly(store.name, stored.public_id)
        return
    generation.storage = store.name
    generation.image_public_id = stored.public_id
    generation.image_format = stored.image_format
    generation.width = stored.width
    generation.height = stored.height
    generation.image_bytes = stored.size
    generation.status = COMPLETED
    generation.error_message = None
    generation.completed_at = now()
    if generation.visibility == PUBLIC and generation.published_at is None:
        generation.published_at = generation.completed_at
    db.commit()


def _fail(db: Session, generation_id: uuid.UUID, message: str) -> None:
    db.rollback()
    generation = _reload(db, generation_id)
    if generation is None or generation.status in (CANCELLED, COMPLETED):
        return
    generation.status = FAILED
    generation.error_message = message
    generation.completed_at = now()
    db.commit()


def recover_unfinished(db: Session) -> int:
    """Marks images that were being made when the server stopped as failed."""
    result = db.execute(
        update(Generation)
        .where(Generation.status.in_(UNFINISHED))
        .values(status=FAILED, error_message="The server restarted before this image was finished. Try again.",
                completed_at=now())
    )
    db.commit()
    return result.rowcount or 0
