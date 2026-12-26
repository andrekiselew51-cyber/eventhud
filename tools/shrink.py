"""Сжимает картинки и json мода (без потерь, кроме картинок-подсказок в меню). Запускать после добавления новой косметики."""
import io, json
from pathlib import Path
from PIL import Image
ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets"
def short(v):  # в моделях хватает трёх знаков после запятой
    if isinstance(v, float):
        return int(v) if v == int(v) else round(v, 3)
    if isinstance(v, list):
        return [short(x) for x in v]
    return {k: short(x) for k, x in v.items()} if isinstance(v, dict) else v

for p in ROOT.rglob("*.json"):
    data = json.loads(p.read_text("utf-8"))
    p.write_text(json.dumps(short(data) if "models" in p.parts else data, separators=(",", ":"), ensure_ascii=False), "utf-8")
for p in ROOT.rglob("*.png"):
    src = Image.open(p).convert("RGBA")
    best = p.read_bytes()
    tries = [src]
    colors = src.getcolors(256)
    if colors:  # картинка из 256 цветов и меньше помещается в палитру
        pal = [c for _, c in colors]
        im = Image.new("P", src.size)
        im.putdata([pal.index(c) for c in (getattr(src, "get_flattened_data", None) or src.getdata)()])
        im.putpalette([v for c in pal for v in c], "RGBA")
        tries.append(im)
    for im in tries:
        b = io.BytesIO(); im.save(b, "PNG", optimize=True)
        data = b.getvalue()
        if len(data) < len(best) and Image.open(io.BytesIO(data)).convert("RGBA").tobytes() == src.tobytes():
            best = data
    if p.parent.name == "preview":  # картинки в меню маленькие: 48 цветов на глаз почти не отличить
        b = io.BytesIO()
        src.quantize(48, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).save(b, "PNG", optimize=True)
        if len(b.getvalue()) < len(best):
            best = b.getvalue()
    p.write_bytes(best)
