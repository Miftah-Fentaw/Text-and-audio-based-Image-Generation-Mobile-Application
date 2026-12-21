import struct

from ai import catalog
from ai.images import image_info
from conftest import draw_test_picture
from styles import apply_style, closest_ratio, size_for


def test_style_words_are_added_once():
    assert apply_style(" a fox ", "watercolor painting") == "a fox, watercolor painting"
    assert apply_style("a fox, watercolor painting", "watercolor painting") == "a fox, watercolor painting"
    assert apply_style("a fox", None) == "a fox"


def test_closest_ratio_for_models_with_other_shapes():
    stability = ["1:1", "16:9", "21:9", "2:3", "3:2", "4:5", "5:4", "9:16", "9:21"]
    assert closest_ratio("3:4", stability) == "4:5"
    assert closest_ratio("4:3", stability) == "5:4"
    assert closest_ratio("16:9", stability) == "16:9"
    assert closest_ratio("3:4", []) == "3:4"


def test_sizes_keep_the_shape():
    assert size_for("1:1") == (1024, 1024)
    assert size_for("16:9") == (1024, 576)
    assert size_for("9:16") == (576, 1024)
    assert size_for("3:4", long_side=512) == (384, 512)


def test_image_sizes_are_read_from_the_bytes():
    assert image_info(draw_test_picture("x", 40, 30)) == ("png", 40, 30)
    jpeg = (b"\xff\xd8\xff\xe0" + struct.pack(">H", 16) + b"JFIF\x00" + b"\x00" * 9
            + b"\xff\xc0" + struct.pack(">HBHH", 17, 8, 300, 400) + b"\x00" * 10)
    assert image_info(jpeg) == ("jpeg", 400, 300)
    assert image_info(b"hello")[0] == "bin"


def test_catalog_ids_are_unique_and_shapes_are_known():
    seen = [spec.id for spec in catalog.CATALOG]
    assert len(seen) == len(set(seen))
    for spec in catalog.CATALOG:
        assert spec.speed in ("fast", "standard", "slow")
        assert set(spec.aspect_ratios) <= {"1:1", "3:4", "4:3", "9:16", "16:9"}


def test_a_cloudinary_url_pasted_with_its_name_still_works(monkeypatch):
    from config import _cloudinary_url

    monkeypatch.setenv("CLOUDINARY_URL", "CLOUDINARY_URL=cloudinary://key:secret@cloud")
    assert _cloudinary_url() == "cloudinary://key:secret@cloud"
    monkeypatch.setenv("CLOUDINARY_URL", '"cloudinary://key:secret@cloud"')
    assert _cloudinary_url() == "cloudinary://key:secret@cloud"
    monkeypatch.setenv("CLOUDINARY_URL", "https://api.cloudinary.com/v1_1/cloud")
    assert _cloudinary_url() == ""
