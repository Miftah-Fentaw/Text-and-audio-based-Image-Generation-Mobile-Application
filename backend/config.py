import os

from dotenv import load_dotenv

# Load environment variables from .env file if available
load_dotenv()


def _flag(name: str, default: bool = False) -> bool:
    return os.getenv(name, str(default)).strip().lower() in ("true", "1", "t", "yes")


def _cloudinary_url() -> str:
    """CLOUDINARY_URL, also when it was pasted with its name ("CLOUDINARY_URL=cloudinary://...").
    Anything that still isn't a cloudinary:// address is left out, so the three separate keys are used."""
    value = os.getenv("CLOUDINARY_URL", "").strip().strip('"').strip("'")
    while value.upper().startswith("CLOUDINARY_URL="):
        value = value[len("CLOUDINARY_URL="):].strip()
    return value if value.startswith("cloudinary://") else ""


def _int(name: str, default: int) -> int:
    try:
        return int(os.getenv(name, default))
    except ValueError:
        return default


class Settings:
    # FastAPI
    HOST: str = os.getenv("HOST", "0.0.0.0")
    PORT: int = _int("PORT", 8000)
    DEBUG: bool = _flag("DEBUG", True)

    # Local PostgreSQL database: users, images, favourites, saved ideas and reports
    DATABASE_URL: str = os.getenv(
        "DATABASE_URL", "postgresql+psycopg2://postgres:password@localhost:5432/mint"
    )

    # Supabase Auth. Only accounts: the app signs in with Supabase and sends its access token.
    SUPABASE_URL: str = os.getenv("SUPABASE_URL", "").rstrip("/")
    # Only for projects that still sign tokens with the legacy shared secret (HS256)
    SUPABASE_JWT_SECRET: str = os.getenv("SUPABASE_JWT_SECRET", "")
    SUPABASE_JWT_AUDIENCE: str = os.getenv("SUPABASE_JWT_AUDIENCE", "authenticated")
    # Optional: lets "Delete account" remove the Supabase user too
    SUPABASE_SERVICE_ROLE_KEY: str = os.getenv("SUPABASE_SERVICE_ROLE_KEY", "")

    # Cloudinary image storage. Without it, images are kept in MEDIA_DIR (for local testing only).
    CLOUDINARY_URL: str = _cloudinary_url()
    # Set but not a cloudinary:// address, so it's not used
    CLOUDINARY_URL_IGNORED: bool = bool(os.getenv("CLOUDINARY_URL", "").strip()) and not _cloudinary_url()
    CLOUDINARY_CLOUD_NAME: str = os.getenv("CLOUDINARY_CLOUD_NAME", "")
    CLOUDINARY_API_KEY: str = os.getenv("CLOUDINARY_API_KEY", "")
    CLOUDINARY_API_SECRET: str = os.getenv("CLOUDINARY_API_SECRET", "")
    CLOUDINARY_FOLDER: str = os.getenv("CLOUDINARY_FOLDER", "mint")
    MEDIA_DIR: str = os.getenv("MEDIA_DIR", "media")

    # AI providers. A model is offered only when its provider has a key.
    OPENAI_API_KEY: str = os.getenv("OPENAI_API_KEY", "")
    STABILITY_API_KEY: str = os.getenv("STABILITY_API_KEY", "")
    REPLICATE_API_TOKEN: str = os.getenv("REPLICATE_API_TOKEN", "")
    HF_TOKEN: str = os.getenv("HF_TOKEN", "")
    GEMINI_API_KEY: str = os.getenv("GEMINI_API_KEY", "")
    TOGETHER_API_KEY: str = os.getenv("TOGETHER_API_KEY", "")
    GROQ_API_KEY: str = os.getenv("GROQ_API_KEY", "")
    # Free service without a key. Prompts are sent to pollinations.ai.
    POLLINATIONS_ENABLED: bool = _flag("POLLINATIONS_ENABLED")
    # Used when a request names no model, or one that isn't available
    DEFAULT_MODEL: str = os.getenv("DEFAULT_MODEL", "")
    # Spoken prompts: "auto" picks the first of openai and groq that has a key
    TRANSCRIPTION_PROVIDER: str = os.getenv("TRANSCRIPTION_PROVIDER", "auto")

    # Limits
    DAILY_IMAGE_LIMIT: int = _int("DAILY_IMAGE_LIMIT", 50)
    MAX_RUNNING_PER_USER: int = _int("MAX_RUNNING_PER_USER", 3)
    GENERATION_TIMEOUT_SECONDS: int = _int("GENERATION_TIMEOUT_SECONDS", 180)
    MAX_AUDIO_MB: int = _int("MAX_AUDIO_MB", 10)
    # A public image is taken out of Explore after this many people report it
    REPORTS_TO_HIDE: int = _int("REPORTS_TO_HIDE", 5)


settings = Settings()
