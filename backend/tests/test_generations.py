import io
import uuid

import pytest

import database
from ai import catalog, providers, transcription
from ai.providers import GenerationError
from config import settings
from models import PENDING, PROCESSING, AiModel, Generation, User
from services.generations import recover_unfinished, run


def test_every_model_is_listed_and_only_set_up_ones_can_be_chosen(ada):
    body = ada.get("/api/models").json()
    items = body["items"]
    assert len(items) == len(catalog.CATALOG)
    assert [model["id"] for model in items if model["available"]] == ["pollinations-flux"]
    assert items[0]["id"] == "pollinations-flux" and items[0]["needs"] is None
    assert body["default"] == "pollinations-flux"
    assert body["voice"] is False
    assert items[0]["aspect_ratios"] == ["1:1", "3:4", "4:3", "9:16", "16:9"]
    gpt = next(model for model in items if model["id"] == "gpt-image-1")
    assert gpt["available"] is False and gpt["needs"] == "OPENAI_API_KEY" and gpt["provider"] == "OpenAI"
    flux = next(model for model in items if model["id"] == "flux-schnell")
    assert flux["available"] is False and flux["needs"] == "REPLICATE_API_TOKEN"

    response = ada.post("/api/generate/text", json={"prompt": "a fox", "model": "gpt-image-1"})
    assert response.status_code == 400
    assert "GPT Image 1 isn't set up" in response.json()["detail"]


def test_a_typed_prompt_becomes_an_image(ada, client):
    response = ada.post("/api/generate/text", json={
        "prompt": "  a red fox in the snow ", "style": "watercolor", "aspect_ratio": "16:9",
        "negative_prompt": "people",
    })
    assert response.status_code == 202
    assert response.json()["status"] == "pending"

    image = ada.get(f"/api/generations/{response.json()['id']}").json()
    assert image["status"] == "completed"
    assert image["prompt"] == "a red fox in the snow"
    assert image["style"] == "watercolor"
    assert image["aspect_ratio"] == "16:9"
    assert image["model"] == {"id": "pollinations-flux", "name": "FLUX.1 schnell, free", "provider": "Pollinations"}
    assert image["visibility"] == "private"
    assert (image["width"], image["height"]) == (512, 288)
    assert image["image_url"].startswith("http://testserver/media/")
    picture = client.get(image["image_url"])
    assert picture.status_code == 200
    assert picture.content[:8] == b"\x89PNG\r\n\x1a\n"

    with database.SessionLocal() as db:
        row = db.get(Generation, uuid.UUID(image["id"]))
        assert row.final_prompt == "a red fox in the snow, watercolor painting, soft washes, visible paper texture"


def test_unknown_styles_and_bad_shapes(ada):
    image = ada.make_image(style="glitter")
    assert image["style"] == "auto"
    assert ada.post("/api/generate/text", json={"prompt": "x", "aspect_ratio": "2:1"}).status_code == 422
    assert ada.post("/api/generate/text", json={"prompt": "   "}).status_code == 422
    assert ada.post("/api/generate/text", json={"prompt": "x", "model": "dall-e-9"}).status_code == 400


def test_failures_are_kept_with_a_message(ada, monkeypatch):
    def refuse(spec, request):
        raise GenerationError("The model's safety check stopped this image. Try other words.")

    monkeypatch.setattr(providers, "generate", refuse)
    response = ada.post("/api/generate/text", json={"prompt": "something"})
    image = ada.get(f"/api/generations/{response.json()['id']}").json()
    assert image["status"] == "failed"
    assert image["error_message"] == "The model's safety check stopped this image. Try other words."
    assert image["image_url"] is None


def test_unexpected_errors_get_a_plain_message(ada, monkeypatch):
    monkeypatch.setattr(providers, "generate", lambda spec, request: 1 / 0)
    response = ada.post("/api/generate/text", json={"prompt": "something"})
    image = ada.get(f"/api/generations/{response.json()['id']}").json()
    assert image["status"] == "failed"
    assert "went wrong" in image["error_message"]


def test_voice_prompts_need_a_transcription_service(ada):
    response = ada.post("/api/generate/audio", files={"audio_file": ("p.m4a", b"audio", "audio/mp4")})
    assert response.status_code == 503


def test_a_recording_becomes_words_and_then_an_image(ada, monkeypatch):
    monkeypatch.setattr(transcription, "service", lambda: "groq")
    monkeypatch.setattr(transcription, "transcribe", lambda audio, name, kind: "a whale in the clouds")
    response = ada.post("/api/generate/audio",
                        files={"audio_file": ("p.m4a", io.BytesIO(b"audio"), "audio/mp4")},
                        data={"style": "3d", "aspect_ratio": "9:16", "visibility": "public"})
    assert response.status_code == 202, response.text
    image = ada.get(f"/api/generations/{response.json()['id']}").json()
    assert image["status"] == "completed"
    assert image["prompt"] == "a whale in the clouds"
    assert image["input_type"] == "audio"
    assert image["visibility"] == "public"
    assert image["published_at"] is not None


