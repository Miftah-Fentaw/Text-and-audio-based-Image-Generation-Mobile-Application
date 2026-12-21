"""What the API accepts and answers. docs/api.md in the Android app describes the same."""
import base64
import uuid
from collections.abc import Iterable
from datetime import datetime
from typing import Literal

from fastapi import HTTPException, Request, status
from pydantic import BaseModel, Field, field_validator
from sqlalchemy import select
from sqlalchemy.orm import Session

import storage
from ai.providers import provider_label
from models import COMPLETED, REPORT_REASONS, AiModel, Favorite, Generation, User
from styles import ASPECT_RATIOS

Visibility = Literal["private", "public"]


# Requests


class TextGenerationIn(BaseModel):
    prompt: str = Field(..., min_length=1, max_length=1000)
    negative_prompt: str | None = Field(None, max_length=500)
    style: str = "auto"
    aspect_ratio: str = "1:1"
    # The id of a model from GET /api/models. None uses the server's default.
    model: str | None = None
    # None uses the user's default_visibility
    visibility: Visibility | None = None
    # "audio" when the words were spoken and turned into text on the phone
    input_type: Literal["text", "audio"] = "text"

    @field_validator("prompt")
    @classmethod
    def prompt_has_words(cls, value: str) -> str:
        value = value.strip()
        if not value:
            raise ValueError("Write what the image should show.")
        return value

    @field_validator("negative_prompt")
    @classmethod
    def empty_is_none(cls, value: str | None) -> str | None:
        return value.strip() or None if value else None

    @field_validator("style")
    @classmethod
    def style_id(cls, value: str | None) -> str:
        # Checked against the styles table by the route; anything unknown becomes "auto" there
        return (value or "auto").strip()[:32] or "auto"

    @field_validator("aspect_ratio")
    @classmethod
    def known_ratio(cls, value: str) -> str:
        if value not in ASPECT_RATIOS:
            raise ValueError("Pick one of the shapes " + ", ".join(ASPECT_RATIOS) + ".")
        return value


class MeUpdate(BaseModel):
    name: str | None = Field(None, min_length=1, max_length=80)
    default_visibility: Visibility | None = None

    @field_validator("name")
    @classmethod
    def trimmed(cls, value: str | None) -> str | None:
        if value is None:
            return None
        value = value.strip()
        if not value:
            raise ValueError("Write a name.")
        return value


class VisibilityUpdate(BaseModel):
    visibility: Visibility


class ReportIn(BaseModel):
    reason: Literal[REPORT_REASONS]  # type: ignore[valid-type]
    details: str | None = Field(None, max_length=500)


# Answers


class ModelOut(BaseModel):
    id: str
    name: str
    description: str
    provider: str
    speed: str
    aspect_ratios: list[str]
    supports_negative_prompt: bool
    # Whether it can be chosen: its provider is set up in the server's .env
    available: bool
    # What the server's .env needs for it, such as "OPENAI_API_KEY". Null when it's set up.
    needs: str | None


class ModelsOut(BaseModel):
    # Every model, set up or not; only those with available=true can be chosen
    items: list[ModelOut]
    # The model used when a request names none, always one that is available
    default: str | None
    # Whether the server can turn recordings into words
    voice: bool


class ModelRef(BaseModel):
    id: str
    name: str
    provider: str


class AuthorOut(BaseModel):
    id: uuid.UUID
    name: str
    avatar_url: str | None


class GenerationOut(BaseModel):
    id: uuid.UUID
    status: str
    input_type: str
    # The user's words, without the style
    prompt: str
    negative_prompt: str | None
    style: str
    aspect_ratio: str
    model: ModelRef | None
    visibility: Visibility
    image_url: str | None
    thumbnail_url: str | None
    width: int | None
    height: int | None
    error_message: str | None
    favorite_count: int
    is_favorite: bool
    created_at: datetime
    completed_at: datetime | None
    published_at: datetime | None


class PublicImageOut(BaseModel):
    id: uuid.UUID
    prompt: str
    negative_prompt: str | None
    style: str
    aspect_ratio: str
    input_type: str
    model: ModelRef | None
    image_url: str
    thumbnail_url: str
    width: int | None
    height: int | None
    favorite_count: int
    is_favorite: bool
    is_mine: bool
    author: AuthorOut
    published_at: datetime | None


class GenerationPage(BaseModel):
    items: list[GenerationOut]
    # Pass as cursor for the next page. None on the last page.
    next_cursor: str | None


class FeedPage(BaseModel):
    items: list[PublicImageOut]
    next_cursor: str | None


class ActivityOut(BaseModel):
    """Someone gave one of the user's images a heart."""
    image_id: uuid.UUID
    prompt: str
    thumbnail_url: str
    is_public: bool
    by: AuthorOut
    at: datetime


class ActivityPage(BaseModel):
    items: list[ActivityOut]
    next_cursor: str | None


class ReportedOut(BaseModel):
    """A public image the user reported, which Explore leaves out for them."""
    image: PublicImageOut
    reason: str
    reported_at: datetime


class ReportedList(BaseModel):
    items: list[ReportedOut]


class StatsOut(BaseModel):
    images: int
    public_images: int
    favorites: int
    spoken: int


