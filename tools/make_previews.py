"""Рисует картинки косметики на персонаже (по той же геометрии, что GearLayer/WingsLayer)."""
import math, sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/eventhud/textures"
OUT = ROOT / "preview"

def solid(c): return np.array([[list(c) + [255]]], np.uint8)
def tex(path): return np.array(Image.open(ROOT / path).convert("RGBA"))
def quad(t, p0, p1):  # стоячий прямоугольник, как quad() в GearLayer
    (x0, y0, z0), (x1, y1, z1) = p0, p1
    return (t, [(x0, y0, z0), (x0, y1, z0), (x1, y1, z1), (x1, y0, z1)])
def flat(t, x0, y, z0, x1, z1): return (t, [(x0, y, z0), (x0, y, z1), (x1, y, z1), (x1, y, z0)])
def box(t, x0, y0, z0, x1, y1, z1):
    return [quad(t, (x0, y0, z0), (x1, y1, z0)), quad(t, (x0, y0, z1), (x1, y1, z1)),
            quad(t, (x0, y0, z0), (x0, y1, z1)), quad(t, (x1, y0, z0), (x1, y1, z1)),
            flat(t, x0, y0, z0, x1, z1), flat(t, x0, y1, z0, x1, z1)]
def cube(t, x, y, z, r): return box(t, x - r, y - r, z - r, x + r, y + r, z + r)

def body():
    skin, hair, shirt, pants, shoe = map(solid, [(224, 172, 134), (92, 60, 40), (63, 150, 160), (58, 66, 104), (45, 45, 52)])
    f = box(skin, -.25, -.5, -.25, .25, 0, .25)
    f += box(hair, -.256, -.506, -.256, .256, -.38, .256)
    f += box(hair, -.256, -.38, -.1, .256, -.14, .256)
    for s in (-1, 1):
        f += [quad(solid((250, 250, 250)), (s * .17, -.27, -.252), (s * .06, -.21, -.252)),
              quad(solid((50, 80, 160)), (s * .11, -.27, -.254), (s * .06, -.21, -.254))]
        f += box(shirt, s * .25, 0, -.125, s * .5, .3, .125) + box(skin, s * .25, .3, -.125, s * .5, .75, .125)
        f += box(pants, s * .003, .75, -.125, s * .25, 1.32, .125) + box(shoe, s * .003, 1.32, -.126, s * .25, 1.5, .126)
    f += [quad(solid((150, 90, 70)), (-.07, -.11, -.253), (.07, -.07, -.253))]
    return f + box(shirt, -.25, 0, -.125, .25, .75, .125)

def mask(i): return [quad(tex(f"cosmetic/mask_{i}.png"), (-.29, -.53, -.3), (.29, .05, -.3))]
def hat(i):
    t = tex(f"cosmetic/hat_{i}.png")
    if i == "crown":
        a, top, low = .27, -.74, -.48
        return [quad(t, (-a, top, -a), (a, low, -a)), quad(t, (-a, top, a), (a, low, a)),
                quad(t, (-a, top, -a), (-a, low, a)), quad(t, (a, top, -a), (a, low, a))]
    if i == "tophat": return box(t, -.34, -.58, -.34, .34, -.53, .34) + box(t, -.2, -.95, -.2, .2, -.58, .2)
    if i == "cap": return box(t, -.28, -.66, -.28, .28, -.52, .28) + box(t, -.2, -.56, -.46, .2, -.53, -.28)
    if i == "wizard":
        return (box(t, -.4, -.58, -.4, .4, -.53, .4) + box(t, -.24, -.78, -.24, .24, -.58, .24)
                + box(t, -.14, -.98, -.12, .14, -.78, .16) + box(t, -.06, -1.14, .02, .06, -.98, .14))
    if i == "horns":
        return [q for s in (-1, 1) for q in cube(t, s * .17, -.58, 0, .07) + cube(t, s * .23, -.68, 0, .05) + cube(t, s * .26, -.76, 0, .03)]
    if i == "ears": return [quad(t, (-.3, -.76, 0), (-.06, -.5, 0)), quad(t, (.06, -.76, 0), (.3, -.5, 0))]
    return (box(t, -.29, -.62, -.29, .29, -.5, .29) + box(t, -.2, -.76, -.18, .2, -.62, .22)
            + box(t, -.11, -.88, 0, .11, -.76, .26) + cube(tex("cosmetic/hat_white.png"), 0, -.9, .28, .07))
def pack(i):
    t = tex(f"cosmetic/pack_{i}.png")
    return box(t, -.22, .08, .14, .22, .62, .34) + box(t, -.15, .36, .34, .15, .58, .41) + box(t, -.19, -.02, .16, .19, .08, .3)
