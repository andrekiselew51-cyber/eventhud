"""Ресурс-пак TopVisual PvP: свои рисунки предметов и низкий огонь. Картинки Mojang не используются."""
import io, json, random, sys, zipfile
from PIL import Image, ImageDraw

def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5)) + (255,)
MATS = {"wooden": ("#a8763c", "#d0a468"), "stone": ("#8a8a90", "#c0c0c8"), "copper": ("#c8704a", "#f0a882"),
        "iron": ("#c0c8d4", "#ffffff"), "golden": ("#e8b830", "#fff08a"), "diamond": ("#28c8d0", "#b0fff8"),
        "netherite": ("#4a3c48", "#c060e0")}
DARK, GRIP, GRIP2 = rgb("#141018"), rgb("#6a4424"), rgb("#3a2414")

def outline(im):
    out = im.copy()
    for x in range(16):
        for y in range(16):
            if im.getpixel((x, y))[3] == 0 and any(0 <= a < 16 and 0 <= b < 16 and im.getpixel((a, b))[3]
                    for a, b in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1))):
                out.putpixel((x, y), DARK)
    return out

def handle(px, length):
    for i in range(length):
        px(2 + i, 13 - i, GRIP if i % 2 else GRIP2)

def tool(kind, main, light):
    im = Image.new("RGBA", (16, 16))
    def px(x, y, c):
        if 0 <= x < 16 and 0 <= y < 16: im.putpixel((x, y), c)
    if kind == "sword":  # короткая рукоять, яркое лезвие с бликом
        handle(px, 3)
        for i in range(9):
            x, y = 5 + i, 10 - i
            px(x, y, light); px(x + 1, y, main); px(x, y - 1, main)
        for d in range(-2, 3):
            px(5 + d, 10 + d, main); px(4 + d, 10 + d, light)
        px(1, 14, main); px(14, 1, light)
    elif kind == "pickaxe":
        handle(px, 9)
        for x, y in ((4, 3), (5, 2), (6, 2), (7, 2), (8, 2), (9, 3), (10, 4), (11, 5), (12, 6), (13, 7), (13, 8), (13, 9), (12, 10)):
            px(x, y, main); px(x, y + 1, light)
    elif kind == "axe":
        handle(px, 10)
        ImageDraw.Draw(im).polygon([(7, 3), (10, 1), (14, 5), (12, 9), (10, 6), (9, 7)], fill=main)
        for x, y in ((11, 2), (12, 3), (13, 4), (14, 5)): px(x, y, light)
    else:
        handle(px, 8)
        ImageDraw.Draw(im).polygon([(9, 4), (12, 1), (14, 2), (14, 4), (11, 7)], fill=main)
        for x, y in ((12, 2), (13, 2), (11, 3)): px(x, y, light)
    return outline(im)

def art(rows, colors):
    im = Image.new("RGBA", (16, 16))
    for y, line in enumerate(rows):
        for x, ch in enumerate(line):
            if ch != ".": im.putpixel((x, y), rgb(colors[ch]))
    return outline(im)

APPLE = art(["................", "........g.......", ".......gg.......", ".......b........", "....aaabaaa.....", "...awwaaaaaa....",
             "..awwaaaaaaaa...", "..awaaaaaaaaa...", "..aaaaaaaaaad...", "..aaaaaaaaaad...", "..aaaaaaaaadd...", "...aaaaaaadd....",
             "....aaddadd.....", ".....dd..d......", "................", "................"],
            dict(a="#ffd028", w="#fff8c0", d="#c88a10", g="#50c040", b="#6a4424"))
TOTEM = art(["................", ".....aaaaaa.....", ".....aeaaea.....", ".....aeaaea.....", ".....aaddaa.....", "......aaaa......",
             "..aaaaaaaaaaaa..", "..adaarrrraada..", "....aaarraaa....", "......aaaa......", "......aaaa......", "......adda......",
             ".....aa..aa.....", ".....dd..dd.....", "................", "................"],
            dict(a="#ffd83c", d="#b8881c", e="#20c060", r="#e03040"))
PEARL = art(["................", "................", "................", ".....aaaaaa.....", "....awwaaaaa....", "...awwaccccaa...",
             "...awaccbbcca...", "...aaacbbbbca...", "...aaacbbbbca...", "...aaaccbbcca...", "....aaaccccaa...", "....daaaaaad....",
             ".....dddddd.....", "................", "................", "................"],
            dict(a="#12a894", w="#c8fff4", c="#0c6c60", b="#063830", d="#085048"))

def fire(colors, seed):
    """16 кадров невысокого пламени: не закрывает экран, когда горишь."""
    sheet = Image.new("RGBA", (16, 256))
    r = random.Random(seed)
    base = [r.randint(2, 5) for _ in range(16)]
    for f in range(16):
        for x in range(16):
            h = max(1, min(7, base[(x + f // 2) % 16] + r.choice((-1, 0, 0, 1, 2))))
            for k in range(h):
                sheet.putpixel((x, f * 16 + 15 - k), rgb(colors[min(2, k * 3 // h)]))
    return sheet

def files():
    out = {"pack.mcmeta": json.dumps({"pack": {"description": "TopVisual PvP: ясные предметы и низкий огонь",
                                               "min_format": 75, "max_format": 75}}, ensure_ascii=False)}
    for mat, (main, light) in MATS.items():
        for kind in ("sword", "pickaxe", "axe", "shovel"):
            out[f"assets/minecraft/textures/item/{mat}_{kind}.png"] = tool(kind, rgb(main), rgb(light))
    for name, im in (("golden_apple", APPLE), ("totem_of_undying", TOTEM), ("ender_pearl", PEARL)):
        out[f"assets/minecraft/textures/item/{name}.png"] = im
    for name, colors, seed in (("fire", ("#fff0a0", "#ffa020", "#e04010"), 1), ("soul_fire", ("#e0ffff", "#40e0e8", "#1878b0"), 2)):
        for n in (0, 1):
            out[f"assets/minecraft/textures/block/{name}_{n}.png"] = fire(colors, seed * 10 + n)
            out[f"assets/minecraft/textures/block/{name}_{n}.png.mcmeta"] = '{"animation":{}}'
    out["pack.png"] = tool("sword", rgb(MATS["diamond"][0]), rgb(MATS["diamond"][1])).resize((128, 128), Image.NEAREST)
    return out

if __name__ == "__main__":
    with zipfile.ZipFile(sys.argv[1], "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for name, data in files().items():
            if isinstance(data, Image.Image):
                b = io.BytesIO(); data.save(b, "PNG", optimize=True); data = b.getvalue()
            z.writestr(name, data)
