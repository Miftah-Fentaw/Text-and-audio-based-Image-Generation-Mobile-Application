"""The services that make images. Each turns a prompt into image bytes.

Errors are raised as GenerationError with a sentence the app can show as it is.
"""
import base64
import logging
import time
from collections.abc import Callable
from dataclasses import dataclass
from urllib.parse import quote

import httpx

from ai.catalog import ModelSpec
from config import settings
from styles import closest_ratio, size_for

log = logging.getLogger(__name__)


class GenerationError(Exception):
    """Something the user should be told. The message is shown in the app."""


@dataclass
class ImageRequest:
    prompt: str
    negative_prompt: str | None
    aspect_ratio: str


def _timeout() -> httpx.Timeout:
    return httpx.Timeout(settings.GENERATION_TIMEOUT_SECONDS, connect=15)


def _check(response: httpx.Response, provider: str) -> None:
    if response.is_success:
        return
    detail = _error_text(response)
    log.warning("%s answered %s: %s", provider, response.status_code, detail)
    if response.status_code in (401, 403):
        raise GenerationError(f"The server's {provider} key isn't accepted. Check it in backend/.env.")
    if response.status_code == 402:
        raise GenerationError(f"The {provider} account has run out of credit.")
    if response.status_code == 429:
        raise GenerationError("This model is busy. Try again in a minute, or pick another model.")
    if response.status_code in (400, 422) and detail:
        raise GenerationError(f"The model couldn't use this prompt: {detail[:200]}")
    if response.status_code >= 500:
        raise GenerationError("The model had a problem. Try again, or pick another model.")
    raise GenerationError(f"The model answered with error {response.status_code}.")


def _error_text(response: httpx.Response) -> str:
    try:
        body = response.json()
    except ValueError:
        return response.text[:200]
    if isinstance(body, dict):
        for key in ("error", "detail", "message", "errors", "name"):
            value = body.get(key)
            if isinstance(value, dict):
                value = value.get("message")
            if isinstance(value, list):
                value = "; ".join(str(v) for v in value)
            if value:
                return str(value)
    return str(body)[:200]


def _download(url: str) -> bytes:
    with httpx.Client(timeout=_timeout(), follow_redirects=True) as client:
        response = client.get(url)
        _check(response, "image host")
        return response.content


# OpenAI


def _openai(spec: ModelSpec, request: ImageRequest) -> bytes:
    ratio = request.aspect_ratio
    size = "1024x1024" if ratio == "1:1" else ("1536x1024" if size_for(ratio)[0] > size_for(ratio)[1] else "1024x1536")
    with httpx.Client(timeout=_timeout()) as client:
        response = client.post(
            "https://api.openai.com/v1/images/generations",
            headers={"Authorization": f"Bearer {settings.OPENAI_API_KEY}"},
            json={"model": spec.provider_model, "prompt": request.prompt, "size": size, "n": 1},
        )
    _check(response, "OpenAI")
    item = response.json()["data"][0]
    if item.get("b64_json"):
        return base64.b64decode(item["b64_json"])
    return _download(item["url"])


# Google: Imagen through predict, Gemini image models through generateContent

GEMINI_RATIOS = ["1:1", "2:3", "3:2", "3:4", "4:3", "4:5", "5:4", "9:16", "16:9", "21:9"]


def _gemini(spec: ModelSpec, request: ImageRequest) -> bytes:
    base = f"https://generativelanguage.googleapis.com/v1beta/models/{spec.provider_model}"
    headers = {"x-goog-api-key": settings.GEMINI_API_KEY}
    with httpx.Client(timeout=_timeout()) as client:
        if spec.provider_model.startswith("imagen"):
            response = client.post(f"{base}:predict", headers=headers, json={
                "instances": [{"prompt": request.prompt}],
                "parameters": {"sampleCount": 1, "aspectRatio": request.aspect_ratio},
            })
            _check(response, "Google")
            predictions = response.json().get("predictions") or []
            if not predictions or not predictions[0].get("bytesBase64Encoded"):
                raise GenerationError("Google didn't make an image for this prompt. It may break its rules.")
            return base64.b64decode(predictions[0]["bytesBase64Encoded"])

        response = client.post(f"{base}:generateContent", headers=headers, json={
            "contents": [{"parts": [{"text": request.prompt}]}],
            "generationConfig": {
                "responseModalities": ["IMAGE"],
                "imageConfig": {"aspectRatio": closest_ratio(request.aspect_ratio, GEMINI_RATIOS)},
            },
        })
    _check(response, "Google")
    for candidate in response.json().get("candidates") or []:
        for part in (candidate.get("content") or {}).get("parts") or []:
            data = (part.get("inlineData") or part.get("inline_data") or {}).get("data")
            if data:
                return base64.b64decode(data)
    raise GenerationError("Google didn't make an image for this prompt. It may break its rules.")


