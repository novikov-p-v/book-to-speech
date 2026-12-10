"""Generates Google Play store graphics into docs/store/: icon-512.png, feature-1024x500.png and captioned
phone screenshots (framed/{ru,en}/*.png, 1200x2400) built from the raw captures in docs/store/screenshots/.

The artwork mirrors the launcher icon (app/src/main/res/drawable/ic_launcher.xml): an open book with
sound waves. Drawn at 4x and downsampled for smooth edges.   usage: python3 tools/store_graphics.py
"""
import os
from PIL import Image, ImageDraw, ImageFont

OUT = os.path.join(os.path.dirname(__file__), "..", "docs", "store")
FONT = "/usr/share/fonts/truetype/noto/NotoSans-Bold.ttf"
FONT_REG = "/usr/share/fonts/truetype/noto/NotoSans-Regular.ttf"
INDIGO, INDIGO_DARK, WHITE, AMBER = (63, 81, 181), (48, 63, 159), (255, 255, 255), (255, 193, 7)


def draw_mark(d: ImageDraw.ImageDraw, x: float, y: float, s: float):
    """Book + waves in a 108x108 design grid at (x, y), scale s per unit."""
    P = lambda pts: [(x + px * s, y + py * s) for px, py in pts]
    # left and right pages (curved tops approximated by polygons)
    left = [(24, 38), (31, 35.5), (41, 35), (52, 40), (52, 74), (42, 69.5), (31, 69.5), (24, 72)]
    right = [(56, 40), (66, 34.5), (77, 34.5), (84, 38), (84, 72), (77, 69.5), (66, 69.5), (56, 74)]
    d.polygon(P(left), fill=WHITE)
    d.polygon(P(right), fill=WHITE)
    # sound waves
    w = max(1, int(3.2 * s))
    for r in (7, 14):
        cx, cy = 86, 36
        d.arc([x + (cx - r) * s, y + (cy - r) * s, x + (cx + r) * s, y + (cy + r) * s], start=-60, end=60, fill=AMBER, width=w)


def icon(size=512):
    k = 4
    img = Image.new("RGB", (size * k, size * k), INDIGO)
    d = ImageDraw.Draw(img)
    # artwork bounds in the 108 grid: x 24..100, y 22..74 -> centre (62, 48); keep inside Play's safe zone
    f = 0.82
    u = size * k / 108
    draw_mark(d, (54 - 62 * f) * u, (54 - 48 * f) * u, u * f)
    return img.resize((size, size), Image.LANCZOS)


def feature(w=1024, h=500):
    k = 3
    img = Image.new("RGB", (w * k, h * k), INDIGO)
    d = ImageDraw.Draw(img)
    # soft diagonal band for depth
    d.polygon([(w * k * 0.55, 0), (w * k, 0), (w * k, h * k), (w * k * 0.38, h * k)], fill=INDIGO_DARK)
    s = h * k / 108 * 0.9
    draw_mark(d, 20 * k, 10 * k, s)
    tx = 450 * k
    size = 76
    while ImageFont.truetype(FONT, size * k).getlength("Book to Speech") > (w - 450 - 40) * k:
        size -= 2
    title = ImageFont.truetype(FONT, size * k)
    sub = ImageFont.truetype(FONT_REG, 34 * k)
    d.text((tx, 150 * k), "Book to Speech", font=title, fill=WHITE)
    d.text((tx, 260 * k), "Your books, read aloud.", font=sub, fill=WHITE)
    d.text((tx, 310 * k), "Natural voices, fully offline.", font=sub, fill=AMBER)
    return img.resize((w, h), Image.LANCZOS)


# (raw capture, (RU title, RU subtitle), (EN title, EN subtitle)); order = order in the listing per language
SHOTS = {
    "ru": [
        ("2-reader-ru", "Слушайте свои книги", "Естественные голоса без интернета"),
        ("4-voices", "Нейросетевые голоса", "31 язык, всё работает на телефоне"),
        ("6-voice-picker", "Выберите свой голос", "Прослушайте перед загрузкой"),
        ("3-reader-en", "Книги на разных языках", "Язык определяется автоматически"),
        ("5-chapters", "Удобно по главам", "И экспорт глав в аудиофайлы"),
        ("1-library", "Вся библиотека под рукой", "TXT, FB2 и PDF, место сохраняется"),
    ],
    "en": [
        ("3-reader-en", "Listen to your books", "Natural voices, fully offline"),
        ("4-voices", "Neural voices on device", "31 languages, no internet needed"),
        ("6-voice-picker", "Pick your favourite voice", "Preview before you download"),
        ("2-reader-ru", "Books in many languages", "Language is detected automatically"),
        ("5-chapters", "Jump to any chapter", "Export chapters to audio files"),
        ("1-library", "Your whole library", "TXT, FB2 and PDF, place remembered"),
    ],
}


def fit_font(path, text, size, max_w):
    while ImageFont.truetype(path, size).getlength(text) > max_w:
        size -= 2
    return ImageFont.truetype(path, size)


def framed(raw: Image.Image, title: str, subtitle: str, w=1200, h=2400):
    img = Image.new("RGB", (w, h), INDIGO)
    d = ImageDraw.Draw(img)
    d.polygon([(w * 0.6, 0), (w, 0), (w, h), (w * 0.15, h)], fill=INDIGO_DARK)
    tf = fit_font(FONT, title, 92, w - 120)
    sf = fit_font(FONT_REG, subtitle, 54, w - 120)
    d.text((w / 2, 190), title, font=tf, fill=WHITE, anchor="mm")
    d.text((w / 2, 300), subtitle, font=sf, fill=AMBER, anchor="mm")
    # phone: bezel + screen with rounded corners, bottom runs off the canvas
    sw = 880
    sh = round(raw.height * sw / raw.width)
    x, y, bz, r = (w - sw) // 2, 420, 22, 64
    d.rounded_rectangle([x - bz, y - bz, x + sw + bz, y + sh + bz], radius=r + bz, fill=(24, 24, 32))
    screen = raw.convert("RGB").resize((sw, sh), Image.LANCZOS)
    mask = Image.new("L", (sw * 4, sh * 4), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, sw * 4 - 1, sh * 4 - 1], radius=r * 4, fill=255)
    img.paste(screen, (x, y), mask.resize((sw, sh), Image.LANCZOS))
    return img


def screenshots():
    src = os.path.join(OUT, "screenshots")
    for lang, items in SHOTS.items():
        dst = os.path.join(OUT, "framed", lang)
        os.makedirs(dst, exist_ok=True)
        for i, (name, title, sub) in enumerate(items, 1):
            raw = Image.open(os.path.join(src, name + ".png"))
            framed(raw, title, sub).save(os.path.join(dst, f"{i}-{name}.png"))


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    icon().save(os.path.join(OUT, "icon-512.png"))
    feature().save(os.path.join(OUT, "feature-1024x500.png"))
    screenshots()
    print("written to", os.path.abspath(OUT))
