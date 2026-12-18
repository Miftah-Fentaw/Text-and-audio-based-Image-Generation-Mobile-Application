"""The looks the app offers. Keep the ids in step with ImageStyle.java in the Android app."""

STYLE_WORDS: dict[str, str | None] = {
    "auto": None,
    "photo": "realistic photo",
    "illustration": "flat illustration",
    "3d": "soft 3D render",
    "watercolor": "watercolor painting",
    "sketch": "pencil sketch",
    "comic": "comic book art",
    "pixel_art": "pixel art",
}

ASPECT_RATIOS = ("1:1", "3:4", "4:3", "9:16", "16:9")


def normalize_style(style: str | None) -> str:
    return style if style in STYLE_WORDS else "auto"


def apply_style(prompt: str, style: str) -> str:
    """The prompt the model receives: the user's words with the words of the look."""
    words = STYLE_WORDS.get(style)
    prompt = prompt.strip()
    if not words or prompt.lower().endswith(", " + words.lower()):
        return prompt
    return f"{prompt}, {words}"


def ratio_value(ratio: str) -> float:
    width, height = ratio.split(":")
    return int(width) / int(height)


def closest_ratio(wanted: str, offered: list[str] | tuple[str, ...]) -> str:
    """The ratio a model offers that is nearest in shape to the one asked for."""
    if not offered or wanted in offered:
        return wanted
    target = ratio_value(wanted)
    return min(offered, key=lambda ratio: abs(ratio_value(ratio) - target))


def size_for(ratio: str, long_side: int = 1024, multiple: int = 64) -> tuple[int, int]:
    """Width and height in pixels for providers that take sizes instead of ratios."""
    value = ratio_value(ratio)
    if value >= 1:
        width, height = long_side, long_side / value
    else:
        width, height = long_side * value, long_side
    return (max(multiple, round(width / multiple) * multiple), max(multiple, round(height / multiple) * multiple))
