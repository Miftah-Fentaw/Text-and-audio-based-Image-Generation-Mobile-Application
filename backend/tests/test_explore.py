from config import settings


def ids(page):
    return [item["id"] for item in page["items"]]


def test_public_images_are_in_explore_with_their_prompt_and_author(ada, grace):
    shared = ada.make_image("a lighthouse at dusk", style="photo", visibility="public")
    ada.make_image("my private cat")

    page = grace.get("/api/feed").json()
    assert ids(page) == [shared["id"]]
    item = page["items"][0]
    assert item["prompt"] == "a lighthouse at dusk"
    assert item["style"] == "photo"
    assert item["author"]["name"] == "Ada"
    assert item["is_mine"] is False
    assert item["image_url"] and item["thumbnail_url"]
    assert grace.get(f"/api/feed/{shared['id']}").json()["author"]["id"] == str(ada.id)
    assert ada.get("/api/feed").json()["items"][0]["is_mine"] is True


def test_making_an_image_private_takes_it_out_of_explore(ada, grace):
    image = ada.make_image("a lighthouse", visibility="public")
    first_published = image["published_at"]
    assert ada.patch(f"/api/generations/{image['id']}", json={"visibility": "private"}).json()["visibility"] \
        == "private"
    assert grace.get("/api/feed").json()["items"] == []
    assert grace.get(f"/api/feed/{image['id']}").status_code == 404

    # Sharing again keeps its first date, so it can't be pushed to the top that way
    again = ada.patch(f"/api/generations/{image['id']}", json={"visibility": "public"}).json()
    assert again["published_at"] == first_published
    assert ids(grace.get("/api/feed").json()) == [image["id"]]


def test_sharing_an_older_image_publishes_it_now(ada, grace):
    image = ada.make_image("an old sketch")
    assert image["published_at"] is None
    shared = ada.patch(f"/api/generations/{image['id']}", json={"visibility": "public"}).json()
    assert shared["published_at"] is not None
    assert ids(grace.get("/api/feed").json()) == [image["id"]]


def test_hearts_count_and_show_in_liked(ada, grace):
    shared = ada.make_image("a lighthouse", visibility="public")
    other = ada.make_image("a forest", visibility="public")
    private = ada.make_image("private")

    first = grace.put(f"/api/favorites/{shared['id']}").json()
    assert first == {"id": shared["id"], "is_favorite": True, "favorite_count": 1}
    # Twice is the same as once
    assert grace.put(f"/api/favorites/{shared['id']}").json()["favorite_count"] == 1
    assert grace.put(f"/api/favorites/{private['id']}").status_code == 404

    assert ids(grace.get("/api/feed", params={"sort": "liked"}).json()) == [shared["id"]]
    assert ids(grace.get("/api/feed", params={"sort": "top"}).json()) == [shared["id"], other["id"]]
    assert grace.get("/api/feed").json()["items"][1]["is_favorite"] is True
    assert grace.get("/api/favorites").json()["ids"] == [shared["id"]]

    removed = grace.delete(f"/api/favorites/{shared['id']}").json()
    assert removed == {"id": shared["id"], "is_favorite": False, "favorite_count": 0}
    assert grace.delete(f"/api/favorites/{shared['id']}").json()["favorite_count"] == 0


def test_own_private_images_can_have_hearts(ada):
    image = ada.make_image()
    assert ada.put(f"/api/favorites/{image['id']}").json()["is_favorite"] is True
    assert ada.get("/api/history").json()["items"][0]["is_favorite"] is True
    assert ada.get("/api/me").json()["stats"]["favorites"] == 1


def test_search_needs_every_word(ada, grace):
    fox = ada.make_image("A red FOX in the snow", visibility="public")
    ada.make_image("a red balloon", visibility="public")
    assert ids(grace.get("/api/feed", params={"q": "red fox"}).json()) == [fox["id"]]
    assert len(grace.get("/api/feed", params={"q": "red"}).json()["items"]) == 2


def test_explore_comes_in_pages(ada, grace):
    made = [ada.make_image(f"picture {n}", visibility="public")["id"] for n in range(5)]
    for sort in ("new", "top"):
        seen, cursor = [], None
        while True:
            page = grace.get("/api/feed", params={"limit": 2, "sort": sort, "cursor": cursor}).json()
            seen += ids(page)
            cursor = page["next_cursor"]
            if cursor is None:
                break
        assert sorted(seen) == sorted(made)
        assert len(seen) == 5


def test_one_persons_images_and_profile(ada, grace):
    ada_image = ada.make_image("ada's", visibility="public")
    grace.make_image("grace's", visibility="public")
    grace.put(f"/api/favorites/{ada_image['id']}")
    assert ids(grace.get("/api/feed", params={"user_id": str(ada.id)}).json()) == [ada_image["id"]]
    profile = grace.get(f"/api/users/{ada.id}").json()
    assert profile["name"] == "Ada"
    assert profile["public_images"] == 1
    assert profile["favorites_received"] == 1


def test_reports_hide_an_image_after_enough_people(ada, grace, client, monkeypatch):
    from conftest import Person

    monkeypatch.setattr(settings, "REPORTS_TO_HIDE", 2)
    image = ada.make_image("something", visibility="public")
    assert ada.post(f"/api/feed/{image['id']}/report", json={"reason": "spam"}).status_code == 400
    assert grace.post(f"/api/feed/{image['id']}/report", json={"reason": "nonsense"}).status_code == 422
    assert grace.post(f"/api/feed/{image['id']}/report", json={"reason": "spam"}).status_code == 204
    # The same person again doesn't count twice
    assert grace.post(f"/api/feed/{image['id']}/report", json={"reason": "spam"}).status_code == 204
    # Gone for the one who reported it, still there for everyone else
    assert grace.get("/api/feed").json()["items"] == []
    third = Person(client, "Linus")
    assert ids(third.get("/api/feed").json()) == [image["id"]]

    assert third.post(f"/api/feed/{image['id']}/report", json={"reason": "violent"}).status_code == 204
    # Hidden for everyone once enough people reported it
    assert ids(Person(client, "Barbara").get("/api/feed").json()) == []
    # The owner still has it
    assert ada.get(f"/api/generations/{image['id']}").json()["status"] == "completed"


def test_saved_ideas(ada):
    assert ada.put("/api/saved-ideas/fox").status_code == 204
    assert ada.put("/api/saved-ideas/fox").status_code == 204
    assert ada.put("/api/saved-ideas/whale").status_code == 204
    assert ada.get("/api/saved-ideas").json()["ids"] == ["fox", "whale"]
    assert ada.delete("/api/saved-ideas/fox").status_code == 204
    assert ada.get("/api/saved-ideas").json()["ids"] == ["whale"]
    assert ada.put("/api/saved-ideas/Not%20an%20idea").status_code == 422
