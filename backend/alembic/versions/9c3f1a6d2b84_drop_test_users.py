"""Drop users.is_anonymous: there are no test users any more, only Google accounts

Revision ID: 9c3f1a6d2b84
Revises: 7b1e2f9a4c10
Create Date: 2026-12-20 12:00:00

"""
from typing import Sequence, Union

import sqlalchemy as sa
from alembic import op

revision: str = "9c3f1a6d2b84"
down_revision: Union[str, Sequence[str], None] = "7b1e2f9a4c10"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.drop_column("users", "is_anonymous")


def downgrade() -> None:
    op.add_column(
        "users",
        sa.Column("is_anonymous", sa.Boolean(), nullable=False, server_default=sa.false()),
    )
