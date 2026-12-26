"""Новые маски, шапки (пишет HatData.java) и 3D-мечи с лопатами с рисунками."""
import json
from pathlib import Path
from PIL import Image, ImageDraw
ROOT = Path(__file__).resolve().parent.parent
A = ROOT / "src/main/resources/assets/eventhud"
COS = A / "textures/cosmetic"

C = dict(white="#f4f4f4", black="#1a1a20", red="#d02830", dred="#8c1420", orange="#f08020", yellow="#ffd83c",
         gold="#e0a820", green="#3ca048", dgreen="#20682c", lime="#a0e040", cyan="#40e0e8", ice="#bfeaff",
         blue="#3070d8", navy="#1c2860", purple="#8040c0", pink="#ff80b0", brown="#8a5a30", dbrown="#5a3820",
         tan="#d8b880", gray="#9098a8", dgray="#505868", silver="#d0d8e4", skin="#f0c8a0")
NAMES = list(C)

# ---------- маски: рисунок 16x16 ----------
def mask(name, face, draw):
    im = Image.new("RGBA", (16, 16)); d = ImageDraw.Draw(im)
    if face: d.polygon([(3, 2), (12, 2), (14, 4), (14, 12), (12, 14), (3, 14), (1, 12), (1, 4)], fill=C[face])
    draw(d, lambda box, c: d.rectangle(box, fill=C[c]))
    im.save(COS / f"mask_{name}.png")

def eyes(r, c="black", y=6):
    r((3, y, 5, y + 1), c); r((10, y, 12, y + 1), c)
def tiger(d, r):
    eyes(r, "black"); r((5, 10, 10, 13), "white"); r((7, 10, 8, 11), "black")
    for b in ((7, 2, 8, 4), (4, 2, 4, 3), (11, 2, 11, 3), (1, 7, 2, 7), (13, 7, 14, 7), (1, 10, 3, 10), (12, 10, 14, 10)): r(b, "black")
    r((1, 0, 3, 2), "orange"); r((12, 0, 14, 2), "orange")
def wolf(d, r):
    r((1, 0, 3, 3), "dgray"); r((12, 0, 14, 3), "dgray"); eyes(r, "yellow"); r((4, 9, 11, 14), "silver"); r((6, 9, 9, 10), "black"); r((7, 12, 8, 12), "black")
def frog(d, r):
    for x in (1, 10): r((x, 0, x + 4, 4), "lime"); r((x + 1, 1, x + 3, 3), "white"); r((x + 2, 2, x + 2, 3), "black")
    r((3, 10, 12, 10), "dgreen"); r((3, 8, 4, 8), "pink"); r((11, 8, 12, 8), "pink")
def penguin(d, r):
    r((3, 4, 6, 9), "white"); r((9, 4, 12, 9), "white"); r((4, 9, 11, 13), "white"); eyes(r, "black"); r((6, 9, 9, 10), "orange"); r((7, 11, 8, 11), "orange")
def clown(d, r):
    r((0, 1, 2, 6), "red"); r((13, 1, 15, 6), "red"); eyes(r, "blue"); r((3, 4, 5, 4), "black"); r((10, 4, 12, 4), "black")
    r((7, 8, 8, 9), "red"); r((4, 11, 11, 12), "red"); r((5, 11, 10, 11), "dred")
def alien(d, r):
    d.polygon([(2, 4), (7, 7), (6, 10), (3, 9)], fill=C["black"]); d.polygon([(13, 4), (8, 7), (9, 10), (12, 9)], fill=C["black"]); r((6, 12, 9, 12), "dgreen")
def pumpkin(d, r):
    r((7, 0, 8, 2), "dgreen")
    for x in (5, 10): r((x, 3, x, 13), "gold")
    d.polygon([(3, 8), (5, 5), (6, 8)], fill=C["black"]); d.polygon([(9, 8), (11, 5), (12, 8)], fill=C["black"])
    r((3, 10, 12, 11), "black"); r((5, 12, 10, 12), "black"); r((6, 10, 6, 10), "orange"); r((9, 11, 9, 11), "orange")
def bear(d, r):
    r((0, 0, 3, 3), "brown"); r((12, 0, 15, 3), "brown"); eyes(r); r((5, 9, 10, 13), "tan"); r((7, 9, 8, 10), "black"); r((7, 12, 8, 12), "black")
