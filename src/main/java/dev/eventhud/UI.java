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
        round(g, x + 1, y + 2, w, h, 0x50000000);           // тень
        round(g, x, y, w, h, BG);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h / 2, 0x22FFFFFF, 0x00FFFFFF); // блик
        g.fill(x + 3, y, x + w - 3, y + 1, 0x40FFFFFF);
        g.fillGradient(x, y + 3, x + 2, y + h - 3, accent(), (accent() & 0xFFFFFF) | 0x50000000);
    }
}
