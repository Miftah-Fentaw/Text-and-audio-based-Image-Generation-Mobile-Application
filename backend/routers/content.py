"""The app's content: themes, styles, ideas, prompt tips and prompt words, all from the database.

Anyone may read it, signed in or not, so the welcome pages can show it too. The answer carries an
ETag: the app sends it back in If-None-Match and gets 304 Not Modified when nothing changed.
"""
import hashlib

from fastapi import APIRouter, Depends, Request, Response
from sqlalchemy.orm import Session

from database import get_db
from schemas import ContentOut, IdeaOut, PromptWordGroupOut, StyleOut, ThemeOut, TipOut
from services import content as content_service
from services.content import AUTO, picture_url

router = APIRouter(prefix="/api", tags=["content"])


def build(db: Session, request: Request) -> ContentOut:
    found = content_service.offered(db)
    return ContentOut(
        themes=[ThemeOut(id=row.id, name=row.name, description=row.description) for row in found["themes"]],
        styles=[
            StyleOut(id=row.id, name=row.name, description=row.description, prompt_words=row.prompt_words,
                     monochrome=row.is_monochrome, picture_url=picture_url(row.picture, request))
            for row in found["styles"]
        ],
        ideas=[
            IdeaOut(id=row.id, title=row.title, prompt=row.prompt, theme=row.theme_id,
                    style=row.style_id if row.style_id in found["style_ids"] else AUTO,
                    aspect_ratio=row.aspect_ratio, tags=list(row.tags or []),
                    picture_url=picture_url(row.picture, request))
            for row in found["ideas"]
        ],
        tips=[TipOut(id=row.id, title=row.title, body=row.body, before=row.example_before, after=row.example_after)
              for row in found["tips"]],
        prompt_words=[
            PromptWordGroupOut(id=row.id, name=row.name, kind=row.kind, words=[word.text for word in row.words])
            for row in found["groups"]
        ],
    )


@router.get("/content", response_model=ContentOut, responses={304: {"description": "Not changed"}})
def get_content(request: Request, response: Response, db: Session = Depends(get_db)):
    body = build(db, request)
    etag = '"' + hashlib.sha256(body.model_dump_json().encode()).hexdigest()[:32] + '"'
    if etag in request.headers.get("if-none-match", ""):
        return Response(status_code=304, headers={"ETag": etag})
    response.headers["ETag"] = etag
    response.headers["Cache-Control"] = "no-cache"
    return body