def owl(d, r):
    for x in (2, 9): d.ellipse((x, 4, x + 4, 8), fill=C["yellow"]); r((x + 2, 6, x + 2, 6), "black")
    d.polygon([(7, 8), (8, 8), (7, 11), (8, 11)], fill=C["orange"]); r((7, 8, 8, 10), "orange"); r((1, 1, 3, 3), "dbrown"); r((12, 1, 14, 3), "dbrown")
def gasmask(d, r):
    for x in (2, 9): d.ellipse((x, 4, x + 4, 8), fill=C["cyan"], outline=C["black"])
    d.ellipse((5, 9, 10, 14), fill=C["black"]); r((6, 11, 9, 11), "gray"); r((6, 13, 9, 13), "gray")
def mummy(d, r):
    for y in (3, 6, 9, 12): d.line((1, y + 1, 14, y - 1), fill=C["tan"])
    r((3, 6, 12, 7), "black"); r((4, 6, 5, 7), "cyan"); r((10, 6, 11, 7), "cyan")
MASKS = [("tiger", "тигр", "orange", tiger), ("wolfm", "волк", "gray", wolf), ("frog", "лягушка", "green", frog),
         ("penguin", "пингвин", "black", penguin), ("clown", "клоун", "white", clown), ("alien", "пришелец", "lime", alien),
         ("pumpkin", "тыква", "orange", pumpkin), ("bear", "медведь", "brown", bear), ("owl", "сова", "brown", owl),
         ("gas", "противогаз", "dgray", gasmask), ("mummy", "мумия", "white", mummy)]

# ---------- шапки: коробки (x0,y0,z0,x1,y1,z1,цвет); верх головы y=-0.5, вверх это минус, лицо смотрит в -z ----------
def b(cx, y0, y1, w, c, cz=0.0, d=None):
    d = w if d is None else d
    return (cx - w, y1 if y1 < y0 else y0, cz - d, cx + w, y0 if y1 < y0 else y1, cz + d, c)
HATS = [
 ("pirate", "пиратская", [b(0, -.56, -.50, .34, "black"), b(0, -.74, -.56, .26, "black", d=.2), b(0, -.82, -.74, .14, "black", d=.14),
                          b(0, -.72, -.62, .07, "white", -.21, .01), b(0, -.56, -.53, .35, "gold", -.345, .01)]),
 ("cowboy", "ковбойская", [b(0, -.56, -.51, .46, "brown", d=.4), b(0, -.80, -.56, .22, "brown"), b(0, -.63, -.58, .225, "dbrown"),
                           b(-.43, -.62, -.56, .04, "brown", d=.4), b(.43, -.62, -.56, .04, "brown", d=.4)]),
 ("chef", "повар", [b(0, -.68, -.50, .26, "white"), b(0, -.96, -.68, .22, "white"), b(0, -1.06, -.92, .31, "white")]),
 ("flowers", "венок", [b(0, -.56, -.50, .28, "dgreen")] + [b(x, -.64, -.54, .05, c, z) for x, z, c in
     ((-.2, -.27, "pink"), (0, -.29, "yellow"), (.2, -.27, "white"), (-.28, 0, "cyan"), (.28, 0, "red"), (-.2, .27, "yellow"), (.2, .27, "pink"), (0, .29, "white"))]),
 ("phones", "наушники", [b(0, -.60, -.54, .29, "dgray", d=.06)] + [q for s in (-1, 1) for q in
     (b(s * .29, -.57, -.3, .03, "dgray", d=.05), b(s * .31, -.36, -.10, .05, "red", d=.12))]),
 ("propeller", "пропеллер", [b(0, -.64, -.50, .27, "blue"), b(0, -.72, -.64, .18, "red"), b(0, -.82, -.72, .03, "gray"),
                             b(-.17, -.86, -.82, .16, "yellow", d=.05), b(.17, -.86, -.82, .16, "green", d=.05)]),
 ("knight", "рыцарь", [b(0, -.62, -.50, .29, "silver"), b(0, -.50, -.34, .29, "gray", .02, .27), b(0, -.50, -.40, .30, "silver", -.29, .01),
                       b(0, -.22, -.04, .29, "gray", -.28, .012), b(0, -.82, -.62, .04, "red", d=.2), b(0, -.90, -.82, .04, "red", .1, .14)]),
 ("mushroom", "гриб", [b(0, -.68, -.50, .42, "red"), b(0, -.82, -.68, .30, "red"), b(0, -.90, -.82, .16, "red"),
     b(-.2, -.83, -.70, .06, "white", -.27, .05), b(.22, -.66, -.56, .07, "white", -.43, .01), b(-.25, -.64, -.54, .06, "white", -.43, .01), b(.05, -.93, -.89, .07, "white")]),
 ("bunny", "зайчик", [q for s in (-1, 1) for q in (b(s * .13, -1.0, -.50, .07, "white", d=.04), b(s * .13, -.92, -.56, .035, "pink", -.045, .008))]),
 ("icecrown", "ледяная", [b(0, -.60, -.50, .28, "ice")] + [b(x, -.60 - h, -.60, .045, "cyan", z) for x, z, h in
     ((-.23, -.23, .12), (0, -.24, .26), (.23, -.23, .12), (-.23, .23, .16), (.23, .23, .16), (0, .24, .1))]),
 ("panama", "панамка", [b(0, -.56, -.48, .34, "tan"), b(0, -.72, -.56, .25, "tan"), b(0, -.62, -.57, .255, "green")]),
 ("beanie", "бини", [b(0, -.62, -.42, .27, "navy"), b(0, -.74, -.62, .23, "blue"), b(0, -.80, -.74, .15, "blue"), b(0, -.90, -.80, .07, "white")]),
]

