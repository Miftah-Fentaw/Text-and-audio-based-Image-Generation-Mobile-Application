import uuid

import jwt
from cryptography.hazmat.primitives.asymmetric import ec

from conftest import make_token


def bearer(token):
    return {"Authorization": f"Bearer {token}"}


def test_health_says_what_is_set_up(client):
    body = client.get("/").json()
    assert body["status"] == "online"
    assert body["database"] == "connected"
    assert body["storage"] == "local"
    assert body["models"] == 1
    assert body["voice"] is False


def test_requests_without_a_valid_token_are_refused(client):
    user = uuid.uuid4()
    assert client.get("/api/me").status_code == 401
    assert client.get("/api/me", headers=bearer("not-a-token")).status_code == 401
    assert client.get("/api/me", headers=bearer(make_token(user, expires_in=-120))).status_code == 401
    assert client.get("/api/me", headers=bearer(make_token(user, audience="anon"))).status_code == 401
    assert client.get("/api/me", headers=bearer(make_token(user, issuer="https://other.supabase.co/auth/v1"))) \
        .status_code == 401
    wrong_key = make_token(user, secret="another-secret-that-is-long-enough-for-hs256")
    response = client.get("/api/me", headers=bearer(wrong_key))
    assert response.status_code == 401
    assert response.json()["detail"]


def test_a_sign_in_that_cannot_be_checked_is_not_refused(client, monkeypatch):
    """The app ends the session on a 401, so trouble reaching Supabase must not look like one."""
    key = ec.generate_private_key(ec.SECP256R1())
    token = jwt.encode({"sub": str(uuid.uuid4())}, key, algorithm="ES256", headers={"kid": "k1"})

    def answer(error):
        def get_signing_key(self, _token):
            raise error
        monkeypatch.setattr(jwt.PyJWKClient, "get_signing_key_from_jwt", get_signing_key)
        return client.get("/api/me", headers=bearer(token))

    response = answer(jwt.PyJWKClientConnectionError("no route"))
    assert response.status_code == 503
    assert "Try again" in response.json()["detail"]
    assert answer(jwt.PyJWKClientError("no such key")).status_code == 401


def test_first_request_adds_the_user_from_the_token(client):
    user = uuid.uuid4()
    me = client.get("/api/me", headers=bearer(make_token(user, "ada@example.test", "Ada Lovelace"))).json()
    assert me["id"] == str(user)
    assert me["name"] == "Ada Lovelace"
    assert me["email"] == "ada@example.test"
    assert me["avatar_url"] == "https://example.test/a.png"
    assert me["default_visibility"] == "private"
    assert me["stats"] == {"images": 0, "public_images": 0, "favorites": 0, "spoken": 0}
    assert me["limits"] == {"daily": 50, "used_today": 0}


def test_supabase_guest_sessions_are_refused(client):
    response = client.get("/api/me", headers=bearer(make_token(uuid.uuid4(), anonymous=True)))
    assert response.status_code == 401
    assert response.json()["detail"] == "Sign in with Google to continue."


def test_accounts_without_a_name_get_a_plain_one(client):
    me = client.get("/api/me", headers=bearer(make_token(uuid.uuid4(), email=None, name=""))).json()
    assert me["name"] == "Guest"
    assert me["email"] is None
    assert "is_anonymous" not in me


def test_name_and_default_visibility_can_change(ada):
    ada.get("/api/me")
    me = ada.patch("/api/me", json={"name": "  Countess  ", "default_visibility": "public"}).json()
    assert me["name"] == "Countess"
    assert me["default_visibility"] == "public"
    assert ada.patch("/api/me", json={"name": "   "}).status_code == 422
    # The token's name doesn't overwrite a name changed in the app
    assert ada.get("/api/me").json()["name"] == "Countess"


def test_deleting_the_account_removes_everything_and_takes_back_hearts(ada, grace):
    shared = grace.make_image("a lighthouse at dusk", visibility="public")
    ada.make_image()
    ada.put(f"/api/favorites/{shared['id']}")
    ada.put("/api/saved-ideas/fox")
    assert grace.get(f"/api/generations/{shared['id']}").json()["favorite_count"] == 1

    assert ada.delete("/api/me").status_code == 204
    assert grace.get(f"/api/generations/{shared['id']}").json()["favorite_count"] == 0
    # A new request with the same token starts a new, empty account
    me = ada.get("/api/me").json()
    assert me["stats"]["images"] == 0
    assert ada.get("/api/saved-ideas").json()["ids"] == []
