from conftest import Person


def ids(page):
    return [item["id"] for item in page["items"]]


def test_activity_shows_who_hearted_your_images(ada, grace, client):
    shared = ada.make_image("a lighthouse at dusk", visibility="public")
    other = ada.make_image("a fox in the snow", visibility="public")
    # Your own hearts aren't news
    ada.put(f"/api/favorites/{shared['id']}")
    grace.put(f"/api/favorites/{shared['id']}")
    linus = Person(client, "Linus")
    linus.put(f"/api/favorites/{other['id']}")

    items = ada.get("/api/me/activity").json()["items"]
    assert [(item["image_id"], item["by"]["name"]) for item in items] == [
        (other["id"], "Linus"), (shared["id"], "Grace")]
    first = items[1]
    assert first["prompt"] == "a lighthouse at dusk"
    assert first["thumbnail_url"]
    assert first["is_public"] is True
    assert first["by"]["id"] == str(grace.id)
    assert first["at"]
    assert grace.get("/api/me/activity").json() == {"items": [], "next_cursor": None}


def test_activity_comes_in_pages_and_stays_after_making_an_image_private(ada, grace, client):
    image = ada.make_image("a red kite", visibility="public")
    people = [grace] + [Person(client, f"Fan{n}") for n in range(2)]
    for person in people:
        person.put(f"/api/favorites/{image['id']}")
    ada.patch(f"/api/generations/{image['id']}", json={"visibility": "private"})

    seen, cursor = [], None
    while True:
        page = ada.get("/api/me/activity", params={"limit": 2, **({"cursor": cursor} if cursor else {})}).json()
        seen += [item["by"]["name"] for item in page["items"]]
        assert all(item["is_public"] is False for item in page["items"])
        cursor = page["next_cursor"]
        if not cursor:
            break
    assert sorted(seen) == sorted(person.name for person in people)
    assert ada.get("/api/me/activity", params={"cursor": "not-a-cursor"}).status_code == 400


def test_reported_images_can_be_seen_and_shown_again(ada, grace):
    image = ada.make_image("a noisy poster", visibility="public")
    assert grace.get("/api/reports").json() == {"items": []}
    assert grace.post(f"/api/feed/{image['id']}/report", json={"reason": "spam"}).status_code == 204
    assert ids(grace.get("/api/feed").json()) == []

    reported = grace.get("/api/reports").json()["items"]
    assert [(item["image"]["id"], item["reason"]) for item in reported] == [(image["id"], "spam")]
    assert reported[0]["image"]["author"]["name"] == "Ada"
    assert reported[0]["reported_at"]

    assert grace.delete(f"/api/feed/{image['id']}/report").status_code == 204
    assert ids(grace.get("/api/feed").json()) == [image["id"]]
    assert grace.get("/api/reports").json() == {"items": []}
    assert grace.delete(f"/api/feed/{image['id']}/report").status_code == 404
    # Reporting again counts once more, as before
    assert grace.post(f"/api/feed/{image['id']}/report", json={"reason": "other"}).status_code == 204
    assert grace.get("/api/reports").json()["items"][0]["reason"] == "other"


def test_reported_images_made_private_are_left_out(ada, grace):
    image = ada.make_image("a poster", visibility="public")
    grace.post(f"/api/feed/{image['id']}/report", json={"reason": "spam"})
    ada.patch(f"/api/generations/{image['id']}", json={"visibility": "private"})
    assert grace.get("/api/reports").json() == {"items": []}
