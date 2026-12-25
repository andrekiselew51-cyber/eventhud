"""Картинки очков, шарфов и хвостов."""
from pathlib import Path
from PIL import Image, ImageDraw
OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/eventhud/textures/cosmetic"

def glasses(name, frame, lens):
    im = Image.new("RGBA", (16, 5)); d = ImageDraw.Draw(im)
    for x in (2, 9): d.rectangle((x, 0, x + 4, 4), fill=lens, outline=frame)
    d.line((7, 1, 8, 1), fill=frame); d.line((0, 1, 1, 1), fill=frame); d.line((14, 1, 15, 1), fill=frame)
    im.save(OUT / f"glasses_{name}.png")
def stripes(name, colors):
    im = Image.new("RGBA", (8, 8)); d = ImageDraw.Draw(im)
    for y in range(8): d.line((0, y, 7, y), fill=colors[y * len(colors) // 8])
    im.save(OUT / f"scarf_{name}.png")
def tail(name, main, dark, tip):
    for suffix, a, b in (("", main, dark), ("_tip", tip, tip)):
        im = Image.new("RGBA", (8, 8), a); d = ImageDraw.Draw(im)
        for p in ((1, 2), (5, 1), (3, 5), (6, 6)): d.point(p, fill=b)
        im.save(OUT / f"tail_{name}{suffix}.png")

for n, f, l in (("black", "#111111", (200, 230, 255, 0)), ("sun", "#111111", "#22242c"), ("pink", "#e0407a", "#ffa0c4"),
                ("gold", "#e8b830", (255, 240, 170, 0)), ("neon", "#00ffe6", "#ff28c8"), ("shade", "#c02020", "#ff7a30")):
    glasses(n, f, l)
for n, c in (("red", ["#c8202c", "#a81420"]), ("blue", ["#2c60d0", "#1c48a8"]), ("green", ["#2e9050", "#1f7040"]),
             ("rainbow", ["#e03030", "#ff9020", "#ffe030", "#30c050", "#3080ff", "#9040e0"]),
             ("candy", ["#ffffff", "#d02030", "#ffffff", "#d02030"]), ("black", ["#24242a", "#141418"])):
    stripes(n, c)
tail("fox", "#e8781e", "#c05c10", "#fff4e0"); tail("cat", "#70707c", "#50505a", "#f0f0f0")
tail("wolf", "#b8bcc4", "#8c909a", "#e8eaee"); tail("dragon", "#3fa03c", "#2a7028", "#ffd23f")
tail("bunny", "#f4f4f4", "#d8d8e0", "#f4f4f4")
