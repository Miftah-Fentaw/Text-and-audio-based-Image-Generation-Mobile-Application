"""Reading the size and format of an image from its bytes, and drawing test pictures, without Pillow."""
import struct
import zlib


def image_info(data: bytes) -> tuple[str, int | None, int | None]:
    """The format ("png", "jpeg", "webp" or "bin") and the size in pixels, when they can be read."""
    if data[:8] == b"\x89PNG\r\n\x1a\n" and len(data) >= 24:
        width, height = struct.unpack(">II", data[16:24])
        return "png", width, height
    if data[:3] == b"\xff\xd8\xff":
        return ("jpeg", *_jpeg_size(data))
    if data[:4] == b"RIFF" and data[8:12] == b"WEBP":
        return ("webp", *_webp_size(data))
    return "bin", None, None


def _jpeg_size(data: bytes) -> tuple[int | None, int | None]:
    i = 2
    while i + 9 < len(data):
        if data[i] != 0xFF:
            i += 1
            continue
        marker = data[i + 1]
        if marker in (0xD8, 0x01) or 0xD0 <= marker <= 0xD7:
            i += 2
            continue
        length = struct.unpack(">H", data[i + 2:i + 4])[0]
        # Start of frame markers hold the size; C4, C8 and CC are other tables
        if 0xC0 <= marker <= 0xCF and marker not in (0xC4, 0xC8, 0xCC):
            height, width = struct.unpack(">HH", data[i + 5:i + 9])
            return width, height
        i += 2 + length
    return None, None


def _webp_size(data: bytes) -> tuple[int | None, int | None]:
    chunk = data[12:16]
    if chunk == b"VP8 " and len(data) >= 30:
        width, height = struct.unpack("<HH", data[26:30])
        return width & 0x3FFF, height & 0x3FFF
    if chunk == b"VP8L" and len(data) >= 25:
        bits = struct.unpack("<I", data[21:25])[0]
        return (bits & 0x3FFF) + 1, ((bits >> 14) & 0x3FFF) + 1
    if chunk == b"VP8X" and len(data) >= 30:
        width = int.from_bytes(data[24:27], "little") + 1
        height = int.from_bytes(data[27:30], "little") + 1
        return width, height
    return None, None


def mime_of(image_format: str) -> str:
    return {"png": "image/png", "jpeg": "image/jpeg", "webp": "image/webp"}.get(image_format, "application/octet-stream")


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
