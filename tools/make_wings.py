"""Рисует картинки новых крыльев (64x64, левый край — у спины)."""
import math
from pathlib import Path
from PIL import Image, ImageDraw
OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/eventhud/textures/wings"

def new():
    im = Image.new("RGBA", (64, 64)); return im, ImageDraw.Draw(im)
def at(a, r, o=(2, 28)):  # точка под углом a (градусы, вверх плюс) на расстоянии r от спины
    return (o[0] + r * math.cos(math.radians(a)), o[1] - r * math.sin(math.radians(a)))
def blade(d, a, r, w, fill, edge):
    d.polygon([(2, 28), at(a + w, r * .55), at(a, r), at(a - w, r * .55)], fill=fill, outline=edge)

def fairy():
    im, d = new()
    for box, c in (((4, 6, 40, 32), (170, 240, 255)), ((26, 8, 60, 28), (255, 190, 240)), ((6, 28, 36, 54), (255, 225, 150))):
        d.ellipse(box, fill=c, outline=(255, 255, 255), width=2)
    for a, r in ((28, 52), (5, 40), (-35, 30)): d.line([(2, 30), at(a, r)], fill=(255, 255, 255))
    return im
def dragonfly():
    im, d = new()
    for a, r in ((24, 60), (-4, 56), (-30, 44)):
        blade(d, a, r, 11, (120, 230, 210), (20, 90, 100))
        d.line([(2, 28), at(a, r - 3)], fill=(20, 90, 100))
        d.ellipse([*[v - 2 for v in at(a, r - 9)], *[v + 2 for v in at(a, r - 9)]], fill=(20, 60, 90))
    return im
def mech():
    im, d = new()
    for i, a in enumerate((28, 10, -8, -26, -44)):
        r = 60 - i * 6
        blade(d, a, r, 6, (150, 160, 175) if i % 2 else (190, 200, 212), (55, 62, 76))
        d.line([(2, 28), at(a, r - 6)], fill=(255, 150, 40))
    d.ellipse((0, 20, 18, 38), fill=(70, 78, 94), outline=(210, 215, 225), width=2)
    d.ellipse((6, 26, 12, 32), fill=(255, 150, 40))
    return im
def crystal():
    im, d = new()
    cols = ((220, 170, 255), (165, 100, 240), (120, 215, 255))
    for i, (a, r) in enumerate(((38, 46), (16, 62), (-6, 52), (-28, 46), (-50, 34))):
        d.polygon([(2, 28), at(a + 9, r * .7), at(a, r)], fill=cols[i % 3], outline=(255, 255, 255))
        d.polygon([(2, 28), at(a, r), at(a - 9, r * .7)], fill=cols[(i + 1) % 3], outline=(255, 255, 255))
    return im
def bat():
    im, d = new()
    pts = [(2, 26), (20, 10), (40, 12), (62, 8), (54, 22), (56, 36), (46, 32), (40, 46), (32, 36), (22, 50), (16, 38), (4, 36)]
    d.polygon(pts, fill=(62, 52, 76), outline=(15, 10, 22))
    for p in ((62, 8), (56, 36), (40, 46), (22, 50)): d.line([(2, 27), (38, 13), p], fill=(20, 14, 30), width=2)
    d.polygon([(36, 13), (40, 4), (44, 13)], fill=(235, 225, 200))
    return im
def phoenix():
    im, d = new()
    for i, (a, r) in enumerate(((42, 52), (24, 62), (6, 60), (-12, 54), (-30, 48), (-48, 36))):
        blade(d, a, r, 9, (255, 70 + i * 8, 30), (150, 15, 10))
        blade(d, a, r * .72, 7, (255, 165, 30), (255, 110, 20))
        blade(d, a, r * .42, 6, (255, 240, 130), (255, 210, 60))
    return im
def moon():
    im, d = new()
    d.ellipse((2, 4, 60, 56), fill=(190, 210, 255), outline=(110, 130, 220), width=2)
    cut, c = new()
    c.ellipse((-4, -6, 48, 42), fill=(0, 0, 0, 255))
    im.paste((0, 0, 0, 0), (0, 0), cut)
    d.line([(2, 28), (14, 44)], fill=(190, 210, 255), width=5)
    for x, y in ((48, 14), (36, 26), (20, 18)):
        d.polygon([(x, y - 5), (x + 2, y - 1), (x + 5, y), (x + 2, y + 2), (x, y + 6), (x - 2, y + 2), (x - 5, y), (x - 2, y - 1)], fill=(255, 245, 170))
    return im
def stars():
    im, d = new()
    def star(x, y, r, c):
        d.polygon([(x + (r if i % 2 == 0 else r * .45) * math.sin(i * math.pi / 5),
                    y - (r if i % 2 == 0 else r * .45) * math.cos(i * math.pi / 5)) for i in range(10)], fill=c, outline=(150, 100, 20))
    for a, r in ((30, 50), (0, 50), (-32, 38)): d.line([(2, 28), at(a, r)], fill=(255, 225, 120), width=2)
    for x, y, r in ((14, 22, 8), (30, 16, 9), (49, 8, 10), (28, 30, 8), (51, 28, 10), (18, 40, 8), (36, 47, 9)):
        star(x, y, r, (255, 214, 60))
    return im
def lightning():
    im, d = new()
    for pts in ([(2, 28), (22, 10), (26, 18), (62, 2), (36, 24), (30, 19)], [(2, 29), (30, 26), (32, 33), (62, 28), (34, 40), (32, 34)],
                [(2, 31), (20, 36), (18, 42), (44, 56), (16, 48), (18, 42)]):
        d.polygon(pts, fill=(255, 240, 70), outline=(60, 120, 255))
    return im
def leaves():
    im, d = new()
    for i, (a, r) in enumerate(((36, 54), (12, 62), (-12, 56), (-36, 44))):
        blade(d, a, r, 14, ((90, 180, 60), (130, 205, 70))[i % 2], (35, 90, 30))
        d.line([(2, 28), at(a, r - 4)], fill=(215, 245, 150))
    for p in ((30, 20), (44, 38), (14, 34)):
        d.ellipse((p[0] - 3, p[1] - 3, p[0] + 3, p[1] + 3), fill=(255, 140, 180))
    return im
def bones():
    im, d = new()
    white, dark = (236, 232, 214), (120, 112, 96)
    def bone(a, b):
        d.line([a, b], fill=dark, width=5); d.line([a, b], fill=white, width=3)
        for x, y in (a, b): d.ellipse((x - 3, y - 3, x + 3, y + 3), fill=white, outline=dark)
    bone((3, 28), (26, 10))
    for end in ((61, 8), (58, 30), (46, 48), (26, 52)): bone((26, 10), end)
    return im
def neon():
    im, d = new()
    for i, (a, r) in enumerate(((34, 58), (12, 62), (-10, 56), (-32, 46))):
        c = ((0, 255, 230), (255, 40, 200))[i % 2]
        d.line([(2, 28), at(a + 7, r * .6), at(a, r), at(a - 7, r * .6), (2, 28)], fill=c, width=3, joint="curve")
    return im

NEW = {"fairy": fairy, "dragonfly": dragonfly, "mech": mech, "crystal": crystal, "bat": bat, "phoenix": phoenix,
       "moon": moon, "stars": stars, "lightning": lightning, "leaves": leaves, "bones": bones, "neon": neon}
for name, draw in NEW.items():
    draw().save(OUT / f"{name}.png", optimize=True)