# Replicate


def _replicate(spec: ModelSpec, request: ImageRequest) -> bytes:
    headers = {"Authorization": f"Bearer {settings.REPLICATE_API_TOKEN}", "Prefer": "wait=60"}
    inputs: dict = {"prompt": request.prompt, "aspect_ratio": request.aspect_ratio}
    if spec.provider_model.startswith("black-forest-labs/"):
        inputs["output_format"] = "png"
    deadline = time.monotonic() + settings.GENERATION_TIMEOUT_SECONDS
    with httpx.Client(timeout=_timeout()) as client:
        response = client.post(
            f"https://api.replicate.com/v1/models/{spec.provider_model}/predictions",
            headers=headers, json={"input": inputs},
        )
        _check(response, "Replicate")
        prediction = response.json()
        while prediction.get("status") in ("starting", "processing"):
            if time.monotonic() > deadline:
                raise GenerationError("The model took too long. Try again, or pick a faster model.")
            time.sleep(1.5)
            response = client.get(prediction["urls"]["get"], headers={"Authorization": headers["Authorization"]})
            _check(response, "Replicate")
            prediction = response.json()
    if prediction.get("status") != "succeeded":
        error = prediction.get("error") or "no image"
        if "nsfw" in str(error).lower() or "safety" in str(error).lower():
            raise GenerationError("The model's safety check stopped this image. Try other words.")
        raise GenerationError(f"The model couldn't make this image: {str(error)[:200]}")
    output = prediction.get("output")
    url = output[0] if isinstance(output, list) and output else output
    if not isinstance(url, str):
        raise GenerationError("The model didn't return an image.")
    return _download(url)


# Stability AI

STABILITY_RATIOS = ["1:1", "16:9", "21:9", "2:3", "3:2", "4:5", "5:4", "9:16", "9:21"]


def _stability(spec: ModelSpec, request: ImageRequest) -> bytes:
    endpoint = spec.provider_model if spec.provider_model in ("core", "ultra") else "sd3"
    fields = {
        "prompt": request.prompt,
        "aspect_ratio": closest_ratio(request.aspect_ratio, STABILITY_RATIOS),
        "output_format": "png",
    }
    if endpoint == "sd3":
        fields["model"] = spec.provider_model
    if request.negative_prompt:
        fields["negative_prompt"] = request.negative_prompt
    with httpx.Client(timeout=_timeout()) as client:
        response = client.post(
            f"https://api.stability.ai/v2beta/stable-image/generate/{endpoint}",
            headers={"Authorization": f"Bearer {settings.STABILITY_API_KEY}", "Accept": "image/*"},
            # Plain fields sent as multipart, as the API asks
            files={key: (None, value) for key, value in fields.items()},
        )
    _check(response, "Stability AI")
    if response.headers.get("finish-reason") == "CONTENT_FILTERED":
        raise GenerationError("The model's safety check stopped this image. Try other words.")
    return response.content


# Together AI


def _together(spec: ModelSpec, request: ImageRequest) -> bytes:
    width, height = size_for(request.aspect_ratio)
    with httpx.Client(timeout=_timeout()) as client:
        response = client.post(
            "https://api.together.xyz/v1/images/generations",
            headers={"Authorization": f"Bearer {settings.TOGETHER_API_KEY}"},
            json={
                "model": spec.provider_model, "prompt": request.prompt, "width": width, "height": height,
                "steps": 4 if "schnell" in spec.provider_model.lower() else 28, "n": 1,
                "response_format": "base64",
            },
        )
    _check(response, "Together AI")
    item = response.json()["data"][0]
    if item.get("b64_json"):
        return base64.b64decode(item["b64_json"])
    return _download(item["url"])


