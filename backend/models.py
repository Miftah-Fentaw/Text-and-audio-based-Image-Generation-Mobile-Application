"""The database. Supabase only proves who the user is; everything else lives here.

users          one row per Supabase user, made on their first request
ai_models      the models the app can offer, filled from ai/catalog.py when the server starts
generations    every image request: the prompt, the choices, the result and who can see it
favorites      hearts, on the user's own images and on public ones
saved_ideas    the ideas a user saved
reports        public images someone reported

The app's content, filled from seed/ (see services/content.py) and then kept here:
themes              what ideas are about, such as Nature or Food
styles              the looks an image can have, with the words each adds to the prompt
ideas               prompts to start from, each with a theme, a style, a shape and a picture
prompt_tips         the prompt tips, each with an example before and after
prompt_word_groups  the groups of words in the prompt builder, such as Light or Mood
prompt_words        the words of each group
"""
import uuid
from datetime import datetime, timezone

from sqlalchemy import (
    JSON,
    Boolean,
    CheckConstraint,
    DateTime,
    ForeignKey,
    Index,
    Integer,
    PrimaryKeyConstraint,
    String,
    Text,
    UniqueConstraint,
    Uuid,
    text,
)
from sqlalchemy.orm import Mapped, mapped_column, relationship

from database import Base

PRIVATE = "private"
PUBLIC = "public"

PENDING = "pending"
PROCESSING = "processing"
COMPLETED = "completed"
FAILED = "failed"
CANCELLED = "cancelled"
UNFINISHED = (PENDING, PROCESSING)

REPORT_REASONS = ("sexual", "violent", "hateful", "harassment", "spam", "other")


def now() -> datetime:
    return datetime.now(timezone.utc)


class User(Base):
    __tablename__ = "users"
    __table_args__ = (
        CheckConstraint("default_visibility IN ('private', 'public')", name="ck_users_default_visibility"),
        Index("idx_users_email", "email"),
    )

    # The id of the user in Supabase Auth (the "sub" of their access token)
    id: Mapped[uuid.UUID] = mapped_column(Uuid, primary_key=True)
    email: Mapped[str | None] = mapped_column(String(320))
    name: Mapped[str] = mapped_column(String(80), nullable=False, default="")
    avatar_url: Mapped[str | None] = mapped_column(Text)
    # Whether new images are shared in Explore unless the request says otherwise
    default_visibility: Mapped[str] = mapped_column(String(10), nullable=False, default=PRIVATE)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=now)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=now, onupdate=now)
    last_seen_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=now)

    generations: Mapped[list["Generation"]] = relationship(
        back_populates="user", cascade="all, delete-orphan", passive_deletes=True
    )


class AiModel(Base):
    __tablename__ = "ai_models"

    # Short name the app sends, such as "flux-schnell"
    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    # Which client in ai/providers.py makes the image
    provider: Mapped[str] = mapped_column(String(32), nullable=False)
    # The model's name at the provider, such as "black-forest-labs/flux-schnell"
    provider_model: Mapped[str] = mapped_column(String(200), nullable=False)
    name: Mapped[str] = mapped_column(String(80), nullable=False)
    description: Mapped[str] = mapped_column(Text, nullable=False, default="")
    # "fast", "standard" or "slow"
    speed: Mapped[str] = mapped_column(String(10), nullable=False, default="standard")
    aspect_ratios: Mapped[list[str]] = mapped_column(JSON, nullable=False, default=list)
    supports_negative_prompt: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    sort_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    # Switch a model off here without removing it from the catalog
    is_enabled: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=now)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=now, onupdate=now)