def cape(i): return [quad(tex(f"cosmetic/cape_{i}.png"), (-.27, 0, .135), (.27, .95, .135 + .14))]
def pet(i):
    return (cube(tex(f"cosmetic/pet_{i}_side.png"), .7, -.3, 0, .13)
            + [quad(tex(f"cosmetic/pet_{i}.png"), (.57, -.43, -.132), (.83, -.17, -.132))])
def glasses(i): return [quad(tex(f"cosmetic/glasses_{i}.png"), (-.29, -.33, -.31), (.29, -.15, -.31))]
def scarf(i):
    t = tex(f"cosmetic/scarf_{i}.png")
    return box(t, -.27, -.03, -.155, .27, .09, .155) + box(t, .05, .09, -.165, .17, .42, -.135)
def tail(i):
    t, tip = tex(f"cosmetic/tail_{i}.png"), tex(f"cosmetic/tail_{i}_tip.png")
    if i == "bunny": return cube(t, 0, .68, .21, .09)
    out, parts = [], [(.68, .18, .07), (.76, .30, .09), (.80, .44, .11), (.78, .59, .115), (.70, .72, .10), (.58, .81, .07)]
    for n, (y, z, r) in enumerate(parts):
        out += cube(tip if n == 5 else t, 0, y, z, r * (.6 if i == "cat" else 1))
        if i == "dragon" and 0 < n < 5: out += cube(tip, 0, y - r - .025, z, .025)
    return out
def wings(i):
    t, out, flap = tex(f"wings/{i}.png"), [], .45
    for s in (-1, 1):
        def p(x, y): return (s * .08 + x * math.cos(-s * flap), .2 + y, .15 - x * math.sin(-s * flap))
        out.append((t, [p(0, -.45), p(0, .75), p(s * 1.2, .75), p(s * 1.2, -.45)]))
    return out

def render(faces, yaw, view, size, ss=2):
    """view = (cx, cy, высота кадра в блоках). Ортографическая камера с z-буфером."""
    W, H = size[0] * ss, size[1] * ss
    img, depth = np.zeros((H, W, 4), np.uint8), np.full((H, W), 1e9)
    a, p = math.radians(yaw), math.radians(14)
    rot = np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]])
    cam = np.array([[1, 0, 0], [0, math.cos(p), -math.sin(p)], [0, math.sin(p), math.cos(p)]])
    cx, cy, high = view
    k = H / high
    for t, pts in faces:
        q = np.array(pts, float) @ rot.T @ cam.T
        scr = np.c_[(q[:, 0] - cx) * k + W / 2, (q[:, 1] - cy) * k + H / 2]
        n = np.cross(q[1] - q[0], q[3] - q[0]); n /= np.linalg.norm(n) or 1
        light = .6 + .4 * abs(n @ np.array([.25, -.5, -.83]))
        uv = np.array([(0, 0), (0, 1), (1, 1), (1, 0)], float)
        for ids in ((0, 1, 2), (0, 2, 3)):
            v = scr[list(ids)]
            m = np.array([v[1] - v[0], v[2] - v[0]]).T
            if abs(np.linalg.det(m)) < 1e-6: continue
            lo = np.maximum(np.floor(v.min(0)).astype(int), 0)
            hi = np.minimum(np.ceil(v.max(0)).astype(int) + 1, [W, H])
            if (hi <= lo).any(): continue
            xs, ys = np.meshgrid(np.arange(lo[0], hi[0]) + .5, np.arange(lo[1], hi[1]) + .5)
            b = np.stack([xs - v[0, 0], ys - v[0, 1]], -1) @ np.linalg.inv(m).T
            b1, b2 = b[..., 0], b[..., 1]
            inside = (b1 >= -1e-6) & (b2 >= -1e-6) & (b1 + b2 <= 1 + 1e-6)
            d = q[ids[0], 2] + b1 * (q[ids[1], 2] - q[ids[0], 2]) + b2 * (q[ids[2], 2] - q[ids[0], 2])
            st = uv[ids[0]] + b1[..., None] * (uv[ids[1]] - uv[ids[0]]) + b2[..., None] * (uv[ids[2]] - uv[ids[0]])
            th, tw = t.shape[:2]
            px = t[np.clip((st[..., 1] * th).astype(int), 0, th - 1), np.clip((st[..., 0] * tw).astype(int), 0, tw - 1)]
            sl = (slice(lo[1], hi[1]), slice(lo[0], hi[0]))
            put = inside & (px[..., 3] > 127) & (d < depth[sl])
            col = px.copy(); col[..., :3] = (col[..., :3] * light).astype(np.uint8); col[..., 3] = 255
            img[sl][put] = col[put]; depth[sl][put] = d[put]
    out = Image.fromarray(img)
    return out if ss == 1 else out.resize(size, Image.LANCZOS)

