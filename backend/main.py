import logging
from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI
from fastapi.staticfiles import StaticFiles

import database
import storage
from ai import transcription
from config import settings
from routers.feed import router as feed_router
from routers.generations import router as generations_router
from routers.library import router as library_router
from routers.me import router as me_router
from routers.system import router as system_router
from routers.tester import router as tester_router
from services import models as model_service
from services.generations import recover_unfinished

logging.basicConfig(level=logging.DEBUG if settings.DEBUG else logging.INFO,
                    format="%(levelname)s %(name)s: %(message)s")
log = logging.getLogger("media_hub")


@asynccontextmanager
async def lifespan(_app: FastAPI):
    database.check_schema()
    with database.SessionLocal() as db:
        model_service.sync_catalog(db)
        stuck = recover_unfinished(db)
        models = model_service.available(db)
    if stuck:
        log.info("Marked %d unfinished images as failed", stuck)
    if models:
        log.info("Image models: %s", ", ".join(model.id for model in models))
    else:
        log.warning("No image models are set up. Add a provider key to .env, or DEMO_MODEL_ENABLED=true.")
    if not settings.SUPABASE_URL:
        log.warning("SUPABASE_URL isn't set, so no one can sign in with Google%s.",
                    "; test users of debug builds still can" if settings.TEST_SIGN_IN_ENABLED else "")
    if settings.TEST_SIGN_IN_ENABLED:
        log.warning("Test sign-in is on: anyone who can reach this server can use it as a test user. "
                    "Set TEST_SIGN_IN_ENABLED=false before others can reach it.")
    if not storage.cloudinary_is_set_up():
        log.warning("Cloudinary isn't set up. Images go to %s/ and anyone with an address can load them.",
                    settings.MEDIA_DIR)
    log.info("Voice prompts: %s", transcription.service() or "not set up")
    yield


app = FastAPI(title="Media Hub API", debug=settings.DEBUG, lifespan=lifespan)

app.include_router(system_router)
app.include_router(me_router)
app.include_router(tester_router)
app.include_router(generations_router)
app.include_router(feed_router)
app.include_router(library_router)

# Images kept on this computer when Cloudinary isn't set up
Path(settings.MEDIA_DIR).mkdir(parents=True, exist_ok=True)
app.mount("/media", StaticFiles(directory=settings.MEDIA_DIR), name="media")
