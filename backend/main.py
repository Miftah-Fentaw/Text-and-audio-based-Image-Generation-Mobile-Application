from contextlib import asynccontextmanager

from fastapi import FastAPI
from sqlalchemy import text

from config import settings
from database import engine, init_db
from routers.generations import router as generations_router


@asynccontextmanager
async def lifespan(_app: FastAPI):
    init_db()
    yield


app = FastAPI(
    title="Text & Audio Image Generation API",
    debug=settings.DEBUG,
    lifespan=lifespan,
)

app.include_router(generations_router)


@app.get("/")
def read_root():
    with engine.connect() as conn:
        conn.execute(text("SELECT 1"))
    return {
        "status": "online",
        "database": "connected",
        "message": "Text & Audio Image Generation API is running",
    }
