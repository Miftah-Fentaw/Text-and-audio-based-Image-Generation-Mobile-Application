"""Which models the app may use right now."""
from fastapi import HTTPException, status
from sqlalchemy import select
from sqlalchemy.orm import Session

from ai import providers
from ai.catalog import CATALOG, ModelSpec
from config import settings
from models import AiModel


def sync_catalog(db: Session) -> None:
    """Copies ai/catalog.py into ai_models. Keeps is_enabled, which may have been changed by hand."""
    rows = {row.id: row for row in db.scalars(select(AiModel))}
    for order, spec in enumerate(CATALOG):
        row = rows.get(spec.id)
        if row is None:
            row = AiModel(id=spec.id, is_enabled=True)
            db.add(row)
        row.provider = spec.provider
        row.provider_model = spec.provider_model
        row.name = spec.name
        row.description = spec.description
        row.speed = spec.speed
        row.aspect_ratios = list(spec.aspect_ratios)
        row.supports_negative_prompt = spec.supports_negative_prompt
        row.sort_order = order
    db.commit()


def spec_of(row: AiModel) -> ModelSpec:
    return ModelSpec(
        id=row.id, provider=row.provider, provider_model=row.provider_model, name=row.name,
        description=row.description, speed=row.speed, aspect_ratios=list(row.aspect_ratios or []),
        supports_negative_prompt=row.supports_negative_prompt,
    )


def listed(db: Session) -> list[AiModel]:
    """Every model the app shows, set up or not, in catalog order. A model taken out of ai/catalog.py
    keeps its row, so older images still name it, but isn't offered."""
    ids = [spec.id for spec in CATALOG]
    return list(db.scalars(select(AiModel).where(AiModel.is_enabled.is_(True), AiModel.id.in_(ids))
                           .order_by(AiModel.sort_order)))


def available(db: Session) -> list[AiModel]:
    """The models that can make images now: their provider is set up in .env."""
    return [row for row in listed(db) if providers.is_available(row.provider)]


def default(models: list[AiModel]) -> AiModel | None:
    chosen = next((row for row in models if row.id == settings.DEFAULT_MODEL), None)
    return chosen or (models[0] if models else None)


def resolve(db: Session, model_id: str | None) -> AiModel:
    """The model to use for a request. Says clearly when it can't be used."""
    models = available(db)
    if not models:
        raise HTTPException(
            status.HTTP_503_SERVICE_UNAVAILABLE,
            "No image models are set up on the server yet. Add a provider key to backend/.env.",
        )
    if not model_id:
        return default(models)
    chosen = next((row for row in models if row.id == model_id), None)
    if chosen is None:
        row = db.get(AiModel, model_id)
        if row is not None and row.is_enabled:
            raise HTTPException(status.HTTP_400_BAD_REQUEST,
                                f"{row.name} isn't set up on the server yet. Pick another model.")
        raise HTTPException(status.HTTP_400_BAD_REQUEST, "That model isn't available any more. Pick another one.")
    return chosen