def make_hats():
    for n, c in C.items():
        Image.new("RGBA", (4, 4), c).save(COS / f"c_{n}.png")
    rows = []
    for _, _, boxes in HATS:
        rows.append("        {" + ", ".join("{%sf, %sf, %sf, %sf, %sf, %sf, %d}" % (*[round(v, 3) for v in q[:6]], NAMES.index(q[6])) for q in boxes) + "}")
    used = ", ".join(f'"{n}"' for n in NAMES)
    (ROOT / "src/main/java/dev/eventhud/HatData.java").write_text(
        "package dev.eventhud;\n\n// Создано tools/make_new_cosmetics.py, руками не править.\nclass HatData {\n"
        f"    static final String[] COLORS = {{{used}}};\n"
        "    // коробка: x0, y0, z0, x1, y1, z1, номер цвета\n    static final float[][][] BOXES = {\n" + ",\n".join(rows) + "\n    };\n}\n", "utf-8")

# ---------- 3D мечи и лопаты с рисунками ----------
PIC = {
 "flame": ["..a..", "..a..", ".aa..", ".aba.", "aabaa", "abbba", ".aba."],
 "snow":  ["a.a.a", ".aaa.", "aabaa", ".aaa.", "a.a.a", ".....", "..a..", ".....", ".a.a.", "..b..", ".a.a."],
 "bolt":  ["...aa", "..aa.", ".aa..", "aaaa.", "..aa.", ".aa..", "aa..."],
 "heart": [".a.a.", "ababa", "abbba", ".aba.", "..a..", "....."],
 "star":  ["..a..", "..a..", "aabaa", ".aaa.", ".a.a.", ".....", "....b", ".b..."],
 "rune":  ["aaaa.", "a..a.", "aaaa.", "a.a..", "a..a.", ".....", ".aaa.", "..a..", ".aaa.", "....."],
 "skull": [".aaa.", "aaaaa", "ababa", "aaaaa", ".aaa.", ".a.a.", ".....", "a...a", ".a.a.", "..a..", ".a.a.", "a...a"],
 "scale": [".a.a.", "a.a.a", ".a.a.", "a.a.a", "..b..", ".....", ".a.a.", "a.a.a"],
 "candy": ["aa...", ".aa..", "..aa.", "...aa", "....a", "b....", "bb..."],
 "vine":  [".a...", "..a..", "..ab.", "..bcb", "..ab.", ".a...", "ba...", "cba..", "ba...", ".a..."],
}
# id, название, цвет лезвия, цвет кромки, гарда, цвета рисунка a b c
SWORDS = [("dragon", "дракон", "dgreen", "lime", "gold", "scale", ("lime", "yellow", "yellow")),
          ("flame", "пламя", "black", "dred", "orange", "flame", ("orange", "yellow", "red")),
          ("frost", "мороз", "blue", "ice", "silver", "snow", ("white", "ice", "cyan")),
          ("bolt", "молния", "navy", "blue", "yellow", "bolt", ("yellow", "white", "cyan")),
          ("love", "сердца", "pink", "white", "red", "heart", ("red", "white", "dred")),
          ("stars", "звёзды", "navy", "purple", "gold", "star", ("yellow", "white", "pink")),
          ("runes", "руны", "black", "dgray", "purple", "rune", ("cyan", "white", "cyan")),
          ("skull", "череп", "dgray", "black", "dred", "skull", ("white", "red", "white")),
          ("candy", "карамель", "white", "pink", "red", "candy", ("red", "green", "red")),
          ("bloom", "цветы", "brown", "tan", "green", "vine", ("green", "pink", "yellow"))]
