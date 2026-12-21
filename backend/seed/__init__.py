"""The content the database starts with: themes, styles, ideas, prompt tips and prompt words.

The JSON files here are copied into their tables by services/content.py: rows that are missing
are added when the server starts, and `python -m seed.load --update` writes every row again from
the files. After that the database is what the app sees, so content can be changed there.

Pictures for ideas and styles are in seed/pictures. With Cloudinary set up they are uploaded there
and the rows point to Cloudinary; without it they are served under /content. make_pictures.py
makes the missing ones with an image model.
"""
import json
from pathlib import Path

FOLDER = Path(__file__).resolve().parent
PICTURES = FOLDER / "pictures"

# Every style's picture shows this scene, so the looks can be compared
STYLE_SCENE = "A red fox sitting on a mossy rock in a misty forest at sunrise"


def read(name: str) -> list[dict]:
    """The rows of one of the JSON files, such as "ideas"."""
    return json.loads((FOLDER / f"{name}.json").read_text(encoding="utf-8"))


def picture_path(kind: str, key: str) -> str | None:
    """The picture's path under /content, such as "ideas/fox.jpg", when the file is there."""
    path = f"{kind}/{key}.jpg"
    return path if (PICTURES / path).is_file() else None
