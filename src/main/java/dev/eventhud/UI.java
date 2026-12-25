package dev.eventhud;

import net.minecraft.client.gui.GuiGraphics;

/** Общий стиль: скруглённые панели. */
public class UI {
    static final int BG = 0xB012121C;

    static int accent() { return Style.color(Config.COLORS[Config.INSTANCE.color]); }

    static void round(GuiGraphics g, int x, int y, int w, int h, int col) {
        g.fill(x + 2, y, x + w - 2, y + 1, col);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, col);
        g.fill(x, y + 2, x + w, y + h - 2, col);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, col);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, col);
    }

    static void panel(GuiGraphics g, int x, int y, int w, int h) {
        if (Style.current != null && Style.current.noBg) return;
        int a = accent(), second = shift(a);
        int style = Math.floorMod(Config.INSTANCE.hudStyle, 4);
        if (style == 3) return; // только текст
        if (style == 2) { // минимал
            g.fill(x, y, x + w, y + h, 0x40000000);
            g.fill(x, y, x + 1, y + h, a);
            return;
        }
        round(g, x + 1, y + 2, w, h, 0x50000000);
        round(g, x, y, w, h, style == 1 ? 0x50283448 : 0xD010121E);
        if (style == 1) {
            g.fillGradient(x + 1, y + 1, x + w - 1, y + h / 2, 0x38FFFFFF, 0x00FFFFFF);
            g.fill(x + 3, y, x + w - 3, y + 1, 0x80FFFFFF);
        } else { // цветная полоска сверху, переходит из одного цвета в другой
            int wide = w - 6;
            for (int i = 0; i < wide; i += 2)
                g.fill(x + 3 + i, y, x + 3 + Math.min(wide, i + 2), y + 1, mix(a, second, i / (float) wide));
        }
    }

    static int shift(int color) {
        float[] hsb = java.awt.Color.RGBtoHSB(color >> 16 & 255, color >> 8 & 255, color & 255, null);
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hsb[0] + 0.22f, Math.max(hsb[1], 0.55f), 1f);
    }

    static int mix(int a, int b, float k) {
        int out = 0xFF000000;
        for (int bit = 0; bit <= 16; bit += 8)
            out |= (int) ((a >> bit & 255) * (1 - k) + (b >> bit & 255) * k) << bit;
        return out;
    }
}
