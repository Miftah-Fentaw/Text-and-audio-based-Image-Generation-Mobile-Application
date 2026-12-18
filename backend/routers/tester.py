"""Test sign-in for debug builds of the app: no Supabase, no Google. Only while TEST_SIGN_IN_ENABLED is on."""
from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from auth import TEST_SESSION_SECONDS, tester_id, tester_token
from config import settings
from database import get_db
from models import User, now
from routers.me import me_out
from schemas import TesterSessionOut, TesterSignIn

router = APIRouter(prefix="/api", tags=["account"])

TEST_USER_NAME = "Test user"


@router.post("/test-sign-in", response_model=TesterSessionOut)
def sign_in_as_tester(payload: TesterSignIn, db: Session = Depends(get_db)) -> TesterSessionOut:
    """Signs in as the test user of a key, made on its first sign-in. The same key is the same user."""
    if not settings.TEST_SIGN_IN_ENABLED:
        # As if the route weren't there
        raise HTTPException(status.HTTP_404_NOT_FOUND, "Not Found")
    user_id = tester_id(payload.key)
    user = db.get(User, user_id)
    if user is None:
        user = User(id=user_id, name=TEST_USER_NAME, is_anonymous=True)
        db.add(user)
        try:
            db.commit()
        except IntegrityError:
            # Two first sign-ins at once: the other one made the row
            db.rollback()
            user = db.get(User, user_id)
            if user is None:
                raise
    else:
        user.last_seen_at = now()
        db.commit()
    return TesterSessionOut(access_token=tester_token(user_id), expires_in=TEST_SESSION_SECONDS,
                            user=me_out(db, user))
