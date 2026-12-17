#!/usr/bin/env python3
"""Generate centered Noctone launcher icons from the original artwork.

The v6 Miyu foreground contained a semi-transparent background remnant below
the solid artwork. Its alpha>=192 (solid) bbox therefore sat 28.5 px above
the canvas centre even though the faint alpha>=1 bbox looked centred. This
generator keys the artwork out again, measures the solid core bbox, places
that bbox's centre on the 432 px canvas centre, and then applies a final
integer-pixel correction measured from the generated alpha channel.
"""

from __future__ import annotations

import json
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont
from scipy import ndimage

ROOT = Path(__file__).resolve().parents[1]
JAM = ROOT.parent / "noctone-jam"
CANVAS = 432
TARGET_CORE_MAX = 268  # 62.0% of 432, inside the adaptive-icon safe zone.
SOLID_ALPHA = 192
DENSITIES = {
    "drawable-mdpi": 108,
    "drawable-hdpi": 162,
    "drawable-xhdpi": 216,
    "drawable-xxhdpi": 324,
    "drawable-xxxhdpi": 432,
}
MIDNIGHT = (11, 16, 38)


def bbox(mask: np.ndarray) -> tuple[int, int, int, int]:
    ys, xs = np.where(mask)
    if len(xs) == 0:
        raise ValueError("empty mask")
    return int(xs.min()), int(ys.min()), int(xs.max()) + 1, int(ys.max()) + 1


def centre(box: tuple[int, int, int, int]) -> tuple[float, float]:
    return ((box[0] + box[2]) / 2, (box[1] + box[3]) / 2)


def unmultiply(rgb: np.ndarray, alpha: np.ndarray, bg: tuple[int, int, int]) -> np.ndarray:
    out = rgb.astype(np.float32)
    bg_arr = np.array(bg, dtype=np.float32)
    visible = alpha > 0.03
    out[visible] = (out[visible] - (1 - alpha[visible, None]) * bg_arr) / alpha[visible, None]
    return np.clip(out, 0, 255).astype(np.uint8)


def extract_miyu(path: Path) -> tuple[Image.Image, tuple[int, int, int, int]]:
    rgb = np.array(Image.open(path).convert("RGB"))
    lum = rgb.max(axis=2).astype(np.float32)
    labels, _ = ndimage.label(lum >= 150)
    sizes = np.bincount(labels.ravel())
    core = labels == int(np.argmax(sizes[1:]) + 1)
    dist = ndimage.distance_transform_edt(~core)
    alpha = np.clip((lum - 62) / (168 - 62), 0, 1) ** 0.85
    alpha *= np.clip((58 - dist) / 18, 0, 1)
    alpha[core] = 1
    alpha[dist > 58] = 0
    rgba = np.dstack([unmultiply(rgb, alpha, (8, 12, 38)), np.round(alpha * 255).astype(np.uint8)])
    return Image.fromarray(rgba, "RGBA"), bbox(core)


def extract_sayuri(path: Path) -> tuple[Image.Image, tuple[int, int, int, int]]:
    rgb = np.array(Image.open(path).convert("RGB"))
    lum = rgb.max(axis=2).astype(np.float32)
    labels, _ = ndimage.label(lum >= 90)
    sizes = np.bincount(labels.ravel())
    core = np.isin(labels, [i for i in range(1, len(sizes)) if sizes[i] >= 1000])
    dist = ndimage.distance_transform_edt(~core)
    alpha = np.clip((lum - 38) / (95 - 38), 0, 1)
    alpha[core] = 1
    alpha[dist > 8] = 0
    rgba = np.dstack([unmultiply(rgb, alpha, MIDNIGHT), np.round(alpha * 255).astype(np.uint8)])
    return Image.fromarray(rgba, "RGBA"), bbox(core)


def shift_image(image: Image.Image, dx: int, dy: int) -> Image.Image:
    out = Image.new("RGBA", image.size, (0, 0, 0, 0))
    out.alpha_composite(image, (dx, dy))
    return out


