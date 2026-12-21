"""The app's content comes from the database, which seed/ fills."""
import seed
import uuid

from database import SessionLocal
from models import Generation, Idea, PromptWordGroup, Style
from services import content


def test_the_seed_fills_every_table(client):
    body = client.get("/api/content").json()
    assert [theme["id"] for theme in body["themes"]] == [row["id"] for row in seed.read("themes")]
    assert [style["id"] for style in body["styles"]] == [row["id"] for row in seed.read("styles")]
    assert len(body["ideas"]) == len(seed.read("ideas")) >= 60
    assert len(body["tips"]) == len(seed.read("tips"))
    assert [group["id"] for group in body["prompt_words"]] == [row["id"] for row in seed.read("prompt_words")]

    fox = next(idea for idea in body["ideas"] if idea["id"] == "fox")
    assert fox["theme"] == "animals" and fox["style"] == "illustration" and fox["aspect_ratio"] == "3:4"
    assert "fox" in fox["tags"]
    auto = body["styles"][0]
    assert auto["id"] == "auto" and auto["prompt_words"] is None
    assert next(style for style in body["styles"] if style["id"] == "sketch")["monochrome"] is True
    tip = body["tips"][0]
    assert tip["title"] and tip["before"] and tip["after"]
    assert body["prompt_words"][0]["kind"] == "subject"
    assert body["prompt_words"][1]["kind"] == "place"


def test_every_idea_has_a_known_theme_style_and_shape():
    themes = {row["id"] for row in seed.read("themes")}
    styles = {row["id"] for row in seed.read("styles")}
    ids = [row["id"] for row in seed.read("ideas")]
    assert len(ids) == len(set(ids))
    for idea in seed.read("ideas"):
        assert idea["theme"] in themes, idea["id"]
        assert idea["style"] in styles, idea["id"]
        assert idea["aspect_ratio"] in ("1:1", "3:4", "4:3", "9:16", "16:9"), idea["id"]
        assert len(idea["prompt"].split()) >= 15, idea["id"]


def test_pictures_are_served_from_content(client):
    body = client.get("/api/content").json()
    with_picture = [idea for idea in body["ideas"] if idea["picture_url"]]
    for idea in with_picture[:3]:
        assert idea["picture_url"].startswith("http://testserver/content/ideas/")
        assert client.get(idea["picture_url"]).status_code == 200
    missing = [idea["id"] for idea in body["ideas"] if not seed.picture_path("ideas", idea["id"])]
    assert all(idea["picture_url"] is None for idea in body["ideas"] if idea["id"] in missing)


def test_the_etag_saves_a_download(client):
    first = client.get("/api/content")
    etag = first.headers["etag"]
    again = client.get("/api/content", headers={"If-None-Match": etag})
    assert again.status_code == 304
    with SessionLocal() as db:
        db.get(Idea, "fox").title = "Fox with a book"
        db.commit()
    changed = client.get("/api/content", headers={"If-None-Match": etag})
    assert changed.status_code == 200
    assert next(idea for idea in changed.json()["ideas"] if idea["id"] == "fox")["title"] == "Fox with a book"


def test_the_database_wins_over_the_seed(client):
    with SessionLocal() as db:
        db.get(Idea, "fox").title = "Fox with a book"
        db.get(Idea, "owl").is_enabled = False
        db.commit()
        content.add_missing(db)
    ideas = {idea["id"]: idea for idea in client.get("/api/content").json()["ideas"]}
    assert ideas["fox"]["title"] == "Fox with a book"
    assert "owl" not in ideas

    with SessionLocal() as db:
        content.update_all(db)
        assert db.get(Idea, "fox").title == "Reading fox"
        assert db.get(Idea, "owl").is_enabled is False
        group = db.get(PromptWordGroup, "lights")
        assert [word.text for word in group.words] == next(
            row["words"] for row in seed.read("prompt_words") if row["id"] == "lights")


def test_styles_come_from_the_database(ada):
    with SessionLocal() as db:
        db.add(Style(id="neon_glow", name="Neon glow", prompt_words="glowing neon outlines", sort_order=99))
        db.get(Style, "comic").is_enabled = False
        db.commit()
    image = ada.make_image("a fox", style="neon_glow")
    assert image["style"] == "neon_glow"
    assert ada.make_image("a fox", style="comic")["style"] == "auto"
    with SessionLocal() as db:
        assert db.get(Generation, uuid.UUID(image["id"])).final_prompt == "a fox, glowing neon outlines"


def test_only_offered_ideas_can_be_saved(ada):
    assert ada.put("/api/saved-ideas/fox").status_code == 204
    assert ada.put("/api/saved-ideas/not_an_idea").status_code == 404
    with SessionLocal() as db:
        db.get(Idea, "owl").is_enabled = False
        db.commit()
    assert ada.put("/api/saved-ideas/owl").status_code == 404


def test_pictures_move_to_cloudinary_when_it_is_set_up(client, monkeypatch, tmp_path):
    import storage

    class FakeCloudinary:
        def __init__(self):
            self.keys = []

        def save_public(self, key, path):
            assert path.is_file()
            self.keys.append(key)
            return f"https://res.cloudinary.test/{key}.jpg"

    fake = FakeCloudinary()
    monkeypatch.setattr(storage, "cloudinary_is_set_up", lambda: True)
    monkeypatch.setattr(storage, "backend", lambda name=None: fake)
    with SessionLocal() as db:
        local = [row.id for row in db.query(Idea).all() if row.picture and not row.picture.startswith("http")]
        uploaded = content.upload_pictures(db)
        assert uploaded == len(fake.keys) >= len(local)
        if local:
            assert db.get(Idea, local[0]).picture == f"https://res.cloudinary.test/content/ideas/{local[0]}.jpg"
        # Once there, they aren't uploaded again
        assert content.upload_pictures(db) == 0
    if local:
        idea = next(i for i in client.get("/api/content").json()["ideas"] if i["id"] == local[0])
        assert idea["picture_url"].startswith("https://res.cloudinary.test/")
