"""Media Hub schema: Supabase users, AI models, public and private images, favorites, reports

Replaces the first schema, which kept passwords and had no models, sharing or reports.
Its tables are dropped: they held no data when this was written.

Revision ID: 7b1e2f9a4c10
Revises: c4d7605713a8
Create Date: 2026-12-18 19:00:00

"""
from typing import Sequence, Union

import sqlalchemy as sa
from alembic import op

revision: str = "7b1e2f9a4c10"
down_revision: Union[str, Sequence[str], None] = "c4d7605713a8"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None

FEED = "visibility = 'public' AND status = 'completed' AND NOT is_hidden"


def upgrade() -> None:
    op.drop_index("idx_saved_ideas_user_id", table_name="saved_ideas")
    op.drop_table("saved_ideas")
    op.drop_index("idx_generations_user_id", table_name="generations")
    op.drop_index("idx_generations_status", table_name="generations")
    op.drop_index("idx_generations_created_at", table_name="generations")
    op.drop_table("generations")
    op.drop_index(op.f("ix_users_email"), table_name="users")
    op.drop_table("users")

    op.create_table(
        "users",
        sa.Column("id", sa.Uuid(), nullable=False),
        sa.Column("email", sa.String(length=320), nullable=True),
        sa.Column("name", sa.String(length=80), nullable=False),
        sa.Column("avatar_url", sa.Text(), nullable=True),
        sa.Column("is_anonymous", sa.Boolean(), nullable=False),
        sa.Column("default_visibility", sa.String(length=10), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("last_seen_at", sa.DateTime(timezone=True), nullable=False),
        sa.CheckConstraint("default_visibility IN ('private', 'public')", name="ck_users_default_visibility"),
        sa.PrimaryKeyConstraint("id"),
    )
    op.create_index("idx_users_email", "users", ["email"])

    op.create_table(
        "ai_models",
        sa.Column("id", sa.String(length=64), nullable=False),
        sa.Column("provider", sa.String(length=32), nullable=False),
        sa.Column("provider_model", sa.String(length=200), nullable=False),
        sa.Column("name", sa.String(length=80), nullable=False),
        sa.Column("description", sa.Text(), nullable=False),
        sa.Column("speed", sa.String(length=10), nullable=False),
        sa.Column("aspect_ratios", sa.JSON(), nullable=False),
        sa.Column("supports_negative_prompt", sa.Boolean(), nullable=False),
        sa.Column("sort_order", sa.Integer(), nullable=False),
        sa.Column("is_enabled", sa.Boolean(), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.PrimaryKeyConstraint("id"),
    )

    op.create_table(
        "generations",
        sa.Column("id", sa.Uuid(), nullable=False),
        sa.Column("user_id", sa.Uuid(), nullable=False),
        sa.Column("model_id", sa.String(length=64), nullable=True),
        sa.Column("input_type", sa.String(length=10), nullable=False),
        sa.Column("prompt", sa.Text(), nullable=False),
        sa.Column("final_prompt", sa.Text(), nullable=True),
        sa.Column("negative_prompt", sa.Text(), nullable=True),
        sa.Column("style", sa.String(length=32), nullable=False),
        sa.Column("aspect_ratio", sa.String(length=8), nullable=False),
        sa.Column("status", sa.String(length=16), nullable=False),
        sa.Column("error_message", sa.Text(), nullable=True),
        sa.Column("visibility", sa.String(length=10), nullable=False),
        sa.Column("published_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("is_hidden", sa.Boolean(), nullable=False),
        sa.Column("storage", sa.String(length=16), nullable=True),
        sa.Column("image_public_id", sa.String(length=255), nullable=True),
        sa.Column("width", sa.Integer(), nullable=True),
        sa.Column("height", sa.Integer(), nullable=True),
        sa.Column("image_format", sa.String(length=10), nullable=True),
        sa.Column("image_bytes", sa.Integer(), nullable=True),
        sa.Column("favorite_count", sa.Integer(), nullable=False),
        sa.Column("report_count", sa.Integer(), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("started_at", sa.DateTime(timezone=True), nullable=True),
        sa.Column("completed_at", sa.DateTime(timezone=True), nullable=True),
        sa.CheckConstraint("input_type IN ('text', 'audio')", name="ck_generations_input_type"),
        sa.CheckConstraint("status IN ('pending', 'processing', 'completed', 'failed', 'cancelled')",
                           name="ck_generations_status"),
        sa.CheckConstraint("visibility IN ('private', 'public')", name="ck_generations_visibility"),
        sa.ForeignKeyConstraint(["user_id"], ["users.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["model_id"], ["ai_models.id"], ondelete="SET NULL"),
        sa.PrimaryKeyConstraint("id"),
    )
    op.create_index("idx_generations_user_created", "generations", ["user_id", sa.text("created_at DESC")])
    op.create_index("idx_generations_feed_new", "generations", [sa.text("published_at DESC")],
                    postgresql_where=sa.text(FEED), sqlite_where=sa.text(FEED))
    op.create_index("idx_generations_feed_top", "generations",
                    [sa.text("favorite_count DESC"), sa.text("published_at DESC")],
                    postgresql_where=sa.text(FEED), sqlite_where=sa.text(FEED))
    op.create_index("idx_generations_status", "generations", ["status"])

    op.create_table(
        "favorites",
        sa.Column("user_id", sa.Uuid(), nullable=False),
        sa.Column("generation_id", sa.Uuid(), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.ForeignKeyConstraint(["user_id"], ["users.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["generation_id"], ["generations.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("user_id", "generation_id", name="pk_favorites"),
    )
    op.create_index("idx_favorites_generation", "favorites", ["generation_id"])
    op.create_index("idx_favorites_user_created", "favorites", ["user_id", sa.text("created_at DESC")])

    op.create_table(
        "saved_ideas",
        sa.Column("user_id", sa.Uuid(), nullable=False),
        sa.Column("idea_key", sa.String(length=64), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.ForeignKeyConstraint(["user_id"], ["users.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("user_id", "idea_key", name="pk_saved_ideas"),
    )

    op.create_table(
        "reports",
        sa.Column("id", sa.Uuid(), nullable=False),
        sa.Column("generation_id", sa.Uuid(), nullable=False),
        sa.Column("reporter_id", sa.Uuid(), nullable=False),
        sa.Column("reason", sa.String(length=16), nullable=False),
        sa.Column("details", sa.Text(), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.CheckConstraint("reason IN ('sexual', 'violent', 'hateful', 'harassment', 'spam', 'other')",
                           name="ck_reports_reason"),
        sa.ForeignKeyConstraint(["generation_id"], ["generations.id"], ondelete="CASCADE"),
        sa.ForeignKeyConstraint(["reporter_id"], ["users.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("generation_id", "reporter_id", name="uq_reports_generation_reporter"),
    )


def downgrade() -> None:
    op.drop_table("reports")
    op.drop_table("saved_ideas")
    op.drop_index("idx_favorites_user_created", table_name="favorites")
    op.drop_index("idx_favorites_generation", table_name="favorites")
    op.drop_table("favorites")
    op.drop_index("idx_generations_status", table_name="generations")
    op.drop_index("idx_generations_feed_top", table_name="generations")
    op.drop_index("idx_generations_feed_new", table_name="generations")
    op.drop_index("idx_generations_user_created", table_name="generations")
    op.drop_table("generations")
    op.drop_table("ai_models")
    op.drop_index("idx_users_email", table_name="users")
    op.drop_table("users")

    # The first schema, as revision c4d7605713a8 made it
    op.create_table(
        "users",
        sa.Column("id", sa.UUID(), nullable=False),
        sa.Column("name", sa.String(length=120), nullable=False),
        sa.Column("email", sa.String(length=255), nullable=False),
        sa.Column("password_hash", sa.String(length=255), nullable=False),
        sa.Column("is_active", sa.Boolean(), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.PrimaryKeyConstraint("id"),
    )
    op.create_index(op.f("ix_users_email"), "users", ["email"], unique=True)
    op.create_table(
        "generations",
        sa.Column("id", sa.UUID(), nullable=False),
        sa.Column("user_id", sa.UUID(), nullable=True),
        sa.Column("prompt_text", sa.Text(), nullable=False),
        sa.Column("input_type", sa.String(length=10), nullable=False),
        sa.Column("style", sa.String(length=50), nullable=True),
        sa.Column("audio_public_id", sa.String(length=255), nullable=True),
        sa.Column("audio_file_url", sa.Text(), nullable=True),
        sa.Column("image_public_id", sa.String(length=255), nullable=True),
        sa.Column("image_url", sa.Text(), nullable=True),
        sa.Column("status", sa.String(length=20), nullable=False),
        sa.Column("error_message", sa.Text(), nullable=True),
        sa.Column("is_deleted", sa.Boolean(), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.CheckConstraint("input_type IN ('text', 'audio')", name="ck_generations_input_type"),
        sa.CheckConstraint("status IN ('pending', 'processing', 'completed', 'failed')", name="ck_generations_status"),
        sa.ForeignKeyConstraint(["user_id"], ["users.id"], ondelete="SET NULL"),
        sa.PrimaryKeyConstraint("id"),
    )
    op.create_index("idx_generations_created_at", "generations", ["created_at"])
    op.create_index("idx_generations_status", "generations", ["status"])
    op.create_index("idx_generations_user_id", "generations", ["user_id"])
    op.create_table(
        "saved_ideas",
        sa.Column("id", sa.UUID(), nullable=False),
        sa.Column("user_id", sa.UUID(), nullable=False),
        sa.Column("idea_key", sa.String(length=100), nullable=False),
        sa.Column("title", sa.String(length=150), nullable=False),
        sa.Column("prompt_text", sa.Text(), nullable=False),
        sa.Column("theme", sa.String(length=50), nullable=True),
        sa.Column("suggested_style", sa.String(length=50), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.ForeignKeyConstraint(["user_id"], ["users.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("user_id", "idea_key", name="uq_saved_ideas_user_idea_key"),
    )
    op.create_index("idx_saved_ideas_user_id", "saved_ideas", ["user_id"])