def centred_master(extracted: Image.Image, core_box: tuple[int, int, int, int]) -> tuple[Image.Image, dict]:
    alpha = np.array(extracted)[:, :, 3]
    support_box = bbox(alpha > 0)
    crop = extracted.crop(support_box)
    core_w = core_box[2] - core_box[0]
    core_h = core_box[3] - core_box[1]
    scale = TARGET_CORE_MAX / max(core_w, core_h)
    resized = crop.resize(
        (max(1, round(crop.width * scale)), max(1, round(crop.height * scale))),
        Image.Resampling.LANCZOS,
    )
    core_cx = (core_box[0] - support_box[0] + core_w / 2) * scale
    core_cy = (core_box[1] - support_box[1] + core_h / 2) * scale
    master = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))
    master.alpha_composite(resized, (round(CANVAS / 2 - core_cx), round(CANVAS / 2 - core_cy)))

    # Correct from the actual generated solid alpha, not from the source
    # geometry alone. Two passes are enough for resize rounding.
    for _ in range(2):
        solid_box = bbox(np.array(master)[:, :, 3] >= SOLID_ALPHA)
        cx, cy = centre(solid_box)
        dx, dy = round(CANVAS / 2 - cx), round(CANVAS / 2 - cy)
        if dx == 0 and dy == 0:
            break
        master = shift_image(master, dx, dy)

    final_alpha = np.array(master)[:, :, 3]
    solid_box = bbox(final_alpha >= SOLID_ALPHA)
    support_final = bbox(final_alpha > 0)
    cx, cy = centre(solid_box)
    metrics = {
        "source_core_bbox": core_box,
        "final_solid_bbox": solid_box,
        "final_solid_centre": [cx, cy],
        "final_offset_px": [cx - CANVAS / 2, cy - CANVAS / 2],
        "final_support_bbox": support_final,
        "scale": scale,
    }
    if max(abs(cx - CANVAS / 2), abs(cy - CANVAS / 2)) > 2:
        raise AssertionError(f"centring failed: {metrics}")
    return master, metrics


def before_metrics(path: Path) -> dict:
    alpha = np.array(Image.open(path).convert("RGBA"))[:, :, 3]
    solid_box = bbox(alpha >= SOLID_ALPHA)
    cx, cy = centre(solid_box)
    return {
        "solid_bbox": solid_box,
        "solid_centre": [cx, cy],
        "offset_px": [cx - CANVAS / 2, cy - CANVAS / 2],
    }


def save_density_assets(master: Image.Image, stem: str) -> None:
    alpha = np.array(master)[:, :, 3]
    mono = Image.fromarray(
        np.dstack([np.full_like(alpha, 255), np.full_like(alpha, 255), np.full_like(alpha, 255), alpha]),
        "RGBA",
    )
    for folder, size in DENSITIES.items():
        out_dir = ROOT / "androidApp/src/main/res" / folder
        master.resize((size, size), Image.Resampling.LANCZOS).save(out_dir / f"{stem}_foreground.png", optimize=True)
        mono.resize((size, size), Image.Resampling.LANCZOS).save(out_dir / f"{stem}_monochrome.png", optimize=True)


