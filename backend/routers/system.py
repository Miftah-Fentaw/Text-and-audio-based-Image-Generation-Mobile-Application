"""The health check, and the models: every one, with whether it can be chosen."""
from fastapi import APIRouter, Depends
from sqlalchemy import text
from sqlalchemy.orm import Session

import storage
from ai import transcription
from ai.providers import is_available, provider_label, setting_for
from auth import current_user
from database import get_db
from models import User
from schemas import ModelOut, ModelsOut
from services import models as model_service

router = APIRouter(tags=["system"])


@router.get("/")
def read_root(db: Session = Depends(get_db)) -> dict:
    db.execute(text("SELECT 1"))
    count = len(model_service.available(db))
    return {
        "status": "online",
        "database": "connected",
        "storage": storage.CLOUDINARY if storage.cloudinary_is_set_up() else storage.LOCAL,
        "models": count,
        "voice": transcription.service() is not None,
        "message": f"Mint server is running with {count} image model{'s' if count != 1 else ''}.",
    }


@router.get("/api/models", response_model=ModelsOut)
def list_models(_: User = Depends(current_user), db: Session = Depends(get_db)) -> ModelsOut:
    listed = model_service.listed(db)
    chosen = model_service.default(model_service.available(db))
    items = []
    for row in listed:
        ready = is_available(row.provider)
        items.append(ModelOut(
            id=row.id, name=row.name, description=row.description, provider=provider_label(row.provider),
            speed=row.speed, aspect_ratios=list(row.aspect_ratios or []),
            supports_negative_prompt=row.supports_negative_prompt,
            available=ready, needs=None if ready else setting_for(row.provider),
        ))
    # The ones that can be chosen first, each group in catalog order
    items.sort(key=lambda item: not item.available)
    return ModelsOut(
        items=items,
        default=chosen.id if chosen else None,
        voice=transcription.service() is not None,
    )
