from uuid import UUID

from fastapi import APIRouter, Depends, File, HTTPException, UploadFile
from sqlalchemy import select
from sqlalchemy.orm import Session

from database import get_db
from models import Generation
from schemas import GenerationResponse, HistoryResponse, TextPromptRequest

router = APIRouter(prefix="/api", tags=["generations"])


@router.post("/generate/text", response_model=GenerationResponse)
def generate_from_text(
    payload: TextPromptRequest,
    db: Session = Depends(get_db),
) -> Generation:
    generation = Generation(
        prompt_text=payload.prompt.strip(),
        input_type="text",
        status="pending",
    )
    db.add(generation)
    db.commit()
    db.refresh(generation)
    # TODO: Trigger background image generation provider & update image_url/status
    return generation


@router.post("/generate/audio", response_model=GenerationResponse)
async def generate_from_audio(
    audio_file: UploadFile = File(...),
    db: Session = Depends(get_db),
) -> Generation:
    # TODO: Save/upload audio_file, transcribe audio to prompt_text, and trigger image generation
    generation = Generation(
        prompt_text="Voice prompt",
        input_type="audio",
        status="pending",
    )
    db.add(generation)
    db.commit()
    db.refresh(generation)
    return generation


@router.get("/generations/{generation_id}", response_model=GenerationResponse)
def get_generation(
    generation_id: UUID,
    db: Session = Depends(get_db),
) -> Generation:
    generation = db.get(Generation, generation_id)
    if generation is None:
        raise HTTPException(status_code=404, detail="Generation not found")
    return generation


@router.get("/history", response_model=HistoryResponse)
def get_history(db: Session = Depends(get_db)) -> HistoryResponse:
    stmt = select(Generation).order_by(Generation.created_at.desc())
    items = list(db.scalars(stmt).all())
    return HistoryResponse(items=items)
