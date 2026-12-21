"""Hearts and saved ideas."""
import re
import uuid

from fastapi import APIRouter, Depends, HTTPException, Path, status
from sqlalchemy import delete, select, update
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from auth import current_user
from database import get_db
from models import COMPLETED, Favorite, Generation, SavedIdea, User
from schemas import FavoriteOut, IdsOut
from services.content import idea_is_offered

router = APIRouter(prefix="/api", tags=["library"])

IDEA_KEY = re.compile(r"^[a-z0-9_-]{1,64}$")


@router.get("/favorites", response_model=IdsOut)
def list_favorites(user: User = Depends(current_user), db: Session = Depends(get_db)) -> IdsOut:
    """Ids of every image the user gave a heart: their own, and public ones."""
    ids = db.scalars(select(Favorite.generation_id).where(Favorite.user_id == user.id)
                     .order_by(Favorite.created_at.desc()))
    return IdsOut(ids=[str(i) for i in ids])


def _answer(db: Session, user: User, generation: Generation) -> FavoriteOut:
    db.refresh(generation)
    liked = db.get(Favorite, (user.id, generation.id)) is not None
    return FavoriteOut(id=generation.id, is_favorite=liked, favorite_count=generation.favorite_count)


@router.put("/favorites/{generation_id}", response_model=FavoriteOut)
def add_favorite(generation_id: uuid.UUID, user: User = Depends(current_user),
                 db: Session = Depends(get_db)) -> FavoriteOut:
    generation = db.get(Generation, generation_id)
    allowed = generation is not None and (
        generation.in_feed or (generation.user_id == user.id and generation.status == COMPLETED))
    if not allowed:
        raise HTTPException(status.HTTP_404_NOT_FOUND, "This image isn't there any more.")
    db.add(Favorite(user_id=user.id, generation_id=generation.id))
    try:
        db.flush()
    except IntegrityError:
        # Already a favourite
        db.rollback()
        return _answer(db, user, generation)
    db.execute(update(Generation).where(Generation.id == generation.id)
               .values(favorite_count=Generation.favorite_count + 1))
    db.commit()
    return _answer(db, user, generation)


@router.delete("/favorites/{generation_id}", response_model=FavoriteOut)
def remove_favorite(generation_id: uuid.UUID, user: User = Depends(current_user),
                    db: Session = Depends(get_db)) -> FavoriteOut:
    generation = db.get(Generation, generation_id)
    if generation is None:
        raise HTTPException(status.HTTP_404_NOT_FOUND, "This image isn't there any more.")
    removed = db.execute(delete(Favorite).where(Favorite.user_id == user.id,
                                                Favorite.generation_id == generation.id)).rowcount
    if removed:
        db.execute(update(Generation).where(Generation.id == generation.id, Generation.favorite_count > 0)
                   .values(favorite_count=Generation.favorite_count - 1))
    db.commit()
    return _answer(db, user, generation)


@router.get("/saved-ideas", response_model=IdsOut)
def list_saved_ideas(user: User = Depends(current_user), db: Session = Depends(get_db)) -> IdsOut:
    keys = db.scalars(select(SavedIdea.idea_key).where(SavedIdea.user_id == user.id)
                      .order_by(SavedIdea.created_at))
    return IdsOut(ids=list(keys))


def _key(idea_key: str) -> str:
    if not IDEA_KEY.match(idea_key):
        raise HTTPException(status.HTTP_422_UNPROCESSABLE_CONTENT, "That isn't an idea.")
    return idea_key


@router.put("/saved-ideas/{idea_key}", status_code=status.HTTP_204_NO_CONTENT)
def save_idea(idea_key: str = Path(...), user: User = Depends(current_user), db: Session = Depends(get_db)) -> None:
    key = _key(idea_key)
    if not idea_is_offered(db, key):
        raise HTTPException(status.HTTP_404_NOT_FOUND, "That idea isn't there any more.")
    if db.get(SavedIdea, (user.id, key)) is None:
        db.add(SavedIdea(user_id=user.id, idea_key=key))
        try:
            db.commit()
        except IntegrityError:
            db.rollback()


@router.delete("/saved-ideas/{idea_key}", status_code=status.HTTP_204_NO_CONTENT)
def forget_idea(idea_key: str = Path(...), user: User = Depends(current_user),
                db: Session = Depends(get_db)) -> None:
    db.execute(delete(SavedIdea).where(SavedIdea.user_id == user.id, SavedIdea.idea_key == _key(idea_key)))
    db.commit()
