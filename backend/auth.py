"""Who is asking. The app signs in with Supabase Auth and sends the access token it gets:

    Authorization: Bearer <Supabase access token>

The token is checked here, without asking Supabase each time: with the project's public keys
(JWKS) for projects with JWT signing keys, or with the legacy JWT secret for older projects.
The first request of a new user adds them to the users table.

Debug builds can also sign in as a test user, without Supabase: POST /api/test-sign-in gives
a token this server signs itself. Only while TEST_SIGN_IN_ENABLED is on.
"""
import logging
import secrets
import time
import uuid
from datetime import timedelta, timezone

import httpx
import jwt
from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from config import settings
from database import get_db
from models import User, now

log = logging.getLogger(__name__)

ASYMMETRIC = ("RS256", "ES256", "EdDSA")
_bearer = HTTPBearer(auto_error=False)
_jwks_client: jwt.PyJWKClient | None = None

# Test sessions: issued and checked by this server only
TEST_ISSUER = "media-hub-test"
TEST_SESSION_SECONDS = 24 * 60 * 60
_TEST_USERS = uuid.UUID("5d1c2b7e-8f0a-4c3e-9b6d-2a4f7e1c9d38")
_test_secret = settings.TEST_SIGN_IN_SECRET or secrets.token_urlsafe(48)


class AuthError(Exception):
    pass


def _jwks() -> jwt.PyJWKClient:
    global _jwks_client
    if _jwks_client is None:
        _jwks_client = jwt.PyJWKClient(
            f"{settings.SUPABASE_URL}/auth/v1/.well-known/jwks.json", cache_keys=True, lifespan=600, timeout=10
        )
    return _jwks_client


def tester_id(key: str) -> uuid.UUID:
    """The test user a key signs in as. The key can't be worked out from the id."""
    return uuid.uuid5(_TEST_USERS, key)


def tester_token(user_id: uuid.UUID) -> str:
    issued = int(time.time())
    claims = {
        "sub": str(user_id),
        "iss": TEST_ISSUER,
        "aud": TEST_ISSUER,
        "iat": issued,
        "exp": issued + TEST_SESSION_SECONDS,
        "is_anonymous": True,
    }
    return jwt.encode(claims, _test_secret, algorithm="HS256")


def _verify_test_token(token: str) -> dict:
    if not settings.TEST_SIGN_IN_ENABLED:
        raise AuthError("Test sign-in is turned off on this server. Sign in with Google.")
    try:
        return jwt.decode(
            token,
            _test_secret,
            algorithms=["HS256"],
            audience=TEST_ISSUER,
            issuer=TEST_ISSUER,
            options={"require": ["exp", "sub"]},
            leeway=30,
        )
    except jwt.ExpiredSignatureError as e:
        raise AuthError("Your session has ended. Sign in again.") from e
    except jwt.PyJWTError as e:
        # Also when the server restarted with a new TEST_SIGN_IN_SECRET: the app signs in again
        raise AuthError("The sign-in couldn't be checked. Sign in again.") from e


def verify_token(token: str) -> dict:
    """The claims of a valid Supabase access token, or test token. Raises AuthError otherwise."""
    try:
        algorithm = jwt.get_unverified_header(token).get("alg")
        issuer = jwt.decode(token, options={"verify_signature": False}).get("iss")
    except jwt.PyJWTError as e:
        raise AuthError("The sign-in token can't be read. Sign in again.") from e

    if issuer == TEST_ISSUER:
        return _verify_test_token(token)

    if algorithm == "HS256":
        if not settings.SUPABASE_JWT_SECRET:
            raise AuthError("The server has no SUPABASE_JWT_SECRET to check this sign-in.")
        key = settings.SUPABASE_JWT_SECRET
    elif algorithm in ASYMMETRIC:
        if not settings.SUPABASE_URL:
            raise AuthError("The server has no SUPABASE_URL to check this sign-in.")
        try:
            key = _jwks().get_signing_key_from_jwt(token).key
        except jwt.PyJWKClientError as e:
            raise AuthError("The server couldn't get Supabase's keys to check this sign-in.") from e
    else:
        raise AuthError("This sign-in token isn't from Supabase.")

    try:
        return jwt.decode(
            token,
            key,
            algorithms=[algorithm],
            audience=settings.SUPABASE_JWT_AUDIENCE,
            issuer=f"{settings.SUPABASE_URL}/auth/v1" if settings.SUPABASE_URL else None,
            options={"require": ["exp", "sub"]},
            leeway=30,
        )
    except jwt.ExpiredSignatureError as e:
        raise AuthError("Your session has ended. Sign in again.") from e
    except jwt.PyJWTError as e:
        raise AuthError("The sign-in couldn't be checked. Sign in again.") from e


def _name_from(claims: dict) -> str:
    meta = claims.get("user_metadata") or {}
    name = meta.get("full_name") or meta.get("name")
    if not name and claims.get("email"):
        name = claims["email"].split("@")[0]
    return (name or "Guest").strip()[:80]


def _avatar_from(claims: dict) -> str | None:
    meta = claims.get("user_metadata") or {}
    return meta.get("avatar_url") or meta.get("picture")


def current_user(
    credentials: HTTPAuthorizationCredentials | None = Depends(_bearer),
    db: Session = Depends(get_db),
) -> User:
    if credentials is None or credentials.scheme.lower() != "bearer":
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "Sign in to continue.",
                            headers={"WWW-Authenticate": "Bearer"})
    try:
        claims = verify_token(credentials.credentials)
        user_id = uuid.UUID(str(claims["sub"]))
    except (AuthError, ValueError) as e:
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, str(e) or "Sign in again.",
                            headers={"WWW-Authenticate": "Bearer"}) from e

    user = db.get(User, user_id)
    if user is None:
        user = User(
            id=user_id,
            email=claims.get("email") or None,
            name=_name_from(claims),
            avatar_url=_avatar_from(claims),
            is_anonymous=bool(claims.get("is_anonymous")),
        )
        db.add(user)
        try:
            db.commit()
        except IntegrityError:
            # Two first requests at once: the other one made the row
            db.rollback()
            user = db.get(User, user_id)
            if user is None:
                raise
        return user

    changed = False
    seen = user.last_seen_at if user.last_seen_at.tzinfo else user.last_seen_at.replace(tzinfo=timezone.utc)
    if now() - seen > timedelta(minutes=10):
        user.last_seen_at = now()
        changed = True
    email = claims.get("email") or None
    if email and email != user.email:
        user.email = email
        changed = True
    if user.is_anonymous and not claims.get("is_anonymous"):
        user.is_anonymous = False
        changed = True
    if not user.avatar_url and _avatar_from(claims):
        user.avatar_url = _avatar_from(claims)
        changed = True
    if changed:
        db.commit()
    return user


def delete_supabase_user(user_id: uuid.UUID) -> bool:
    """Removes the user from Supabase Auth too. Needs SUPABASE_SERVICE_ROLE_KEY."""
    if not (settings.SUPABASE_URL and settings.SUPABASE_SERVICE_ROLE_KEY):
        return False
    key = settings.SUPABASE_SERVICE_ROLE_KEY
    try:
        response = httpx.delete(
            f"{settings.SUPABASE_URL}/auth/v1/admin/users/{user_id}",
            headers={"apikey": key, "Authorization": f"Bearer {key}"},
            timeout=15,
        )
    except httpx.HTTPError:
        log.exception("Couldn't delete Supabase user %s", user_id)
        return False
    if response.status_code not in (200, 204, 404):
        log.warning("Supabase didn't delete user %s: %s %s", user_id, response.status_code, response.text[:200])
        return False
    return True
