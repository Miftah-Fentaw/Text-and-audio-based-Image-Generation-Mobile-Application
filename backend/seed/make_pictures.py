"""Makes the pictures of the seed ideas and styles with one of the server's image models.

Run it from the backend folder:

    venv/bin/python -m seed.make_pictures                       # only the missing pictures
    venv/bin/python -m seed.make_pictures --only fox,owl --again
    venv/bin/python -m seed.make_pictures --model flux-schnell
    venv/bin/python -m seed.make_pictures --pause 46            # Pollinations without a key: 1 every 45 s

An idea's picture is made from its own prompt, style and shape. Every style's picture shows the same
scene (seed.STYLE_SCENE), square. The prompts are sent to the model's provider. When ffmpeg is
installed the pictures are made smaller (768 pixels on the long side) before they are saved.
Then run `python -m seed.load` so the database points at the new pictures.
"""
import argparse
import shutil
import subprocess
import sys
import tempfile
import time
from pathlib import Path

import seed
from ai import catalog, providers
from ai.providers import ImageRequest

LONG_SIDE = 768


def jobs() -> list[tuple[str, str, str, str]]:
    """(kind, key, prompt, shape) for every picture."""
    styles = {row["id"]: row for row in seed.read("styles")}
    found = []
    for idea in seed.read("ideas"):
        words = styles.get(idea["style"], {}).get("prompt_words")
        prompt = idea["prompt"] + (f", {words}" if words else "")
        found.append(("ideas", idea["id"], prompt, idea["aspect_ratio"]))
    for style in styles.values():
        words = style.get("prompt_words")
        found.append(("styles", style["id"], seed.STYLE_SCENE + (f", {words}" if words else ""), "1:1"))
    return found


def shrink(data: bytes) -> bytes:
    ffmpeg = shutil.which("ffmpeg")
    if not ffmpeg:
        return data
    with tempfile.TemporaryDirectory() as folder:
        source, target = Path(folder, "in"), Path(folder, "out.jpg")
        source.write_bytes(data)
        scale = f"scale='if(gt(iw,ih),min({LONG_SIDE},iw),-2)':'if(gt(iw,ih),-2,min({LONG_SIDE},ih))'"
        done = subprocess.run([ffmpeg, "-y", "-loglevel", "error", "-i", str(source), "-vf", scale,
                               "-map_metadata", "-1", "-q:v", "4", str(target)], check=False)
        return target.read_bytes() if done.returncode == 0 and target.is_file() else data


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--model", default="pollinations-flux", help="a model id from ai/catalog.py")
    parser.add_argument("--only", default="", help="comma-separated idea or style ids")
    parser.add_argument("--again", action="store_true", help="make pictures that are already there again")
    parser.add_argument("--pause", type=float, default=2.0, help="seconds to wait between pictures")
    options = parser.parse_args()

    spec = catalog.find(options.model)
    if spec is None:
        print(f"There's no model {options.model!r} in ai/catalog.py.")
        return 2
    if not providers.is_available(spec.provider):
        print(f"{spec.name} isn't set up in .env.")
        return 2
    only = {key.strip() for key in options.only.split(",") if key.strip()}

    failed = 0
    for kind, key, prompt, shape in jobs():
        target = seed.PICTURES / kind / f"{key}.jpg"
        if (only and key not in only) or (target.exists() and not options.again):
            continue
        for attempt in range(1, 4):
            try:
                data = providers.generate(spec, ImageRequest(prompt=prompt, negative_prompt=None, aspect_ratio=shape))
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_bytes(shrink(data))
                print(f"made {kind}/{key}.jpg ({target.stat().st_size // 1024} KB)", flush=True)
                break
            except Exception as error:  # noqa: BLE001 - any failure is reported and tried again
                print(f"{kind}/{key}: try {attempt} failed: {error}", flush=True)
                # Free services allow one picture every so often, so wait at least the pause
                time.sleep(max(10 * attempt, options.pause))
        else:
            failed += 1
        time.sleep(options.pause)
    print("done" if not failed else f"done, {failed} failed", flush=True)
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
