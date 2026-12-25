"""Сжимает картинки и json мода без потерь. Запускать после добавления новой косметики."""
import io, json
from pathlib import Path
from PIL import Image
ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets"
for p in ROOT.rglob("*.json"):
    p.write_text(json.dumps(json.loads(p.read_text("utf-8")), separators=(",", ":"), ensure_ascii=False), "utf-8")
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
    p.write_bytes(best)
