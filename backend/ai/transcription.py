"""Turning a voice recording into the words of a prompt."""
import logging

import httpx

from ai.providers import GenerationError
from config import settings

log = logging.getLogger(__name__)

SERVICES = {
    "openai": ("https://api.openai.com/v1/audio/transcriptions", "gpt-4o-mini-transcribe", "OPENAI_API_KEY"),
    "groq": ("https://api.groq.com/openai/v1/audio/transcriptions", "whisper-large-v3-turbo", "GROQ_API_KEY"),
}


def service() -> str | None:
    """The service that will be used, or None when voice prompts aren't set up."""
    wanted = settings.TRANSCRIPTION_PROVIDER.strip().lower()
    names = [wanted] if wanted in SERVICES else list(SERVICES)
    for name in names:
        if getattr(settings, SERVICES[name][2]):
            return name
    return None


def transcribe(audio: bytes, filename: str, content_type: str) -> str:
    name = service()
    if name is None:
        raise GenerationError("Voice prompts aren't set up on the server. Type the prompt, "
                              "or let the phone turn speech into text in Settings.")
    url, model, key_name = SERVICES[name]
    try:
        with httpx.Client(timeout=httpx.Timeout(120, connect=15)) as client:
            response = client.post(
                url,
                headers={"Authorization": f"Bearer {getattr(settings, key_name)}"},
                data={"model": model, "response_format": "json"},
                files={"file": (filename or "prompt.m4a", audio, content_type or "audio/mp4")},
            )
    except httpx.HTTPError as e:
        log.warning("Transcription failed: %s", e)
        raise GenerationError("The server couldn't turn the recording into words. Try again.") from e
    if not response.is_success:
        log.warning("Transcription answered %s: %s", response.status_code, response.text[:300])
        raise GenerationError("The server couldn't turn the recording into words. Try again.")
    words = (response.json().get("text") or "").strip()
    if not words:
        raise GenerationError("No words were heard in the recording. Try again a little closer to the phone.")
    return words