class Generation(Base):
    __tablename__ = "generations"
    __table_args__ = (
        CheckConstraint("input_type IN ('text', 'audio')", name="ck_generations_input_type"),
        CheckConstraint(
            "status IN ('pending', 'processing', 'completed', 'failed', 'cancelled')",
            name="ck_generations_status",
        ),
        CheckConstraint("visibility IN ('private', 'public')", name="ck_generations_visibility"),
        # A user's gallery, newest first
        Index("idx_generations_user_created", "user_id", text("created_at DESC")),
        # Explore, newest first: only what anyone may see
        Index(
            "idx_generations_feed_new",
            text("published_at DESC"),
            postgresql_where=text("visibility = 'public' AND status = 'completed' AND NOT is_hidden"),
            sqlite_where=text("visibility = 'public' AND status = 'completed' AND NOT is_hidden"),
        ),
        # Explore, most liked first
        Index(
            "idx_generations_feed_top",
            text("favorite_count DESC"),
            text("published_at DESC"),
            postgresql_where=text("visibility = 'public' AND status = 'completed' AND NOT is_hidden"),
            sqlite_where=text("visibility = 'public' AND status = 'completed' AND NOT is_hidden"),
        ),
        # Finding images that were left unfinished when the server stopped
        Index("idx_generations_status", "status"),
    )

    id: Mapped[uuid.UUID] = mapped_column(Uuid, primary_key=True, default=uuid.uuid4)
    user_id: Mapped[uuid.UUID] = mapped_column(Uuid, ForeignKey("users.id", ondelete="CASCADE"), nullable=False)
    model_id: Mapped[str | None] = mapped_column(String(64), ForeignKey("ai_models.id", ondelete="SET NULL"))

    input_type: Mapped[str] = mapped_column(String(10), nullable=False, default="text")
    # The user's words, without the style. For a recording, what the server heard (empty until then).
    prompt: Mapped[str] = mapped_column(Text, nullable=False, default="")
    # What the model was sent: the words with the style
    final_prompt: Mapped[str | None] = mapped_column(Text)
    negative_prompt: Mapped[str | None] = mapped_column(Text)
    style: Mapped[str] = mapped_column(String(32), nullable=False, default="auto")
    aspect_ratio: Mapped[str] = mapped_column(String(8), nullable=False, default="1:1")

    status: Mapped[str] = mapped_column(String(16), nullable=False, default=PENDING)
    error_message: Mapped[str | None] = mapped_column(Text)

    visibility: Mapped[str] = mapped_column(String(10), nullable=False, default=PRIVATE)
    # When the image first appeared in Explore. Explore sorts by it.
    published_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    # Taken out of Explore after reports, or by hand
    is_hidden: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)

    # Where the picture is: "cloudinary" or "local", and its name there
    storage: Mapped[str | None] = mapped_column(String(16))
    image_public_id: Mapped[str | None] = mapped_column(String(255))
    width: Mapped[int | None] = mapped_column(Integer)
    height: Mapped[int | None] = mapped_column(Integer)
    image_format: Mapped[str | None] = mapped_column(String(10))
    image_bytes: Mapped[int | None] = mapped_column(Integer)

    favorite_count: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    report_count: Mapped[int] = mapped_column(Integer, nullable=False, default=0)

    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=now)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=now, onupdate=now)
    started_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    completed_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))

    user: Mapped[User] = relationship(back_populates="generations")
    model: Mapped[AiModel | None] = relationship()

    @property
    def is_public(self) -> bool:
        return self.visibility == PUBLIC

    @property
    def in_feed(self) -> bool:
        return self.visibility == PUBLIC and self.status == COMPLETED and not self.is_hidden


class Favorite(Base):
    __tablename__ = "favorites"
    __table_args__ = (
        PrimaryKeyConstraint("user_id", "generation_id", name="pk_favorites"),
        Index("idx_favorites_generation", "generation_id"),
        Index("idx_favorites_user_created", "user_id", text("created_at DESC")),
    )

    user_id: Mapped[uuid.UUID] = mapped_column(Uuid, ForeignKey("users.id", ondelete="CASCADE"))
    generation_id: Mapped[uuid.UUID] = mapped_column(Uuid, ForeignKey("generations.id", ondelete="CASCADE"))
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=now)


class SavedIdea(Base):
    __tablename__ = "saved_ideas"
    __table_args__ = (PrimaryKeyConstraint("user_id", "idea_key", name="pk_saved_ideas"),)

    user_id: Mapped[uuid.UUID] = mapped_column(Uuid, ForeignKey("users.id", ondelete="CASCADE"))
    # The id of an idea built into the app, such as "fox"
    idea_key: Mapped[str] = mapped_column(String(64))
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=now)


class Report(Base):
    __tablename__ = "reports"
    __table_args__ = (
        UniqueConstraint("generation_id", "reporter_id", name="uq_reports_generation_reporter"),
        CheckConstraint(
            "reason IN ('sexual', 'violent', 'hateful', 'harassment', 'spam', 'other')", name="ck_reports_reason"
        ),
    )

    id: Mapped[uuid.UUID] = mapped_column(Uuid, primary_key=True, default=uuid.uuid4)
    generation_id: Mapped[uuid.UUID] = mapped_column(
        Uuid, ForeignKey("generations.id", ondelete="CASCADE"), nullable=False
    )
    reporter_id: Mapped[uuid.UUID] = mapped_column(Uuid, ForeignKey("users.id", ondelete="CASCADE"), nullable=False)
    reason: Mapped[str] = mapped_column(String(16), nullable=False)
    details: Mapped[str | None] = mapped_column(Text)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=now)


