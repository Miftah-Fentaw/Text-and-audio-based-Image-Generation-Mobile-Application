from datetime import datetime
from typing import Literal
from uuid import UUID

from pydantic import BaseModel, ConfigDict, Field


class TextPromptRequest(BaseModel):
    prompt: str = Field(..., min_length=1, description="Text prompt for image generation")


class GenerationResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: UUID
    prompt_text: str
    input_type: Literal["text", "audio"]
    image_url: str | None = None
    status: Literal["pending", "processing", "completed", "failed"]
    error_message: str | None = None
    created_at: datetime


class HistoryResponse(BaseModel):
    items: list[GenerationResponse]
