"""Bingkai tangkapan layar HP menjadi gambar toko Google Play (1080 x 1920 PNG).

Pakai:   python buat_gambar_toko.py
Masukan: mentah/<nomor>-<judul>.png, misalnya "1-Tanya apa saja.png"
Keluaran: screenshots/<nomor>.png
Butuh:   pip install pillow

Perlu dibingkai karena Play menolak gambar yang sisi panjangnya lebih dari
2x sisi pendek, sedangkan layar HP sekarang umumnya 20:9.
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

SIZE = (1080, 1920)
BACKGROUND, TEXT = "#2A2466", "#FFFFFF"
SHOT_TOP, SHOT_HEIGHT, RADIUS = 260, 1580, 40
FONTS = ["C:/Windows/Fonts/segoeuib.ttf", "/usr/share/fonts/opentype/inter/Inter-Bold.otf"]
HERE = Path(__file__).parent


def load_font(size: int) -> ImageFont.FreeTypeFont:
    path = next((f for f in FONTS if Path(f).exists()), None)
    if path is None:
        raise SystemExit("Font tidak ditemukan; tambahkan jalurnya di FONTS.")
    return ImageFont.truetype(path, size)


def fit_font(text: str, max_width: int) -> ImageFont.FreeTypeFont:
    size = 64
    while size > 32 and load_font(size).getlength(text) > max_width:
        size -= 2
    return load_font(size)


def frame(source: Path) -> Path:
    number, title = source.stem.split("-", 1)
    shot = Image.open(source).convert("RGB")
    width = round(shot.width * SHOT_HEIGHT / shot.height)
    shot = shot.resize((width, SHOT_HEIGHT), Image.LANCZOS)

    mask = Image.new("L", (width * 2, SHOT_HEIGHT * 2))
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, width * 2 - 1, SHOT_HEIGHT * 2 - 1), RADIUS * 2, fill=255)
    mask = mask.resize(shot.size, Image.LANCZOS)

    canvas = Image.new("RGB", SIZE, BACKGROUND)
    canvas.paste(shot, ((SIZE[0] - width) // 2, SHOT_TOP), mask)
    ImageDraw.Draw(canvas).text((SIZE[0] // 2, SHOT_TOP // 2), title, TEXT, fit_font(title, 960), anchor="mm")

    target = HERE / "screenshots" / f"{number}.png"
    target.parent.mkdir(exist_ok=True)
    canvas.save(target)
    return target


if __name__ == "__main__":
    sources = sorted((HERE / "mentah").glob("[0-9]*-*.png"))
    if not sources:
        raise SystemExit("Belum ada gambar di folder mentah/.")
    for source in sources:
        print(frame(source))
