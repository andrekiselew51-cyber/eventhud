package dev.eventhud;

import net.minecraft.client.gui.GuiGraphics;

/** Личные настройки каждого блока на экране: место, размер, цвет, фон. */
public class Style {
    public static class S {
        public float x, y, scale = 1;
        public int color;      // 0 = как в меню, 7 = радуга
        public boolean noBg;
    }

    static final String[] COLORS = {"как в меню", "белый", "голубой", "красный", "зелёный", "розовый", "золотой", "радуга"};
    static S current;

    static S get(String id) { return Config.INSTANCE.styles.computeIfAbsent(id, k -> new S()); }

    /** Всё нарисованное до end() сдвигается и растёт вокруг точки (ax, ay). */
    static void begin(GuiGraphics g, String id, float ax, float ay) {
        current = get(id);
        g.pose().pushMatrix();
        g.pose().translate(ax + current.x, ay + current.y);
        g.pose().scale(current.scale, current.scale);
        g.pose().translate(-ax, -ay);
    }

    static void end(GuiGraphics g) {
        g.pose().popMatrix();
        current = null;
    }

    static int color(int fallback) {
        if (current == null || current.color <= 0) return fallback;
        if (current.color >= 7)
            return 0xFF000000 | java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 4000 / 4000f, 0.7f, 1f);
        return Config.COLORS[current.color - 1];
    }
}
