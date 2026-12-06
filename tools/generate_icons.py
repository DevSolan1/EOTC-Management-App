from pathlib import Path

from PIL import Image, ImageDraw

SRC = Path(
    r"C:\Users\hp\.cursor\projects\c-Users-hp-AndroidStudioProjects-ChurchManagementApp"
    r"\assets\1711658800381-0a708130-6ed4-4830-8b8f-272ea598582b.jpg"
)
RES = Path(__file__).resolve().parents[1] / "app" / "src" / "main" / "res"

MIPMAP_SIZES = {
    "mdpi": 48,
    "hdpi": 72,
    "xhdpi": 96,
    "xxhdpi": 144,
    "xxxhdpi": 192,
}

# Adaptive icon layers are 108dp; xxxhdpi = 432px.
FOREGROUND_SIZES = {
    "mdpi": 108,
    "hdpi": 162,
    "xhdpi": 216,
    "xxhdpi": 324,
    "xxxhdpi": 432,
}


def square_crop(image: Image.Image) -> Image.Image:
    width, height = image.size
    side = min(width, height)
    left = (width - side) // 2
    # Bias slightly upward so the gold domes stay in the icon.
    top = max(0, int((height - side) * 0.18))
    if top + side > height:
        top = height - side
    return image.crop((left, top, left + side, top + side))


def round_icon(image: Image.Image) -> Image.Image:
    size = image.size[0]
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, size - 1, size - 1), fill=255)
    rounded = image.convert("RGBA")
    rounded.putalpha(mask)
    return rounded


def save_png(image: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path, "PNG")
    print("wrote", path)


def main() -> None:
    source = Image.open(SRC).convert("RGB")
    cropped = square_crop(source)

    for density, size in MIPMAP_SIZES.items():
        folder = RES / f"mipmap-{density}"
        for old in folder.glob("ic_launcher*"):
            old.unlink()
        resized = cropped.resize((size, size), Image.Resampling.LANCZOS)
        save_png(resized, folder / "ic_launcher.png")
        save_png(round_icon(resized), folder / "ic_launcher_round.png")

    for density, size in FOREGROUND_SIZES.items():
        folder = RES / f"drawable-{density}"
        resized = cropped.resize((size, size), Image.Resampling.LANCZOS)
        save_png(resized, folder / "ic_launcher_foreground.png")
        save_png(resized, folder / "ic_launcher_background.png")

    login = cropped.resize((512, 512), Image.Resampling.LANCZOS)
    save_png(login, RES / "drawable" / "app_icon.png")
    print("done")


if __name__ == "__main__":
    main()