def test_cancelled_images_are_not_finished(ada):
    me = ada.get("/api/me").json()
    with database.SessionLocal() as db:
        row = Generation(user_id=uuid.UUID(me["id"]), model_id="pollinations-flux", prompt="a cat", status=PENDING)
        db.add(row)
        db.commit()
        generation_id = row.id
    assert ada.post(f"/api/generations/{generation_id}/cancel").json()["status"] == "cancelled"
    run(generation_id)
    assert ada.get(f"/api/generations/{generation_id}").json()["status"] == "cancelled"


def test_unfinished_images_fail_after_a_restart(ada):
    me = ada.get("/api/me").json()
    with database.SessionLocal() as db:
        db.add(Generation(user_id=uuid.UUID(me["id"]), model_id="pollinations-flux", prompt="a", status=PROCESSING))
        db.commit()
        assert recover_unfinished(db) == 1
    item = ada.get("/api/history").json()["items"][0]
    assert item["status"] == "failed"
    assert "restarted" in item["error_message"]


def test_other_people_cannot_see_private_images(ada, grace):
    image = ada.make_image()
    assert grace.get(f"/api/generations/{image['id']}").status_code == 404
    assert grace.get(f"/api/feed/{image['id']}").status_code == 404
    assert grace.delete(f"/api/generations/{image['id']}").status_code == 404
    assert grace.patch(f"/api/generations/{image['id']}", json={"visibility": "public"}).status_code == 404


def test_history_comes_in_pages_newest_first(ada):
    made = [ada.make_image(f"picture {n}")["id"] for n in range(5)]
    first = ada.get("/api/history", params={"limit": 2}).json()
    second = ada.get("/api/history", params={"limit": 2, "cursor": first["next_cursor"]}).json()
    third = ada.get("/api/history", params={"limit": 2, "cursor": second["next_cursor"]}).json()
    seen = [item["id"] for page in (first, second, third) for item in page["items"]]
    assert seen == list(reversed(made))
    assert third["next_cursor"] is None
    assert ada.get("/api/history", params={"cursor": "nonsense!"}).status_code == 400


def test_deleting_removes_the_picture(ada, client):
    image = ada.make_image()
    assert ada.delete(f"/api/generations/{image['id']}").status_code == 204
    assert ada.get(f"/api/generations/{image['id']}").status_code == 404
    assert client.get(image["image_url"]).status_code == 404


def test_clearing_the_history(ada):
    ada.make_image()
    ada.make_image()
    assert ada.delete("/api/history").status_code == 204
    assert ada.get("/api/history").json()["items"] == []


def test_daily_and_running_limits(ada, monkeypatch):
    monkeypatch.setattr(settings, "DAILY_IMAGE_LIMIT", 1)
    ada.make_image()
    response = ada.post("/api/generate/text", json={"prompt": "one more"})
    assert response.status_code == 429
    assert "last day" in response.json()["detail"]


def test_too_many_at_once(ada, monkeypatch):
    me = ada.get("/api/me").json()
    with database.SessionLocal() as db:
        for _ in range(3):
            db.add(Generation(user_id=uuid.UUID(me["id"]), model_id="pollinations-flux", prompt="a", status=PENDING))
        db.commit()
    assert ada.post("/api/generate/text", json={"prompt": "a"}).status_code == 429


def test_a_model_taken_out_of_the_catalog_is_hidden_but_its_images_keep_it(ada):
    me = ada.get("/api/me").json()
    with database.SessionLocal() as db:
        db.add(AiModel(id="old-model", provider="gone", provider_model="old", name="Old model", is_enabled=True,
                       sort_order=0))
        db.flush()
        image = Generation(user_id=uuid.UUID(me["id"]), model_id="old-model", prompt="a", status=PENDING)
        db.add(image)
        db.commit()
        image_id = image.id
    assert "old-model" not in [model["id"] for model in ada.get("/api/models").json()["items"]]
    response = ada.post("/api/generate/text", json={"prompt": "a fox", "model": "old-model"})
    assert response.status_code == 400
    assert ada.get(f"/api/generations/{image_id}").json()["model"]["name"] == "Old model"


def test_no_models_set_up(ada, monkeypatch):
    monkeypatch.setattr(settings, "POLLINATIONS_ENABLED", False)
    body = ada.get("/api/models").json()
    assert not any(model["available"] for model in body["items"])
    assert body["default"] is None
    response = ada.post("/api/generate/text", json={"prompt": "a"})
    assert response.status_code == 503
    assert ".env" in response.json()["detail"]


@pytest.mark.parametrize("visibility", ["public", "private"])
def test_default_visibility_is_used_when_the_request_says_nothing(ada, visibility):
    ada.patch("/api/me", json={"default_visibility": visibility})
    assert ada.make_image()["visibility"] == visibility


def test_users_table_has_one_row_per_person(ada, grace):
    ada.get("/api/me")
    ada.get("/api/me")
    grace.get("/api/me")
    with database.SessionLocal() as db:
        assert db.query(User).count() == 2
