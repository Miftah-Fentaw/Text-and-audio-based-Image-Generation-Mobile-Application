"""Content tables: themes, styles, ideas, prompt tips and prompt words, so the app reads them from here

The rows come from seed/ when the server starts (services/content.py).

Revision ID: e5a2c8f1b7d3
Revises: 9c3f1a6d2b84
Create Date: 2026-12-20 13:00:00

"""
from typing import Sequence, Union

import sqlalchemy as sa
from alembic import op

revision: str = "e5a2c8f1b7d3"
down_revision: Union[str, Sequence[str], None] = "9c3f1a6d2b84"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def _shared() -> list[sa.Column]:
    return [
        sa.Column("sort_order", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("is_enabled", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()),
    ]


def upgrade() -> None:
    op.create_table(
        "themes",
        sa.Column("id", sa.String(32), primary_key=True),
        sa.Column("name", sa.String(40), nullable=False),
        sa.Column("description", sa.Text(), nullable=False, server_default=""),
        *_shared(),
    )
    op.create_table(
        "styles",
        sa.Column("id", sa.String(32), primary_key=True),
        sa.Column("name", sa.String(40), nullable=False),
        sa.Column("description", sa.Text(), nullable=False, server_default=""),
        sa.Column("prompt_words", sa.Text()),
        sa.Column("is_monochrome", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("picture", sa.String(500)),
        *_shared(),
    )
    op.create_table(
        "ideas",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("title", sa.String(80), nullable=False),
        sa.Column("prompt", sa.Text(), nullable=False),
        sa.Column("theme_id", sa.String(32), sa.ForeignKey("themes.id", ondelete="SET NULL")),
        sa.Column("style_id", sa.String(32), sa.ForeignKey("styles.id", ondelete="SET NULL")),
        sa.Column("aspect_ratio", sa.String(8), nullable=False, server_default="1:1"),
        sa.Column("tags", sa.JSON(), nullable=False),
        sa.Column("picture", sa.String(500)),
        *_shared(),
        sa.CheckConstraint("aspect_ratio IN ('1:1', '3:4', '4:3', '9:16', '16:9')", name="ck_ideas_aspect_ratio"),
    )
    op.create_index("idx_ideas_theme", "ideas", ["theme_id"])
    op.create_table(
        "prompt_tips",
        sa.Column("id", sa.String(32), primary_key=True),
        sa.Column("title", sa.String(80), nullable=False),
        sa.Column("body", sa.Text(), nullable=False),
        sa.Column("example_before", sa.Text(), nullable=False, server_default=""),
        sa.Column("example_after", sa.Text(), nullable=False, server_default=""),
        *_shared(),
    )
    op.create_table(
        "prompt_word_groups",
        sa.Column("id", sa.String(32), primary_key=True),
        sa.Column("name", sa.String(40), nullable=False),
        sa.Column("kind", sa.String(10), nullable=False, server_default="words"),
        *_shared(),
        sa.CheckConstraint("kind IN ('subject', 'place', 'words')", name="ck_prompt_word_groups_kind"),
    )
    op.create_table(
        "prompt_words",
        sa.Column("id", sa.Integer(), primary_key=True, autoincrement=True),
        sa.Column("group_id", sa.String(32), sa.ForeignKey("prompt_word_groups.id", ondelete="CASCADE"),
                  nullable=False),
        sa.Column("text", sa.String(160), nullable=False),
        sa.Column("sort_order", sa.Integer(), nullable=False, server_default="0"),
        sa.UniqueConstraint("group_id", "text", name="uq_prompt_words_group_text"),
    )


def downgrade() -> None:
    op.drop_table("prompt_words")
    op.drop_table("prompt_word_groups")
    op.drop_table("prompt_tips")
    op.drop_index("idx_ideas_theme", table_name="ideas")
    op.drop_table("ideas")
    op.drop_table("styles")
    op.drop_table("themes")
