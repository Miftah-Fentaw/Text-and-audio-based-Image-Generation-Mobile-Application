"""The app's content: themes, styles, ideas, prompt tips and prompt words.

The database is what the app sees. seed/ only fills it:
- add_missing() runs when the server starts. It adds the rows of seed/ that aren't in the database
  yet, so new ideas in seed/ideas.json appear after a restart, and links pictures made since.
  It never changes a row that is there, so changes made in the database stay.
- update_all() writes every row again from seed/ (`python -m seed.load --update`). It keeps
  is_enabled, which may have been changed by hand, and adds nothing back that was switched off.
"""
import logging

from fastapi import Request
from sqlalchemy import select
from sqlalchemy.orm import Session, selectinload

import seed
import storage
from models import PROMPT_WORD_KINDS, Idea, PromptTip, PromptWord, PromptWordGroup, Style, Theme
from styles import ASPECT_RATIOS

AUTO = "auto"

log = logging.getLogger(__name__)


def add_missing(db: Session) -> dict[str, int]:
    """Adds what seed/ has and the database hasn't. Returns how many rows were added, per table."""
    return _sync(db, update=False)


def update_all(db: Session) -> dict[str, int]:
    """Writes every seed row again, adding the missing ones. Returns how many rows were added."""
    return _sync(db, update=True)


def _sync(db: Session, update: bool) -> dict[str, int]:
    added = {"themes": 0, "styles": 0, "ideas": 0, "prompt_tips": 0, "prompt_word_groups": 0}

    themes = {row.id: row for row in db.scalars(select(Theme))}
    for order, data in enumerate(seed.read("themes")):
        row = themes.get(data["id"])
        if row is None:
            row = themes[data["id"]] = Theme(id=data["id"])
            db.add(row)
            added["themes"] += 1
        elif not update:
            continue
        row.name = data["name"]
        row.description = data.get("description", "")
        row.sort_order = order

    styles = {row.id: row for row in db.scalars(select(Style))}
    for order, data in enumerate(seed.read("styles")):
        row = styles.get(data["id"])
        picture = seed.picture_path("styles", data["id"])
        if row is None:
            row = styles[data["id"]] = Style(id=data["id"])
            db.add(row)
            added["styles"] += 1
        elif not update:
            row.picture = row.picture or picture
            continue
        row.name = data["name"]
        row.description = data.get("description", "")
        row.prompt_words = data.get("prompt_words") or None
        row.is_monochrome = bool(data.get("monochrome", False))
        row.picture = picture or row.picture
        row.sort_order = order
    db.flush()

    ideas = {row.id: row for row in db.scalars(select(Idea))}
    for order, data in enumerate(seed.read("ideas")):
        row = ideas.get(data["id"])
        picture = seed.picture_path("ideas", data["id"])
        if row is None:
            row = ideas[data["id"]] = Idea(id=data["id"])
            db.add(row)
            added["ideas"] += 1
        elif not update:
            row.picture = row.picture or picture
            continue
        row.title = data["title"]
        row.prompt = data["prompt"]
        row.theme_id = data.get("theme") if data.get("theme") in themes else None
        row.style_id = data.get("style") if data.get("style") in styles else None
        ratio = data.get("aspect_ratio")
        row.aspect_ratio = ratio if ratio in ASPECT_RATIOS else "1:1"
        row.tags = [str(tag) for tag in data.get("tags", [])]
        row.picture = picture or row.picture
        row.sort_order = order

    tips = {row.id: row for row in db.scalars(select(PromptTip))}
    for order, data in enumerate(seed.read("tips")):
        row = tips.get(data["id"])
        if row is None:
            row = tips[data["id"]] = PromptTip(id=data["id"])
            db.add(row)
            added["prompt_tips"] += 1
        elif not update:
            continue
        row.title = data["title"]
        row.body = data["body"]
        row.example_before = data.get("before", "")
        row.example_after = data.get("after", "")
        row.sort_order = order

    groups = {row.id: row for row in db.scalars(select(PromptWordGroup).options(selectinload(PromptWordGroup.words)))}
    for order, data in enumerate(seed.read("prompt_words")):
        row = groups.get(data["id"])
        if row is None:
            row = groups[data["id"]] = PromptWordGroup(id=data["id"])
            db.add(row)
            added["prompt_word_groups"] += 1
        elif not update:
            continue
        row.name = data["name"]
        row.kind = data.get("kind") if data.get("kind") in PROMPT_WORD_KINDS else "words"
        row.sort_order = order
        # The group's words become the seed's words, in the seed's order. The old ones go first,
        # so a word that stays doesn't clash with itself.
        if row.words:
            row.words.clear()
            db.flush()
        row.words.extend(PromptWord(text=text, sort_order=index)
                         for index, text in enumerate(dict.fromkeys(data["words"])))

    db.commit()
    return added


def upload_pictures(db: Session) -> int:
    """With Cloudinary set up, moves pictures that are still files in seed/pictures to Cloudinary
    and points their rows there. Returns how many were uploaded."""
    if not storage.cloudinary_is_set_up():
        return 0
    store = storage.backend(storage.CLOUDINARY)
    uploaded = 0
    for model, kind in ((Style, "styles"), (Idea, "ideas")):
        for row in db.scalars(select(model).where(model.picture.is_not(None))):
            path = seed.PICTURES / row.picture
            if row.picture.startswith(("http://", "https://")) or not path.is_file():
                continue
            try:
                row.picture = store.save_public(f"content/{kind}/{row.id}", path)
            except Exception:  # noqa: BLE001 - keep the local picture and try again on the next start
                log.exception("Couldn't upload %s to Cloudinary", path.name)
                db.rollback()
                continue
            db.commit()
            uploaded += 1
    return uploaded


# Reading

def normalize_style(db: Session, style: str | None) -> str:
    """The style if the app offers it, else "auto"."""
    if not style or style == AUTO:
        return AUTO
    row = db.get(Style, style)
    return row.id if row is not None and row.is_enabled else AUTO


def style_words(db: Session, style: str | None) -> str | None:
    """The words a style adds to the prompt. A style switched off since still adds its words."""
    row = db.get(Style, style) if style else None
    return row.prompt_words if row is not None else None


def idea_is_offered(db: Session, key: str) -> bool:
    row = db.get(Idea, key)
    return row is not None and row.is_enabled


def picture_url(picture: str | None, request: Request) -> str | None:
    """A whole address for a picture: those in seed/pictures are served under /content."""
    if not picture:
        return None
    if picture.startswith(("http://", "https://")):
        return picture
    return str(request.base_url).rstrip("/") + "/content/" + picture.lstrip("/")


def offered(db: Session) -> dict[str, list]:
    """Everything the app shows, in order: only rows that are switched on."""
    def rows(model):
        return list(db.scalars(select(model).where(model.is_enabled.is_(True)).order_by(model.sort_order, model.id)))

    themes = rows(Theme)
    theme_ids = {theme.id for theme in themes}
    styles = rows(Style)
    style_ids = {style.id for style in styles}
    ideas = [idea for idea in rows(Idea) if idea.theme_id is None or idea.theme_id in theme_ids]
    groups = list(db.scalars(
        select(PromptWordGroup).where(PromptWordGroup.is_enabled.is_(True))
        .options(selectinload(PromptWordGroup.words)).order_by(PromptWordGroup.sort_order, PromptWordGroup.id)
    ))
    return {
        "themes": themes,
        "styles": styles,
        "ideas": ideas,
        "style_ids": style_ids,
        "tips": rows(PromptTip),
        "groups": groups,
    }
