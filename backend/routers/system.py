"""The health check, and the models the app can offer."""
from fastapi import APIRouter, Depends
from sqlalchemy import text
from sqlalchemy.orm import Session

import storage
from ai import transcription
from ai.providers import provider_label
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
        "message": f"Media Hub server is running with {count} image model{'s' if count != 1 else ''}.",
    }


@router.get("/api/models", response_model=ModelsOut)
def list_models(_: User = Depends(current_user), db: Session = Depends(get_db)) -> ModelsOut:
    models = model_service.available(db)
    chosen = model_service.default(models)
    return ModelsOut(
        items=[
            ModelOut(id=row.id, name=row.name, description=row.description, provider=provider_label(row.provider),
                     speed=row.speed, aspect_ratios=list(row.aspect_ratios or []),
                     supports_negative_prompt=row.supports_negative_prompt)
            for row in models
        ],
        default=chosen.id if chosen else None,
        voice=transcription.service() is not None,
    )
