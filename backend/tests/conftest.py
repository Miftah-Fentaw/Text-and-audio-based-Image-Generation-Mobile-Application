"""Tests run on a throwaway SQLite file and never call outside services: the free Pollinations model
is turned on, and a stand-in draws its pictures on this computer."""
import os
import sys
import tempfile
import time
import uuid
from pathlib import Path

TMP = Path(tempfile.mkdtemp(prefix="mint_tests_"))
SECRET = "test-jwt-secret-that-is-long-enough-for-hs256"
SUPABASE = "https://test.supabase.co"

# Set before the app reads its settings. load_dotenv() doesn't override these, so backend/.env
# can't reach the tests.
os.environ.update({
    "DATABASE_URL": f"sqlite:///{TMP}/test.db",
    "SUPABASE_URL": SUPABASE,
    "SUPABASE_JWT_SECRET": SECRET,
    "SUPABASE_SERVICE_ROLE_KEY": "",
    "MEDIA_DIR": str(TMP / "media"),
    "POLLINATIONS_ENABLED": "true",
    "DEFAULT_MODEL": "",
    "TRANSCRIPTION_PROVIDER": "auto",
    "DAILY_IMAGE_LIMIT": "50",
    "MAX_RUNNING_PER_USER": "3",
    "REPORTS_TO_HIDE": "5",
    "DEBUG": "false",
})
for key in ("CLOUDINARY_URL", "CLOUDINARY_CLOUD_NAME", "CLOUDINARY_API_KEY", "CLOUDINARY_API_SECRET",
            "OPENAI_API_KEY", "STABILITY_API_KEY", "REPLICATE_API_TOKEN", "HF_TOKEN", "GEMINI_API_KEY",
            "TOGETHER_API_KEY", "GROQ_API_KEY"):
    os.environ[key] = ""
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

import jwt  # noqa: E402
import pytest  # noqa: E402
from fastapi.testclient import TestClient  # noqa: E402

import dataclasses  # noqa: E402
import struct  # noqa: E402
import zlib  # noqa: E402

import database  # noqa: E402
import models  # noqa: E402,F401
from ai import providers  # noqa: E402
from main import app  # noqa: E402
from styles import size_for  # noqa: E402



@pytest.fixture(autouse=True)
def pictures_drawn_here(monkeypatch):
    """Pollinations without the network: each prompt gets a small picture of its own."""
    def draw(spec, request):
        width, height = size_for(request.aspect_ratio, long_side=512, multiple=16)
        return draw_test_picture(request.prompt, width, height)

    monkeypatch.setitem(providers.PROVIDERS, "pollinations",
                        dataclasses.replace(providers.PROVIDERS["pollinations"], generate=draw))


@pytest.fixture(autouse=True)
def fresh_database():
    database.Base.metadata.drop_all(database.engine)
    database.Base.metadata.create_all(database.engine)
    yield


@pytest.fixture
def client():
    with TestClient(app) as test_client:
        yield test_client


def make_token(user_id: uuid.UUID, email: str | None = "ada@example.test", name: str = "Ada Lovelace",
               anonymous: bool = False, expires_in: int = 3600, audience: str = "authenticated",
               issuer: str = f"{SUPABASE}/auth/v1", secret: str = SECRET) -> str:
    claims = {
        "sub": str(user_id),
        "aud": audience,
        "iss": issuer,
        "exp": int(time.time()) + expires_in,
        "iat": int(time.time()),
        "role": "authenticated",
        "is_anonymous": anonymous,
        "user_metadata": {"full_name": name, "avatar_url": "https://example.test/a.png"} if name else {},
    }
    if email:
        claims["email"] = email
    return jwt.encode(claims, secret, algorithm="HS256")


class Person:
    """A signed in user, with requests that carry their token."""

    def __init__(self, client: TestClient, name: str):
        self.id = uuid.uuid4()
        self.name = name
        self.client = client
        self.headers = {"Authorization": f"Bearer {make_token(self.id, f'{name.lower()}@example.test', name)}"}

    def get(self, url, **kwargs):
        return self.client.get(url, headers=self.headers, **kwargs)

    def post(self, url, **kwargs):
        return self.client.post(url, headers=self.headers, **kwargs)

    def put(self, url, **kwargs):
        return self.client.put(url, headers=self.headers, **kwargs)

    def patch(self, url, **kwargs):
        return self.client.patch(url, headers=self.headers, **kwargs)

    def delete(self, url, **kwargs):
        return self.client.delete(url, headers=self.headers, **kwargs)

    def make_image(self, prompt="a red fox in the snow", **fields):
        response = self.post("/api/generate/text", json={"prompt": prompt, **fields})
        assert response.status_code == 202, response.text
        # The test client runs background tasks before it returns
        image = self.get(f"/api/generations/{response.json()['id']}").json()
        assert image["status"] == "completed", image
        return image


@pytest.fixture
def ada(client):
    return Person(client, "Ada")


@pytest.fixture
def grace(client):
    return Person(client, "Grace")


def draw_test_picture(seed: str, width: int, height: int) -> bytes:
    """A plain PNG in three bands of colour picked from the seed, so each prompt looks different."""
    digest = zlib.crc32(seed.encode("utf-8"))
    colours = [
        ((digest >> 0) & 0xFF, (digest >> 8) & 0xFF, (digest >> 16) & 0xFF),
        ((digest >> 8) & 0xFF, (digest >> 16) & 0xFF, (digest >> 24) & 0xFF),
        ((digest >> 16) & 0xFF, (digest >> 24) & 0xFF, (digest >> 0) & 0xFF),
    ]
    rows = []
    for y in range(height):
        r, g, b = colours[min(2, y * 3 // height)]
        rows.append(b"\x00" + bytes((r, g, b)) * width)
    raw = zlib.compress(b"".join(rows), 6)

    def chunk(kind: bytes, body: bytes) -> bytes:
        return struct.pack(">I", len(body)) + kind + body + struct.pack(">I", zlib.crc32(kind + body) & 0xFFFFFFFF)

    header = struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) + chunk(b"IDAT", raw) + chunk(b"IEND", b"")
