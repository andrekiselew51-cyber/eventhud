package dev.eventhud;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Стиль «жидкое стекло»: прозрачные скруглённые пластины с бликом и светлой кромкой. */
class Glass {
    /** Тёмный режим меню (в стиле современных читов): без стекла, плотные тёмные плиты и тонкая кромка. */
    static boolean dark;
    /** 0 — оранжевая тёмная тема, 1 — болотная. */
    static int palette;

    private static int darkFill(int w, int fill) {
        if (w > 300) return palette == 1 ? 0xFF0C120C : 0xFF0E0E12;
        float a = (fill >>> 24) / 255f * 0.6f;
        int base = palette == 1 ? 0x151D14 : 0x16161C, rgb = fill & 0xFFFFFF, out = 0xFF000000;
        for (int sh = 16; sh >= 0; sh -= 8) {
            int b = (base >> sh) & 255, c = (rgb >> sh) & 255;
            out |= (int) (b + (c - b) * a) << sh;
        }
        return out;
    }
    /** Насколько строка отступает от края из-за скругления. */
    private static int inset(int row, int h, int r) {
        int d = Math.min(row, h - 1 - row);
        if (d >= r) return 0;
        double a = r - d - 0.5;
        return (int) Math.round(r - Math.sqrt(r * r - a * a));
    }

    static void round(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < r; i++) {
            int in = inset(i, h, r);
            g.fill(x + in, y + i, x + w - in, y + i + 1, color);
            g.fill(x + in, y + h - 1 - i, x + w - in, y + h - i, color);
        }
        g.fill(x, y + r, x + w, y + h - r, color);
    }

    /** Пластина: заливка, отблеск сверху и тонкая кромка, яркая сверху и бледная снизу. */
    static void pane(GuiGraphics g, int x, int y, int w, int h, int r, int fill) {
        r = Math.min(r, Math.min(w, h) / 2);
        if (dark) {
            round(g, x - 1, y - 1, w + 2, h + 2, r + 1, palette == 1 ? 0xFF2B3D27 : 0xFF26262E);
            round(g, x, y, w, h, r, darkFill(w, fill));
            return;
        }
        round(g, x, y, w, h, r, fill);
        g.fillGradient(x + r, y + 1, x + w - r, y + Math.min(h / 2, 26), 0x2CFFFFFF, 0x00FFFFFF);
        for (int i = 0; i < h; i++) {
            int in = inset(i, h, r), next = i < h / 2 ? inset(Math.max(0, i - 1), h, r) : inset(Math.min(h - 1, i + 1), h, r);
            int edge = (int) (0x90 - 0x68 * (i / (float) h)) << 24 | 0xFFFFFF;
            // на скруглении кромка тянется по горизонтали, чтобы не было дырок
            int run = i == 0 || i == h - 1 ? w - in * 2 : Math.max(1, next - in);
            if (i == 0 || i == h - 1) g.fill(x + in, y + i, x + in + run, y + i + 1, edge);
            else {
                g.fill(x + in, y + i, x + in + run, y + i + 1, edge);
                g.fill(x + w - in - run, y + i, x + w - in, y + i + 1, edge);
            }
        }
    }

    /** Главная панель меню: общее стекло, боковая колонка и шапка раздела. */
    static void menu(GuiGraphics g, int left, int top, int w, int h, int accent, float opacity, boolean moving) {
        int soft = accent & 0xFFFFFF;
        for (int i = 4; i > 0; i--) round(g, left - i, top - i + 3, w + i * 2, h + i * 2, 12 + i, 0x14000000);
        pane(g, left, top, w, h, 12, (int) (opacity * 110) << 24 | 0x16213A);
        // цветные отсветы внутри стекла
        g.fillGradient(left + 12, top + h - 70, left + w - 12, top + h - 3, soft, 0x26000000 | soft);
        pane(g, left + 4, top + 4, 82, h - 8, 9, 0x20FFFFFF);
        pane(g, left + 90, top + 4, w - 94, 25, 9, 0x1EFFFFFF);
        if (moving) { // блик медленно проходит по верхней кромке
            int at = left + 12 + (int) (System.currentTimeMillis() / 12 % (w - 74));
            g.fillGradient(at, top + 1, at + 50, top + 3, 0x90FFFFFF, 0x00FFFFFF);
        }
    }

    /**
     * Стеклянные буквы: полупрозрачные голубоватые, с тенью под ними и белым бликом на верхней половине.
     * x, y — как у обычной строки.
     */
    static void text(GuiGraphics g, Font font, String text, int x, int y) {
        int wide = font.width(text);
        g.drawString(font, text, x + 1, y + 1, 0x70081020, false);
        g.drawString(font, text, x, y, 0xD8B4E2FF, false);
        g.enableScissor(x - 1, y - 1, x + wide + 1, y + 4);
        g.drawString(font, text, x, y, 0xFFFFFFFF, false);
        g.disableScissor();
    }

    /** Значок «T» и название; слева вверху в меню и на экране. */
    static void logo(GuiGraphics g, Font font, int x, int y, int accent) {
        pane(g, x, y, 13, 13, 4, 0xD0000000 | (accent & 0xFFFFFF));
        g.drawString(font, "§lT", x + 4, y + 3, 0xFF101420, false);
        text(g, font, "§lNori Visuals", x + 16, y + 3);
    }
}
