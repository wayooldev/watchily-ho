"""Generate Bingely branding assets (strip baked checkerboard, resize icons)."""

from __future__ import annotations

from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
BRANDING = ROOT / "public" / "branding"
PUBLIC_ICONS = ROOT / "public" / "icons"
ANDROID_RES = ROOT / "apps" / "android" / "app" / "src" / "main" / "res"
APP_ICON_DIR = ROOT / "src" / "app"

BG = (5, 7, 13, 255)  # #05070d — matches PWA / dark brand


def is_bg_candidate(r: int, g: int, b: int) -> bool:
    chroma = max(r, g, b) - min(r, g, b)
    if chroma > 18:
        return False
    luma = (r + g + b) / 3.0
    # Checkerboard tiles: near-black or mid gray. Keep film (~40–70) and whites.
    if luma <= 12:
        return True
    if 105 <= luma <= 185:
        return True
    return False


def strip_checkerboard(im: Image.Image) -> Image.Image:
    """Remove Gemini-style baked checkerboard (near-black / mid-gray tiles)."""
    rgba = im.convert("RGBA")
    pixels = list(rgba.getdata())
    cleaned = []
    for r, g, b, a in pixels:
        if a and is_bg_candidate(r, g, b):
            cleaned.append((0, 0, 0, 0))
        else:
            cleaned.append((r, g, b, a))
    rgba.putdata(cleaned)
    return rgba


def fit_on_canvas(
    src: Image.Image,
    size: int,
    *,
    pad_ratio: float = 0.18,
    background: tuple[int, int, int, int] | None = BG,
) -> Image.Image:
    canvas = Image.new("RGBA", (size, size), background or (0, 0, 0, 0))
    max_side = int(size * (1.0 - 2 * pad_ratio))
    fitted = src.copy()
    fitted.thumbnail((max_side, max_side), Image.Resampling.LANCZOS)
    x = (size - fitted.width) // 2
    y = (size - fitted.height) // 2
    canvas.alpha_composite(fitted, (x, y))
    return canvas


def adaptive_foreground(src: Image.Image, size: int = 432) -> Image.Image:
    """108dp * 4 = 432px; safe zone ~66% of full adaptive icon."""
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    max_side = int(size * 0.66)
    fitted = src.copy()
    fitted.thumbnail((max_side, max_side), Image.Resampling.LANCZOS)
    x = (size - fitted.width) // 2
    y = (size - fitted.height) // 2
    canvas.alpha_composite(fitted, (x, y))
    return canvas


def save_png(im: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path, "PNG", optimize=True)
    print("wrote", path.relative_to(ROOT))


def main() -> None:
    mark_raw = Image.open(BRANDING / "bingely-mark.png")
    lockup_raw = Image.open(BRANDING / "bingely-lockup.png")

    mark = strip_checkerboard(mark_raw)
    lockup = strip_checkerboard(lockup_raw)
    save_png(mark, BRANDING / "bingely-mark.png")
    save_png(lockup, BRANDING / "bingely-lockup.png")

    # Web / PWA icons
    for size, name in [
        (192, "192.png"),
        (512, "512.png"),
        (192, "maskable-192.png"),
        (512, "maskable-512.png"),
    ]:
        pad = 0.22 if "maskable" in name else 0.12
        save_png(fit_on_canvas(mark, size, pad_ratio=pad), PUBLIC_ICONS / name)

    # Apple / Next metadata icons
    save_png(fit_on_canvas(mark, 180, pad_ratio=0.12), APP_ICON_DIR / "apple-icon.png")
    save_png(fit_on_canvas(mark, 32, pad_ratio=0.08), APP_ICON_DIR / "icon.png")
    save_png(fit_on_canvas(mark, 1200, pad_ratio=0.2), BRANDING / "og.png")

    # Android mipmaps (legacy raster) + adaptive foreground
    fg = adaptive_foreground(mark, 432)
    save_png(fg, ANDROID_RES / "drawable" / "ic_launcher_foreground.png")

    densities = {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
        "mipmap-xxxhdpi": 192,
    }
    for folder, size in densities.items():
        icon = fit_on_canvas(mark, size, pad_ratio=0.12, background=BG)
        save_png(icon, ANDROID_RES / folder / "ic_launcher.png")
        save_png(icon, ANDROID_RES / folder / "ic_launcher_round.png")

    # Splash brand mark (transparent) + full lockup for splash composable
    splash_mark = fit_on_canvas(mark, 512, pad_ratio=0.1, background=(0, 0, 0, 0))
    save_png(splash_mark, ANDROID_RES / "drawable" / "bingely_mark.png")
    splash_lockup = Image.new("RGBA", (1024, 1024), (0, 0, 0, 0))
    fitted = lockup.copy()
    fitted.thumbnail((900, 900), Image.Resampling.LANCZOS)
    splash_lockup.alpha_composite(
        fitted,
        ((1024 - fitted.width) // 2, (1024 - fitted.height) // 2),
    )
    save_png(splash_lockup, ANDROID_RES / "drawable" / "bingely_lockup.png")

    print("done")


if __name__ == "__main__":
    main()
