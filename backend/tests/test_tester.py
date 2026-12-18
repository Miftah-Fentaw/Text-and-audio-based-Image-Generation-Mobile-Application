import secrets
import time

import jwt

import auth
from config import settings
from conftest import make_token


def bearer(token):
    return {"Authorization": f"Bearer {token}"}


def sign_in(client, key):
    return client.post("/api/test-sign-in", json={"key": key})


def test_test_users_sign_in_without_supabase_and_can_make_images(client):
    response = sign_in(client, secrets.token_urlsafe(32))
    assert response.status_code == 200, response.text
    session = response.json()
    assert session["token_type"] == "bearer"
    assert session["expires_in"] == auth.TEST_SESSION_SECONDS
    assert session["user"]["name"] == "Test user"
    assert session["user"]["is_anonymous"] is True
    assert session["user"]["email"] is None

    headers = bearer(session["access_token"])
    assert client.get("/api/me", headers=headers).json()["id"] == session["user"]["id"]
    made = client.post("/api/generate/text", json={"prompt": "a lighthouse at dawn"}, headers=headers)
    assert made.status_code == 202, made.text
    image = client.get(f"/api/generations/{made.json()['id']}", headers=headers).json()
    assert image["status"] == "completed"


def test_the_same_key_is_the_same_test_user(client):
    key = secrets.token_urlsafe(32)
    first = sign_in(client, key).json()
    client.patch("/api/me", json={"name": "Tess"}, headers=bearer(first["access_token"]))
    again = sign_in(client, key).json()
    assert again["user"]["id"] == first["user"]["id"]
    assert again["user"]["name"] == "Tess"
    other = sign_in(client, secrets.token_urlsafe(32)).json()
    assert other["user"]["id"] != first["user"]["id"]


def test_short_keys_are_refused(client):
    assert sign_in(client, "short").status_code == 422


def test_test_sign_in_can_be_turned_off(client, monkeypatch):
    token = sign_in(client, secrets.token_urlsafe(32)).json()["access_token"]
    monkeypatch.setattr(settings, "TEST_SIGN_IN_ENABLED", False)
    assert sign_in(client, secrets.token_urlsafe(32)).status_code == 404
    response = client.get("/api/me", headers=bearer(token))
    assert response.status_code == 401
    assert "turned off" in response.json()["detail"]


def test_test_tokens_need_this_servers_secret(client):
    user = auth.tester_id(secrets.token_urlsafe(32))
    claims = {"sub": str(user), "iss": auth.TEST_ISSUER, "aud": auth.TEST_ISSUER,
              "exp": int(time.time()) + 600, "is_anonymous": True}
    forged = jwt.encode(claims, "another-secret-that-is-long-enough-for-hs256", algorithm="HS256")
    assert client.get("/api/me", headers=bearer(forged)).status_code == 401
    # Signed with the Supabase secret, but claiming to be a test token
    assert client.get("/api/me", headers=bearer(make_token(user, issuer=auth.TEST_ISSUER))).status_code == 401