# Hugging Face Inference


def _huggingface(spec: ModelSpec, request: ImageRequest) -> bytes:
    width, height = size_for(request.aspect_ratio)
    parameters: dict = {"width": width, "height": height}
    if request.negative_prompt:
        parameters["negative_prompt"] = request.negative_prompt
    with httpx.Client(timeout=_timeout()) as client:
        response = client.post(
            f"https://router.huggingface.co/hf-inference/models/{spec.provider_model}",
            headers={"Authorization": f"Bearer {settings.HF_TOKEN}", "Accept": "image/png"},
            json={"inputs": request.prompt, "parameters": parameters},
        )
    if response.status_code == 503:
        raise GenerationError("The model is starting up on Hugging Face. Try again in a minute.")
    _check(response, "Hugging Face")
    if not response.headers.get("content-type", "").startswith("image/"):
        raise GenerationError("Hugging Face didn't return an image.")
    return response.content


# Pollinations, free and without a key


def _pollinations(spec: ModelSpec, request: ImageRequest) -> bytes:
    width, height = size_for(request.aspect_ratio)
    params = {"width": width, "height": height, "model": spec.provider_model, "nologo": "true", "private": "true",
              "safe": "true"}
    if request.negative_prompt:
        params["negative"] = request.negative_prompt
    with httpx.Client(timeout=_timeout(), follow_redirects=True) as client:
        response = client.get(f"https://image.pollinations.ai/prompt/{quote(request.prompt, safe='')}",
                              params=params)
    _check(response, "Pollinations")
    return response.content


@dataclass(frozen=True)
class Provider:
    label: str
    is_set_up: Callable[[], bool]
    generate: Callable[[ModelSpec, ImageRequest], bytes]
    # What to put in backend/.env to use it, shown in the app next to models that aren't set up
    setting: str


PROVIDERS: dict[str, Provider] = {
    "openai": Provider("OpenAI", lambda: bool(settings.OPENAI_API_KEY), _openai, "OPENAI_API_KEY"),
    "gemini": Provider("Google", lambda: bool(settings.GEMINI_API_KEY), _gemini, "GEMINI_API_KEY"),
    "replicate": Provider("Replicate", lambda: bool(settings.REPLICATE_API_TOKEN), _replicate, "REPLICATE_API_TOKEN"),
    "stability": Provider("Stability AI", lambda: bool(settings.STABILITY_API_KEY), _stability, "STABILITY_API_KEY"),
    "together": Provider("Together AI", lambda: bool(settings.TOGETHER_API_KEY), _together, "TOGETHER_API_KEY"),
    "huggingface": Provider("Hugging Face", lambda: bool(settings.HF_TOKEN), _huggingface, "HF_TOKEN"),
    "pollinations": Provider("Pollinations", lambda: settings.POLLINATIONS_ENABLED, _pollinations,
                             "POLLINATIONS_ENABLED=true"),
}


def provider_label(provider: str) -> str:
    return PROVIDERS[provider].label if provider in PROVIDERS else provider


def is_available(provider: str) -> bool:
    return provider in PROVIDERS and PROVIDERS[provider].is_set_up()


def setting_for(provider: str) -> str | None:
    """What backend/.env needs for this provider, such as "OPENAI_API_KEY"."""
    return PROVIDERS[provider].setting if provider in PROVIDERS else None


def generate(spec: ModelSpec, request: ImageRequest) -> bytes:
    provider = PROVIDERS.get(spec.provider)
    if provider is None or not provider.is_set_up():
        raise GenerationError("This model isn't set up on the server any more. Pick another one.")
    try:
        data = provider.generate(spec, request)
    except httpx.TimeoutException as e:
        raise GenerationError("The model took too long. Try again, or pick a faster model.") from e
    except httpx.HTTPError as e:
        log.warning("%s request failed: %s", spec.provider, e)
        raise GenerationError(f"The server couldn't reach {provider.label}. Try again later.") from e
    except (KeyError, IndexError, TypeError, ValueError) as e:
        log.exception("Unexpected answer from %s", spec.provider)
        raise GenerationError(f"{provider.label} gave an answer the server didn't understand.") from e
    if not data:
        raise GenerationError("The model didn't return an image.")
    return data
