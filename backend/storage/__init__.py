"""Where generated images are kept.

Cloudinary, when it is set up. Images are uploaded as "authenticated", so they can only be loaded
through signed addresses, which the API hands out only to people allowed to see the image.

Without Cloudinary the images go to a folder on this computer, served under /media. That is for
local testing only: anyone who knows a file's name can load it.
"""
import io
import logging
import os
from dataclasses import dataclass
from pathlib import Path

import cloudinary
import cloudinary.uploader
import cloudinary.utils

from config import settings

log = logging.getLogger(__name__)

CLOUDINARY = "cloudinary"
LOCAL = "local"


@dataclass
class StoredImage:
    public_id: str
    image_format: str
    width: int | None
    height: int | None
    size: int


class CloudinaryStorage:
    name = CLOUDINARY

    def __init__(self) -> None:
        if settings.CLOUDINARY_URL:
            os.environ["CLOUDINARY_URL"] = settings.CLOUDINARY_URL
            cloudinary.reset_config()
        else:
            cloudinary.config(
                cloud_name=settings.CLOUDINARY_CLOUD_NAME,
                api_key=settings.CLOUDINARY_API_KEY,
                api_secret=settings.CLOUDINARY_API_SECRET,
            )
        cloudinary.config(secure=True)

    def save(self, key: str, data: bytes, image_format: str) -> StoredImage:
        result = cloudinary.uploader.upload(
            io.BytesIO(data),
            public_id=key,
            folder=settings.CLOUDINARY_FOLDER,
            resource_type="image",
            type="authenticated",
            overwrite=True,
        )
        return StoredImage(
            public_id=result["public_id"],
            image_format=result.get("format") or image_format,
            width=result.get("width"),
            height=result.get("height"),
            size=result.get("bytes") or len(data),
        )

    def url(self, public_id: str, image_format: str | None, thumbnail: bool = False) -> str:
        options: dict = {"type": "authenticated", "sign_url": True, "secure": True, "resource_type": "image"}
        if image_format:
            options["format"] = image_format
        if thumbnail:
            options["transformation"] = [{"width": 640, "crop": "limit", "quality": "auto", "fetch_format": "auto"}]
        return cloudinary.utils.cloudinary_url(public_id, **options)[0]

    def delete(self, public_id: str) -> None:
        cloudinary.uploader.destroy(public_id, type="authenticated", resource_type="image", invalidate=True)

    def save_public(self, key: str, path: Path) -> str:
        """Uploads a picture anyone may see, such as an idea's, and gives its address.

        Unlike generated images these are "upload" (public), and the address asks Cloudinary for
        a size and format that suit the phone."""
        result = cloudinary.uploader.upload(
            str(path),
            public_id=key,
            folder=settings.CLOUDINARY_FOLDER,
            resource_type="image",
            type="upload",
            overwrite=True,
        )
        return cloudinary.utils.cloudinary_url(
            result["public_id"], version=result.get("version"), secure=True, resource_type="image",
            format=result.get("format") or "jpg",
            transformation=[{"width": 1024, "crop": "limit", "quality": "auto", "fetch_format": "auto"}],
        )[0]


class LocalStorage:
    name = LOCAL

    def __init__(self) -> None:
        self.folder = Path(settings.MEDIA_DIR)
        self.folder.mkdir(parents=True, exist_ok=True)

    def save(self, key: str, data: bytes, image_format: str) -> StoredImage:
        from ai.images import image_info

        file_name = f"{key}.{image_format if image_format != 'jpeg' else 'jpg'}"
        (self.folder / file_name).write_bytes(data)
        _, width, height = image_info(data)
        return StoredImage(public_id=file_name, image_format=image_format, width=width, height=height,
                           size=len(data))

    def url(self, public_id: str, image_format: str | None, thumbnail: bool = False) -> str:
        # Made absolute with the address the request came to; see schemas.absolute()
        return f"/media/{public_id}"

    def delete(self, public_id: str) -> None:
        (self.folder / public_id).unlink(missing_ok=True)


def cloudinary_is_set_up() -> bool:
    return bool(settings.CLOUDINARY_URL or (
        settings.CLOUDINARY_CLOUD_NAME and settings.CLOUDINARY_API_KEY and settings.CLOUDINARY_API_SECRET))


_backends: dict[str, CloudinaryStorage | LocalStorage] = {}


def backend(name: str | None = None) -> CloudinaryStorage | LocalStorage:
    """The storage new images go to, or the one with the given name for images saved earlier."""
    if name is None:
        name = CLOUDINARY if cloudinary_is_set_up() else LOCAL
    if name not in _backends:
        _backends[name] = CloudinaryStorage() if name == CLOUDINARY else LocalStorage()
    return _backends[name]


def delete_quietly(name: str | None, public_id: str | None) -> None:
    if not name or not public_id:
        return
    try:
        backend(name).delete(public_id)
    except Exception:  # The row goes anyway; a stray file is better than a stuck delete
        log.exception("Couldn't delete %s from %s", public_id, name)