FRONT, BACK = -28, 208
HEAD, PET, FULL, WING = (0, -.34, 1.75), (.2, .0, 2.3), (0, .28, 2.45), (0, .25, 3.6)
# вид: (заголовок, функция, поворот, кадр, [(id, название)])
def pairs(ids, names): return list(zip(ids.split(), names.split()))
SETS = {
    "mask": ("Маски", mask, FRONT, HEAD, pairs("fox panda robot ninja cat visor skull oni", "лиса панда робот ниндзя кот визор череп демон")),
    "hat": ("Шапки", hat, FRONT, HEAD, pairs("crown tophat cap wizard horns ears santa", "корона цилиндр кепка колдун рога ушки новогодняя")),
    "pack": ("Рюкзаки", pack, BACK, FULL, pairs("leather tourist school pink black neon gold galaxy", "кожаный походный школьный розовый чёрный неон золотой космос")),
    "cape": ("Плащи", cape, BACK, FULL, pairs("red stars forest royal neon sunset rainbow night", "алый звёздный лесной королевский неон закат радуга ночь")),
    "pet": ("Питомцы", pet, FRONT, PET, pairs("slime ghost bee cat bot", "слизень призрак пчёлка котик робот")),
    "glasses": ("Очки", glasses, FRONT, HEAD, pairs("black sun pink gold neon shade", "чёрные тёмные розовые золотые неон закат")),
    "scarf": ("Шарфы", scarf, FRONT, HEAD, pairs("red blue green rainbow candy black", "алый синий зелёный радуга леденец чёрный")),
    "tail": ("Хвосты", tail, 105, (.2, .28, 2.45), pairs("fox cat wolf dragon bunny", "лиса кот волк дракон кролик")),
    "wings": ("Крылья", wings, BACK, WING, pairs("angel demon butterfly flame ice rainbow shadow gold emerald sakura galaxy toxic fairy dragonfly mech crystal bat phoenix moon stars lightning leaves bones neon",
              "ангел демон бабочка пламя лёд радуга тень золото изумруд сакура галактика токсик фея стрекоза механика кристалл нетопырь феникс луна звёзды молния листья кости неон")),
}

def small(faces, yaw, view, path, plain=None):
    """Для мода: без сглаживания (ровные цвета сжимаются лучше), а персонаж хранится один раз."""
    a = np.array(render(faces, yaw, view, (192, 240), ss=1))
    if plain is not None:
        a[(a == np.array(render(plain, yaw, view, (192, 240), ss=1))).all(-1)] = 0
    Image.fromarray(a).save(path, optimize=True)

BASES = {"mask": "head", "hat": "head", "pack": "back", "cape": "back", "pet": "pet", "wings": "wings",
         "glasses": "head", "scarf": "head", "tail": "side"}

def font(n): return ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", n)

def main(sheets):
    OUT.mkdir(exist_ok=True)
    base = body()
    for kind, (title, make, yaw, view, items) in SETS.items():
        cards = []
        small(base, yaw, view, OUT / f"base_{BASES[kind]}.png")
        for i, name in items:
            im = render(base + make(i), yaw, view, (288, 360))
            small(base + make(i), yaw, view, OUT / f"{kind}_{i}.png", base)
            cards.append((name, im))
        cols = 3 if len(cards) <= 9 else 4
        cw, ch, gap = 300, 420, 16
        rows = math.ceil(len(cards) / cols)
        s = Image.new("RGB", (cols * cw + (cols + 1) * gap, 110 + rows * (ch + gap) + 50), (17, 29, 48))
        d = ImageDraw.Draw(s)
        d.text((s.width // 2, 55), title, font=font(56), fill=(148, 224, 255), anchor="mm")
        for n, (name, im) in enumerate(cards):
            row = n // cols
            inrow = min(cols, len(cards) - row * cols)
            x = (s.width - inrow * cw - (inrow - 1) * gap) // 2 + (n % cols) * (cw + gap)
            y = 110 + row * (ch + gap)
            d.rounded_rectangle((x, y, x + cw, y + ch), 18, fill=(38, 64, 104))
            s.paste(im, (x + 6, y + 6), im)
            d.text((x + cw // 2, y + 392), name, font=font(34), fill=(255, 255, 255), anchor="mm")
        d.text((s.width // 2, s.height - 30), "TopVisual. Рисунок по коду мода, не скриншот из игры",
               font=font(20), fill=(169, 193, 222), anchor="mm")
        s.save(Path(sheets) / f"TopVisual {title}.png")

main(sys.argv[1])
