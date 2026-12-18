import uuid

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


def test_anonymous_test_users_get_a_plain_name(client):
    user = uuid.uuid4()
    me = client.get("/api/me", headers=bearer(make_token(user, email=None, name="", anonymous=True))).json()
    assert me["is_anonymous"] is True
    assert me["name"] == "Guest"
    assert me["email"] is None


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
