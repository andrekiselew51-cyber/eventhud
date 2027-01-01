package dev.eventhud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;

/** Выбор по картинкам: небо и косметика. Клик по плитке сразу применяет, колесо листает. */
class TileScreen extends Shell {
    private static final String[] PARTS = {"Крылья", "Шапки", "Маски", "Рюкзаки", "Очки", "Шарфы", "Хвосты"};
    private static final String[] KINDS = {"wings", "hat", "mask", "pack", "glasses", "scarf", "tail"};
    private static final String[] BASES = {"wings", "head", "head", "back", "head", "head", "side"};
    private static int part;
    private final boolean sky;
    private int scroll, rows, shown;

    TileScreen(boolean sky) {
        super(sky ? "Небо" : "Косметика", sky ? 2 : 3);
        this.sky = sky;
    }

    @Override
    void build() {}

    @Override
    void content(GuiGraphics g, int mx, int my) {
        btn(g, mx, my, left + wide - 62, top + 29, 54, 14, "‹ Назад", false, this::onClose);
        int y = top + HEAD;
        if (!sky) {
            int w = (wide - 16) / PARTS.length;
            for (int i = 0; i < PARTS.length; i++) {
                int n = i;
                btn(g, mx, my, left + 8 + i * w, y, w - 3, 14, PARTS[i], part == i, () -> { part = n; scroll = 0; });
            }
            y += 18;
        }
        int tw = sky ? 92 : 60, th = sky ? 68 : 86;
        int columns = Math.max(1, (wide - 12) / (tw + 4));
        int x0 = left + (wide - columns * (tw + 4) + 4) / 2;
        int count = sky ? Skins.SKY.length : names().length;
        shown = Math.max(1, (top + tall - 4 - y) / (th + 4));
        rows = (count + columns - 1) / columns;
        scroll = Math.max(0, Math.min(scroll, rows - shown));
        Config c = Config.INSTANCE;
        for (int i = scroll * columns; i < Math.min(count, (scroll + shown) * columns); i++) {
            int x = x0 + (i % columns) * (tw + 4), at = y + (i / columns - scroll) * (th + 4);
            boolean on = i == selected();
            boolean over = mx >= x && mx < x + tw && my >= at && my < at + th;
            Glass.pane(g, x, at, tw, th, 6, on ? 0x60000000 | soft : over ? 0x30FFFFFF : 0x1CFFFFFF);
            int n = i;
            if (sky) {
                drawSky(g, i, x + 3, at + 3, tw - 6, th - 18);
                txt(g, Skins.SKY[i], x + 5, at + th - 12, 0xFFFFFFFF, tw - 10);
                btn0(x, at, tw, th, () -> { c.sky = n; c.noSky = false; Config.save(); });
            } else {
                picture(g, "base_" + BASES[part], x + 2, at + 2);
                String id = ids()[i];
                if (id != null) picture(g, KINDS[part] + "_" + id, x + 2, at + 2);
                txt(g, names()[i], x + 4, at + th - 11, 0xFFFFFFFF, tw - 8);
                btn0(x, at, tw, th, () -> wear(n));
            }
        }
        if (rows > shown)
            txt(g, "колесо мыши — ещё", left + wide - 150, top + 33, 0xFF9AA0AD, 84);
    }

    private void picture(GuiGraphics g, String name, int x, int y) {
        g.blit(RenderPipelines.GUI_TEXTURED, GearLayer.picture(name), x, y, 0, 0, 56, 70, 96, 120, 96, 120);
    }

    // рисунок неба теми же цветами, которые мод ставит в игре; рисуем вчетверо мельче, чтобы не было квадратов
    private void drawSky(GuiGraphics g, int i, int x, int y, int w, int h) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(0.25f, 0.25f);
        int wide = w * 4, high = h * 4;
        g.fillGradient(0, 0, wide, high, 0xFF000000 | Skins.previewTop(i), 0xFF000000 | Skins.previewHorizon(i));
        boolean night = Skins.hasStars(i);
        if (night) {
            var random = new java.util.Random(i);
            for (int k = 0; k < 40; k++)
                disc(g, 3 + random.nextInt(wide - 6), 3 + random.nextInt(high - 60), k % 8 == 0 ? 2 : 1, 0xE0FFFFFF);
        }
        int light = night ? 0xE8F0FF : 0xFFF2B0, sx = wide - 54, sy = 46;
        for (int r = 34; r > 17; r -= 4) disc(g, sx, sy, r, 0x14000000 | light); // мягкое свечение
        disc(g, sx, sy, 17, 0xFF000000 | light);
        for (int px = 0; px < wide; px++) { // два плавных холма
            int far = 40 + (int) (12 * Math.sin(px / 47.0 + 2));
            int near = 26 + (int) (9 * Math.sin(px / 31.0));
            g.fill(px, high - far, px + 1, high, 0x80152018);
            g.fill(px, high - near, px + 1, high, 0xFF152018);
        }
        g.pose().popMatrix();
    }

    private static void disc(GuiGraphics g, int x, int y, int r, int color) {
        for (int row = -r; row <= r; row++) {
            int half = (int) Math.round(Math.sqrt(r * r - row * row));
            g.fill(x - half, y + row, x + half + 1, y + row + 1, color);
        }
    }

    private String[] names() {
        String[][] all = {Skins.WINGS, GearLayer.HATS, GearLayer.MASKS, GearLayer.PACKS,
                GearLayer.GLASSES, GearLayer.SCARVES, GearLayer.TAILS};
        if (part != 0) return all[part];
        String[] wings = new String[Skins.WINGS.length + 1];
        wings[0] = "нет";
        System.arraycopy(Skins.WINGS, 0, wings, 1, Skins.WINGS.length);
        return wings;
    }

    private String[] ids() {
        String[][] all = {null, GearLayer.HAT_ID, GearLayer.MASK_ID, GearLayer.PACK_ID,
                GearLayer.GLASSES_ID, GearLayer.SCARF_ID, GearLayer.TAIL_ID};
        if (part != 0) return all[part];
        String[] wings = new String[WingsLayer.FILES.length + 1];
        System.arraycopy(WingsLayer.FILES, 0, wings, 1, WingsLayer.FILES.length);
        return wings;
    }

    private int selected() {
        Config c = Config.INSTANCE;
        if (sky) return c.noSky ? -1 : Skins.skyIndex();
        int[] worn = {c.wings ? Math.floorMod(c.wingStyle, Skins.WINGS.length) + 1 : 0, c.hat, c.mask, c.backpack,
                c.glasses, c.scarf, c.tail};
        return Math.floorMod(worn[part], names().length);
    }

    private void wear(int i) {
        Config c = Config.INSTANCE;
        switch (part) {
            case 0 -> { c.wings = i > 0; if (i > 0) c.wingStyle = i - 1; }
            case 1 -> c.hat = i;
            case 2 -> c.mask = i;
            case 3 -> c.backpack = i;
            case 4 -> c.glasses = i;
            case 5 -> c.scarf = i;
            default -> c.tail = i;
        }
        Config.save();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        scroll = Math.max(0, Math.min(rows - shown, scroll - (int) Math.signum(sy)));
        return true;
    }
}
