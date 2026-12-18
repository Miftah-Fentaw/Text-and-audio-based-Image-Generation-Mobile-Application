"""Every model the server knows. On start they are copied into the ai_models table.

A model is offered to the app only when its provider is set up (see ai/providers.py) and its
row in ai_models is enabled. Add a model by adding an entry here and restarting the server.
"""
from dataclasses import dataclass, field

ALL_RATIOS = ["1:1", "3:4", "4:3", "9:16", "16:9"]


@dataclass(frozen=True)
class ModelSpec:
    id: str
    provider: str
    provider_model: str
    name: str
    description: str
    speed: str = "standard"
    aspect_ratios: list[str] = field(default_factory=lambda: list(ALL_RATIOS))
    supports_negative_prompt: bool = False


CATALOG: list[ModelSpec] = [
    # OpenAI
    ModelSpec("gpt-image-1", "openai", "gpt-image-1", "GPT Image 1",
              "OpenAI's image model. Follows long prompts closely and is good with words in pictures.",
              speed="slow", aspect_ratios=["1:1", "3:4", "4:3", "9:16", "16:9"]),
    ModelSpec("gpt-image-1-mini", "openai", "gpt-image-1-mini", "GPT Image 1 Mini",
              "A cheaper, quicker version of GPT Image 1.",
              aspect_ratios=["1:1", "3:4", "4:3", "9:16", "16:9"]),
    # Google
    ModelSpec("imagen-4", "gemini", "imagen-4.0-generate-001", "Imagen 4",
              "Google's model for detailed, realistic pictures."),
    ModelSpec("imagen-4-fast", "gemini", "imagen-4.0-fast-generate-001", "Imagen 4 Fast",
              "Imagen 4 tuned for speed.", speed="fast"),
    ModelSpec("gemini-flash-image", "gemini", "gemini-2.5-flash-image", "Gemini 2.5 Flash Image",
              "Google's Gemini model that draws as well as writes.", speed="fast"),
    # Black Forest Labs FLUX, on Replicate
    ModelSpec("flux-schnell", "replicate", "black-forest-labs/flux-schnell", "FLUX.1 schnell",
              "Very fast FLUX model. Good for trying ideas.", speed="fast"),
    ModelSpec("flux-dev", "replicate", "black-forest-labs/flux-dev", "FLUX.1 dev",
              "Higher quality FLUX model with more detail."),
    ModelSpec("flux-1.1-pro", "replicate", "black-forest-labs/flux-1.1-pro", "FLUX1.1 pro",
              "The best FLUX model on Replicate: sharp detail and good prompt following.", speed="slow"),
    ModelSpec("ideogram-v3-turbo", "replicate", "ideogram-ai/ideogram-v3-turbo", "Ideogram 3 Turbo",
              "Strong with posters, logos and text inside the picture.", speed="fast"),
    # Stability AI
    ModelSpec("stable-image-core", "stability", "core", "Stable Image Core",
              "Stability AI's quick, all-round model.", speed="fast", supports_negative_prompt=True),
    ModelSpec("sd3.5-large", "stability", "sd3.5-large", "Stable Diffusion 3.5 Large",
              "Stability AI's large open model.", supports_negative_prompt=True),
    ModelSpec("stable-image-ultra", "stability", "ultra", "Stable Image Ultra",
              "Stability AI's most detailed model.", speed="slow", supports_negative_prompt=True),
    # Together AI
    ModelSpec("together-flux-schnell", "together", "black-forest-labs/FLUX.1-schnell", "FLUX.1 schnell (Together)",
              "FLUX schnell served by Together AI.", speed="fast"),
    # Hugging Face Inference
    ModelSpec("sdxl", "huggingface", "stabilityai/stable-diffusion-xl-base-1.0", "Stable Diffusion XL",
              "The classic open model, on Hugging Face.", supports_negative_prompt=True),
    # Free, no key
    ModelSpec("pollinations-flux", "pollinations", "flux", "FLUX (Pollinations)",
              "Free FLUX images from pollinations.ai. Prompts are sent to that service.", speed="fast"),
    # Drawn on the server itself, for testing
    ModelSpec("demo", "demo", "demo", "Demo",
              "Plain test pictures made on the server. Not AI.", speed="fast", supports_negative_prompt=True),
]


def find(model_id: str) -> ModelSpec | None:
    return next((spec for spec in CATALOG if spec.id == model_id), None)