# The app's content

PROMPT_WORD_KINDS = ("subject", "place", "words")


class ContentMixin:
    """Order, an off switch and dates, shared by the content tables."""
    sort_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0)
    # Switch a row off instead of deleting it, so the seed doesn't add it again
    is_enabled: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=now)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False, default=now, onupdate=now)


class Theme(ContentMixin, Base):
    __tablename__ = "themes"

    # Short name, such as "nature"
    id: Mapped[str] = mapped_column(String(32), primary_key=True)
    name: Mapped[str] = mapped_column(String(40), nullable=False)
    description: Mapped[str] = mapped_column(Text, nullable=False, default="")


class Style(ContentMixin, Base):
    __tablename__ = "styles"

    # What the app sends and generations.style keeps, such as "watercolor"
    id: Mapped[str] = mapped_column(String(32), primary_key=True)
    name: Mapped[str] = mapped_column(String(40), nullable=False)
    description: Mapped[str] = mapped_column(Text, nullable=False, default="")
    # Added to the end of the prompt. None for "auto", which leaves the prompt as it is.
    prompt_words: Mapped[str | None] = mapped_column(Text)
    # Pictures in this style are shown without color, like a pencil drawing
    is_monochrome: Mapped[bool] = mapped_column(Boolean, nullable=False, default=False)
    # A path under /content, such as "styles/photo.jpg", or a whole address
    picture: Mapped[str | None] = mapped_column(String(500))


class Idea(ContentMixin, Base):
    __tablename__ = "ideas"
    __table_args__ = (
        CheckConstraint("aspect_ratio IN ('1:1', '3:4', '4:3', '9:16', '16:9')", name="ck_ideas_aspect_ratio"),
        Index("idx_ideas_theme", "theme_id"),
    )

    # Short name, such as "fox". saved_ideas.idea_key holds it.
    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    title: Mapped[str] = mapped_column(String(80), nullable=False)
    prompt: Mapped[str] = mapped_column(Text, nullable=False)
    theme_id: Mapped[str | None] = mapped_column(String(32), ForeignKey("themes.id", ondelete="SET NULL"))
    # The look that suits the prompt best
    style_id: Mapped[str | None] = mapped_column(String(32), ForeignKey("styles.id", ondelete="SET NULL"))
    # The shape that suits it best
    aspect_ratio: Mapped[str] = mapped_column(String(8), nullable=False, default="1:1")
    # More words to find it by in search
    tags: Mapped[list[str]] = mapped_column(JSON, nullable=False, default=list)
    # A path under /content, such as "ideas/fox.jpg", or a whole address
    picture: Mapped[str | None] = mapped_column(String(500))


class PromptTip(ContentMixin, Base):
    __tablename__ = "prompt_tips"

    id: Mapped[str] = mapped_column(String(32), primary_key=True)
    title: Mapped[str] = mapped_column(String(80), nullable=False)
    body: Mapped[str] = mapped_column(Text, nullable=False)
    # A prompt that could be better, and the better one
    example_before: Mapped[str] = mapped_column(Text, nullable=False, default="")
    example_after: Mapped[str] = mapped_column(Text, nullable=False, default="")


class PromptWordGroup(ContentMixin, Base):
    __tablename__ = "prompt_word_groups"
    __table_args__ = (
        CheckConstraint("kind IN ('subject', 'place', 'words')", name="ck_prompt_word_groups_kind"),
    )

    id: Mapped[str] = mapped_column(String(32), primary_key=True)
    # The heading in the prompt builder, such as "Light"
    name: Mapped[str] = mapped_column(String(40), nullable=False)
    # "subject": examples of what's in it, for Mix it up. "place": joined right after what's in it.
    # "words": joined after a comma.
    kind: Mapped[str] = mapped_column(String(10), nullable=False, default="words")
    words: Mapped[list["PromptWord"]] = relationship(
        back_populates="group", cascade="all, delete-orphan", passive_deletes=True,
        order_by="PromptWord.sort_order",
    )


class PromptWord(Base):
    __tablename__ = "prompt_words"
    __table_args__ = (UniqueConstraint("group_id", "text", name="uq_prompt_words_group_text"),)

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    group_id: Mapped[str] = mapped_column(
        String(32), ForeignKey("prompt_word_groups.id", ondelete="CASCADE"), nullable=False
    )
    text: Mapped[str] = mapped_column(String(160), nullable=False)
    sort_order: Mapped[int] = mapped_column(Integer, nullable=False, default=0)

    group: Mapped[PromptWordGroup] = relationship(back_populates="words")