class LimitsOut(BaseModel):
    daily: int
    used_today: int


class MeOut(BaseModel):
    id: uuid.UUID
    name: str
    email: str | None
    avatar_url: str | None
    default_visibility: Visibility
    created_at: datetime
    stats: StatsOut
    limits: LimitsOut


class ProfileOut(BaseModel):
    id: uuid.UUID
    name: str
    avatar_url: str | None
    public_images: int
    favorites_received: int
    joined_at: datetime


class FavoriteOut(BaseModel):
    id: uuid.UUID
    is_favorite: bool
    favorite_count: int


class IdsOut(BaseModel):
    ids: list[str]


# Building answers


def absolute(url: str, request: Request) -> str:
    """Local storage gives paths; the app needs the whole address it reached the server at."""
    return str(request.base_url).rstrip("/") + url if url.startswith("/") else url


def image_urls(generation: Generation, request: Request) -> tuple[str | None, str | None]:
    if generation.status != COMPLETED or not generation.image_public_id:
        return None, None
    store = storage.backend(generation.storage)
    full = store.url(generation.image_public_id, generation.image_format)
    thumbnail = store.url(generation.image_public_id, generation.image_format, thumbnail=True)
    return absolute(full, request), absolute(thumbnail, request)


def model_ref(model: AiModel | None) -> ModelRef | None:
    if model is None:
        return None
    return ModelRef(id=model.id, name=model.name, provider=provider_label(model.provider))


def favorite_ids(db: Session, user: User, generation_ids: Iterable[uuid.UUID]) -> set[uuid.UUID]:
    ids = list(generation_ids)
    if not ids:
        return set()
    return set(db.scalars(
        select(Favorite.generation_id).where(Favorite.user_id == user.id, Favorite.generation_id.in_(ids))
    ))


def generation_out(generation: Generation, request: Request, favorites: set[uuid.UUID]) -> GenerationOut:
    image_url, thumbnail_url = image_urls(generation, request)
    return GenerationOut(
        id=generation.id,
        status=generation.status,
        input_type=generation.input_type,
        prompt=generation.prompt,
        negative_prompt=generation.negative_prompt,
        style=generation.style,
        aspect_ratio=generation.aspect_ratio,
        model=model_ref(generation.model),
        visibility=generation.visibility,
        image_url=image_url,
        thumbnail_url=thumbnail_url,
        width=generation.width,
        height=generation.height,
        error_message=generation.error_message,
        favorite_count=generation.favorite_count,
        is_favorite=generation.id in favorites,
        created_at=generation.created_at,
        completed_at=generation.completed_at,
        published_at=generation.published_at,
    )


def public_image_out(generation: Generation, request: Request, favorites: set[uuid.UUID],
                     viewer: User) -> PublicImageOut:
    image_url, thumbnail_url = image_urls(generation, request)
    author = generation.user
    return PublicImageOut(
        id=generation.id,
        prompt=generation.prompt,
        negative_prompt=generation.negative_prompt,
        style=generation.style,
        aspect_ratio=generation.aspect_ratio,
        input_type=generation.input_type,
        model=model_ref(generation.model),
        image_url=image_url or "",
        thumbnail_url=thumbnail_url or "",
        width=generation.width,
        height=generation.height,
        favorite_count=generation.favorite_count,
        is_favorite=generation.id in favorites,
        is_mine=generation.user_id == viewer.id,
        author=AuthorOut(id=author.id, name=author.name, avatar_url=author.avatar_url),
        published_at=generation.published_at,
    )


# Pages. A cursor is opaque to the app: it passes back what it was given.


def encode_cursor(*parts: str) -> str:
    return base64.urlsafe_b64encode("|".join(parts).encode()).decode().rstrip("=")


def decode_cursor(cursor: str | None, size: int) -> list[str] | None:
    if not cursor:
        return None
    try:
        padded = cursor + "=" * (-len(cursor) % 4)
        parts = base64.urlsafe_b64decode(padded.encode()).decode().split("|")
    except (ValueError, UnicodeDecodeError) as e:
        raise HTTPException(status.HTTP_400_BAD_REQUEST, "That page can't be found. Start again.") from e
    if len(parts) != size:
        raise HTTPException(status.HTTP_400_BAD_REQUEST, "That page can't be found. Start again.")
    return parts


# The app's content

class ThemeOut(BaseModel):
    id: str
    name: str
    description: str


class StyleOut(BaseModel):
    id: str
    name: str
    description: str
    # Added to the end of the prompt; null for "auto"
    prompt_words: str | None
    monochrome: bool
    picture_url: str | None


class IdeaOut(BaseModel):
    id: str
    title: str
    prompt: str
    theme: str | None
    style: str
    aspect_ratio: str
    tags: list[str]
    picture_url: str | None


class TipOut(BaseModel):
    id: str
    title: str
    body: str
    before: str
    after: str


class PromptWordGroupOut(BaseModel):
    id: str
    name: str
    # "subject", "place" or "words"
    kind: str
    words: list[str]


class ContentOut(BaseModel):
    themes: list[ThemeOut]
    styles: list[StyleOut]
    ideas: list[IdeaOut]
    tips: list[TipOut]
    prompt_words: list[PromptWordGroupOut]