SHOVEL_IDS = ["flame", "frost", "love", "stars", "skull", "runes", "bolt", "bloom"]

def element(x0, y0, z0, x1, y1, z1, color, flat=False):
    i = NAMES.index(color); face = {"uv": [(i + .2) / 2, 0, (i + .8) / 2, 16], "texture": "#p"}
    sides = ("north", "south") if flat else ("north", "south", "east", "west", "up", "down")
    return {"from": [x0, y0, z0], "to": [x1, y1, z1], "rotation": {"origin": [8, 8, 8], "axis": "z", "angle": -45},
            "faces": {s: face for s in sides}}

def picture(grid, colors, x, top, cell, z0, z1):
    out = []
    for row, line in enumerate(grid):
        col = 0
        while col < len(line):
            ch, end = line[col], col + 1
            while end < len(line) and line[end] == ch: end += 1
            if ch != ".":
                out.append(element(x + col * cell, top - (row + 1) * cell, z0, x + end * cell, top - row * cell, z1,
                                   colors["abc".index(ch)], True))
            col = end
    return out

def sword(blade, edge, guard, pic, colors):
    e = [element(7, -3, 7.2, 9, -1.8, 8.8, guard), element(7.3, -1.8, 7.4, 8.7, 3.6, 8.6, "dbrown"),
         element(7.25, -.2, 7.35, 8.75, .6, 8.65, "black"), element(7.25, 1.8, 7.35, 8.75, 2.6, 8.65, "black"),
         element(5, 3.6, 7, 11, 5, 9, guard), element(4.4, 4.4, 7.3, 5.4, 5.8, 8.7, guard), element(10.6, 4.4, 7.3, 11.6, 5.8, 8.7, guard),
         element(6.5, 5, 7.6, 9.5, 17, 8.4, blade), element(6, 5, 7.7, 6.5, 16.5, 8.3, edge), element(9.5, 5, 7.7, 10, 16.5, 8.3, edge),
         element(7, 17, 7.6, 9, 18.2, 8.4, blade), element(7.5, 18.2, 7.7, 8.5, 19.4, 8.3, edge)]
    rows = PIC[pic]; need = int(11.6 / .6)
    grid = [rows[i % len(rows)] for i in range(need)]
    return e + picture(grid, colors, 6.5, 16.8, .6, 7.45, 8.55)

def shovel(blade, edge, guard, pic, colors):
    e = [element(7.2, -3, 7.2, 8.8, -1.8, 8.8, guard), element(7.4, -1.8, 7.4, 8.6, 10, 8.6, "brown"),
         element(7, 10, 7.1, 9, 11.4, 8.9, guard), element(4.6, 11.4, 7.5, 11.4, 17.4, 8.5, blade),
         element(4, 11.4, 7.6, 4.6, 17, 8.4, edge), element(11.4, 11.4, 7.6, 12, 17, 8.4, edge),
         element(5.4, 17.4, 7.6, 10.6, 18.6, 8.4, edge)]
    return e + picture(PIC[pic][:7], colors, 5, 17, .8 if len(PIC[pic][0]) == 5 else .6, 7.35, 8.65)

def make_models():
    im = Image.new("RGBA", (32, 32)); d = ImageDraw.Draw(im)
    for i, n in enumerate(NAMES): d.rectangle((i, 0, i, 31), fill=C[n])
    im.save(A / "textures/item/palette_art.png")
    for kind, make, ids in (("sword", sword, [s[0] for s in SWORDS]), ("shovel", shovel, SHOVEL_IDS)):
        for s in SWORDS:
            if s[0] not in ids: continue
            name = f"{kind}_art_{s[0]}"
            model = {"parent": "minecraft:item/handheld", "textures": {"p": "eventhud:item/palette_art", "particle": "eventhud:item/palette_art"},
                     "elements": make(*s[2:])}
            (A / f"models/item/{name}.json").write_text(json.dumps(model, separators=(",", ":")))
            (A / f"items/{name}.json").write_text(json.dumps({"model": {"type": "minecraft:model", "model": f"eventhud:item/{name}"}}, separators=(",", ":")))

if __name__ == "__main__":
    for n, _, face, draw in MASKS: mask(n, face, draw)
    make_hats(); make_models()
