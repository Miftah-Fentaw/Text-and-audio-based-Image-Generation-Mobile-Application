from collections.abc import Generator

from sqlalchemy import create_engine, event, inspect
from sqlalchemy.engine import Engine
from sqlalchemy.orm import DeclarativeBase, Session, sessionmaker

from config import settings


def make_engine(url: str) -> Engine:
    if url.startswith("sqlite"):
        # Only the tests use SQLite; requests and background jobs run on different threads
        sqlite = create_engine(url, connect_args={"check_same_thread": False})

        @event.listens_for(sqlite, "connect")
        def _foreign_keys(connection, _record):
            # SQLite ignores ON DELETE CASCADE unless asked
            connection.execute("PRAGMA foreign_keys=ON")

        return sqlite
    return create_engine(url, pool_pre_ping=True)


engine = make_engine(settings.DATABASE_URL)
SessionLocal = sessionmaker(autocommit=False, autoflush=False, expire_on_commit=False, bind=engine)


class Base(DeclarativeBase):
    pass


def get_db() -> Generator[Session, None, None]:
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()


def check_schema() -> None:
    """The tables are made by Alembic. Says so clearly instead of failing on the first request."""
    import models  # noqa: F401

    existing = set(inspect(engine).get_table_names())
    missing = sorted(set(Base.metadata.tables) - existing)
    if missing:
        raise RuntimeError(
            "The database has no tables " + ", ".join(missing) + ". Run `alembic upgrade head` in backend/."
        )
