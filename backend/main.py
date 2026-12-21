import logging
import threading
from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI
from fastapi.staticfiles import StaticFiles

import database
import seed
import storage
from ai import transcription
from config import settings
from routers.content import router as content_router
from routers.feed import router as feed_router
from routers.generations import router as generations_router
from routers.library import router as library_router
from routers.me import router as me_router
from routers.system import router as system_router
from services import content as content_service
from services import models as model_service
from services.generations import recover_unfinished

logging.basicConfig(level=logging.DEBUG if settings.DEBUG else logging.INFO,
                    format="%(levelname)s %(name)s: %(message)s")
log = logging.getLogger("mint")


def upload_content_pictures() -> None:
    """Moves seed pictures to Cloudinary, without holding up the start."""
    try:
        with database.SessionLocal() as db:
            uploaded = content_service.upload_pictures(db)
        if uploaded:
            log.info("Uploaded %d content pictures to Cloudinary", uploaded)
    except Exception:  # noqa: BLE001 - the pictures are still served from seed/pictures
        log.exception("Uploading content pictures to Cloudinary failed")


@asynccontextmanager
async def lifespan(_app: FastAPI):
    database.check_schema()
    with database.SessionLocal() as db:
        model_service.sync_catalog(db)
        added = content_service.add_missing(db)
        stuck = recover_unfinished(db)
        models = model_service.available(db)
    if any(added.values()):
        log.info("Added from seed/: %s", ", ".join(f"{count} {table}" for table, count in added.items() if count))
    if stuck:
        log.info("Marked %d unfinished images as failed", stuck)
    if models:
        log.info("Image models: %s", ", ".join(model.id for model in models))
    else:
        log.warning("No image models are set up. Add a provider key to .env, or POLLINATIONS_ENABLED=true "
                    "for free images without a key.")
    if not settings.SUPABASE_URL:
        log.warning("SUPABASE_URL isn't set, so no one can sign in.")
    if settings.CLOUDINARY_URL_IGNORED:
        log.warning("CLOUDINARY_URL isn't a cloudinary://key:secret@cloud address, so it's not used.")
    if not storage.cloudinary_is_set_up():
        log.warning("Cloudinary isn't set up. Images go to %s/ and anyone with an address can load them.",
                    settings.MEDIA_DIR)
    log.info("Voice prompts: %s", transcription.service() or "not set up")
    if storage.cloudinary_is_set_up():
        threading.Thread(target=upload_content_pictures, name="content-pictures", daemon=True).start()
    yield


app = FastAPI(title="Mint API", debug=settings.DEBUG, lifespan=lifespan)

app.include_router(system_router)
app.include_router(me_router)
app.include_router(generations_router)
app.include_router(feed_router)
app.include_router(library_router)
app.include_router(content_router)

# Images kept on this computer when Cloudinary isn't set up
Path(settings.MEDIA_DIR).mkdir(parents=True, exist_ok=True)
app.mount("/media", StaticFiles(directory=settings.MEDIA_DIR), name="media")
# Pictures of the ideas and styles in seed/, which the content tables point to
app.mount("/content", StaticFiles(directory=seed.PICTURES), name="content")