def save_widget_glyph(master: Image.Image) -> None:
    """White Miyu silhouette for widget placeholders (tint slot)."""
    alpha = np.array(master)[:, :, 3]
    box = bbox(alpha > 0)
    glyph = Image.fromarray(
        np.dstack([np.full_like(alpha, 255), np.full_like(alpha, 255), np.full_like(alpha, 255), alpha]),
        "RGBA",
    ).crop(box)
    sizes = {"drawable-mdpi": 72, "drawable-hdpi": 108, "drawable-xhdpi": 144, "drawable-xxhdpi": 216, "drawable-xxxhdpi": 288}
    for folder, size in sizes.items():
        canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        target = round(size * 0.8)
        scale = target / max(glyph.width, glyph.height)
        resized = glyph.resize((round(glyph.width * scale), round(glyph.height * scale)), Image.Resampling.LANCZOS)
        canvas.alpha_composite(resized, ((size - resized.width) // 2, (size - resized.height) // 2))
        canvas.save(ROOT / "androidApp/src/main/res" / folder / "noctone_widget_glyph.png", optimize=True)


def save_mark(master: Image.Image) -> None:
    # In-app mark: same centred Miyu artwork on a transparent 512 px canvas.
    mark = master.resize((512, 512), Image.Resampling.LANCZOS)
    mark.save(ROOT / "shared/src/commonMain/composeResources/drawable/noctone_mark.png", optimize=True)


def composite(master: Image.Image, size: int) -> Image.Image:
    icon = Image.new("RGBA", (size, size), (*MIDNIGHT, 255))
    icon.alpha_composite(master.resize((size, size), Image.Resampling.LANCZOS))
    return icon


def masked(master: Image.Image, size: int, shape: str) -> Image.Image:
    icon = composite(master, size)
    mask = Image.new("L", (size, size), 0)
    draw = ImageDraw.Draw(mask)
    if shape == "circle":
        draw.ellipse((0, 0, size - 1, size - 1), fill=255)
    else:
        draw.rounded_rectangle((0, 0, size - 1, size - 1), radius=round(size * 0.24), fill=255)
    out = Image.new("RGBA", (size, size), (24, 24, 32, 255))
    out.paste(icon, (0, 0), mask)
    return out


def draw_crosshair(tile: Image.Image, master: Image.Image) -> Image.Image:
    tile = tile.copy()
    draw = ImageDraw.Draw(tile)
    c = tile.width // 2
    draw.line((c, 0, c, tile.height), fill=(255, 64, 64, 255), width=2)
    draw.line((0, c, tile.width, c), fill=(255, 64, 64, 255), width=2)
    solid = bbox(np.array(master)[:, :, 3] >= SOLID_ALPHA)
    scale = tile.width / CANVAS
    rect = tuple(round(v * scale) for v in solid)
    draw.rectangle(rect, outline=(64, 224, 255, 255), width=2)
    return tile


def font(size: int, bold: bool = False) -> ImageFont.ImageFont:
    name = "DejaVuSans-Bold.ttf" if bold else "DejaVuSans.ttf"
    try:
        return ImageFont.truetype(f"/usr/share/fonts/truetype/dejavu/{name}", size)
    except OSError:
        return ImageFont.load_default()


def make_proof(masters: dict[str, Image.Image], metrics: dict) -> None:
    width, height = 1240, 940
    proof = Image.new("RGB", (width, height), (13, 14, 22))
    draw = ImageDraw.Draw(proof)
    draw.text((24, 18), "Noctone v7 — logo dipusatkan dari bbox artwork padat", fill=(255, 243, 214), font=font(30, True))
    draw.text(
        (24, 58),
        "Garis merah = tengah kanvas · kotak cyan = bbox solid (alpha>=192) · latar Midnight #0B1026",
        fill=(168, 216, 255),
        font=font(19),
    )
    labels = ["192px + crosshair", "48px (x4)", "lingkaran 96px", "squircle 96px"]
    rows = [("Utama — Miyu v7", masters["Miyu"]), ("Alternatif — Sayuri v7", masters["Sayuri"])]
    tile = 192
    xs = [24, 336, 648, 960]
    for row, (label, master) in enumerate(rows):
        y = 112 + row * 410
        draw.text((24, y), label, fill=(184, 241, 212), font=font(24, True))
        tiles = [
            draw_crosshair(composite(master, tile), master),
            composite(master, 48).resize((tile, tile), Image.Resampling.NEAREST),
            masked(master, 96, "circle").resize((tile, tile), Image.Resampling.NEAREST),
            masked(master, 96, "squircle").resize((tile, tile), Image.Resampling.NEAREST),
        ]
        for x, img, lab in zip(xs, tiles, labels):
            proof.paste(img, (x, y + 38))
            draw.text((x, y + 238), lab, fill=(240, 240, 240), font=font(18))
        m = metrics[label.split(" — ")[1].split()[0]]
        draw.text(
            (24, y + 278),
            f"bbox solid {m['final_solid_bbox']} · pusat {m['final_solid_centre']} · offset {m['final_offset_px']} px",
            fill=(205, 180, 240),
            font=font(18),
        )
    proof.save(ROOT / "gate-v7-icon-proof.png", optimize=True)


def main() -> None:
    before = {
        "Miyu": before_metrics(ROOT / "androidApp/src/main/res/drawable-xxxhdpi/noctone_foreground.png"),
        "Sayuri": before_metrics(ROOT / "androidApp/src/main/res/drawable-xxxhdpi/noctone_alt_foreground.png"),
    }
    extracted = {
        "Miyu": extract_miyu(JAM / "miyu-ikon.webp"),
        "Sayuri": extract_sayuri(JAM / "r2-sayuri-logo.webp"),
    }
    masters: dict[str, Image.Image] = {}
    metrics: dict[str, dict] = {}
    for name, (image, core_box) in extracted.items():
        masters[name], metrics[name] = centred_master(image, core_box)
    save_density_assets(masters["Miyu"], "noctone")
    save_density_assets(masters["Sayuri"], "noctone_alt")
    save_widget_glyph(masters["Miyu"])
    save_mark(masters["Miyu"])
    make_proof(masters, metrics)
    report = {"before_v6": before, "after_v7": metrics}
    (ROOT / "gate-v7-icon-metrics.json").write_text(json.dumps(report, indent=2) + "\n")
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
