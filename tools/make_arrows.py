"""Гладкие белые стрелки (цвет задаёт игра). Рисуются вчетверо крупнее и уменьшаются."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/eventhud/textures/arrow"
OUT.mkdir(parents=True, exist_ok=True)
N = 256
SHAPES = [
    [(32, 10), (52, 50), (32, 41), (12, 50)],             # стрела
    [(32, 12), (53, 48), (11, 48)],                       # треугольник
    [(32, 12), (56, 40), (48, 48), (32, 30), (16, 48), (8, 40)],  # галочка
    [(32, 6), (43, 52), (32, 45), (21, 52)],              # игла
]
for i, shape in enumerate(SHAPES):
    mask = Image.new("L", (N, N), 0)
    ImageDraw.Draw(mask).polygon([(x * 4, y * 4) for x, y in shape], fill=255)
    glow = mask.filter(ImageFilter.GaussianBlur(14)).point(lambda v: int(v * .75))
    alpha = Image.composite(mask, glow, mask)
    im = Image.new("RGBA", (N, N), (255, 255, 255, 0)); im.putalpha(alpha)
    im.resize((64, 64), Image.LANCZOS).save(OUT / f"{i}.png", optimize=True)
    (OUT / f"{i}.png.mcmeta").write_text('{"texture":{"blur":true}}')
