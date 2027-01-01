package dev.eventhud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class Extras {
    private static final EquipmentSlot[] ARMOR_SLOTS =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
    static void draw(GuiGraphics g, Minecraft mc) {
        Config c = Config.INSTANCE;
        int w = g.guiWidth(), h = g.guiHeight();
        g.pose().pushMatrix();
        g.pose().translate(c.infoX, c.infoY);
        var lines = new java.util.ArrayList<String>();
        if (c.fps && !c.cardHud) {
            var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
            if (!c.watermark) // иначе они уже есть в полоске сверху
                lines.add("FPS " + mc.getFps() + "  Пинг " + (info == null ? 0 : info.getLatency()));
            var p = mc.player;
            lines.add(String.format("%.1f бл/с", Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) * 20));
        }
        if (c.cps) lines.add("CPS " + Tools.cps());
        if (c.timer) lines.add(Tools.time());
        int y0 = 5;
        Style.begin(g, "fps", w - 3, 2);
        if (!lines.isEmpty()) {
            int wide = 0;
            for (String t : lines) wide = Math.max(wide, mc.font.width(t));
            UI.panel(g, w - wide - 15, 2, wide + 12, lines.size() * 11 + 6);
            for (String t : lines) {
                g.drawString(mc.font, t, w - mc.font.width(t) - 8, y0, UI.accent());
                y0 += 11;
            }
            y0 += 8;
        }
        Style.end(g);
        if (c.counters) {
            Style.begin(g, "counters", w - 5, y0);
            Hud.counters(g, mc, y0);
            Style.end(g);
        }
        g.pose().popMatrix();
        if (c.armor) {
            Style.begin(g, "armor", w - 4, h - 112);
            int y = h - 112;
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                ItemStack s = mc.player.getItemBySlot(slot);
                if (s.isEmpty()) continue;
                UI.panel(g, w - 54, y - 1, 50, 18);
                g.renderItem(s, w - 50, y);
                if (s.isDamageableItem()) {
                    int left = s.getMaxDamage() - s.getDamageValue();
                    float part = left / (float) s.getMaxDamage();
                    g.drawString(mc.font, "" + left, w - 30, y + 3, 0xFFFFFFFF);
                    g.fill(w - 30, y + 13, w - 30 + Math.round(22 * part), y + 14,
                            part > 0.5 ? 0xFF55FF55 : part > 0.2 ? 0xFFFFAA00 : 0xFFFF5555);
                }
                y += 19;
            }
            Style.end(g);
        }
        if (c.keys) {
            g.pose().pushMatrix();
            g.pose().translate(c.keysX, c.keysY);
            Style.begin(g, "keys", 5, h - 14);
            var o = mc.options;
            key(g, mc, 0, "W", "", o.keyUp.isDown(), 29, h - 100, 22, 22);
            key(g, mc, 1, "A", "", o.keyLeft.isDown(), 5, h - 76, 22, 22);
            key(g, mc, 2, "S", "", o.keyDown.isDown(), 29, h - 76, 22, 22);
            key(g, mc, 3, "D", "", o.keyRight.isDown(), 53, h - 76, 22, 22);
            key(g, mc, 4, "ЛКМ", Tools.cps() + " cps", o.keyAttack.isDown(), 5, h - 52, 34, 22);
            key(g, mc, 5, "ПКМ", Tools.rcps() + " cps", o.keyUse.isDown(), 41, h - 52, 34, 22);
            key(g, mc, 6, "ПРОБЕЛ", "", o.keyJump.isDown(), 5, h - 28, 46, 14);
            key(g, mc, 7, "SHIFT", "", o.keyShift.isDown(), 53, h - 28, 22, 14);
            Style.end(g);
            g.pose().popMatrix();
        }
        if (c.crosshair) {
            Style.begin(g, "crosshair", w / 2f, h / 2f);
            crosshair(g, w / 2, h / 2, c.crosshairStyle, UI.accent());
            Style.end(g);
        }
    }

    static final String[] STYLES = {"крестик", "мини", "точка", "крест+точка", "квадрат", "X", "круг", "T", "свой"};

    private static void crosshair(GuiGraphics g, int x, int y, int style, int col) {
        switch (style) {
            case 8 -> CrosshairScreen.draw(g, x, y, col);
            case 0 -> cross(g, x, y, 2, 6, col);
            case 1 -> cross(g, x, y, 1, 3, col);
            case 2 -> g.fill(x - 1, y - 1, x + 1, y + 1, col);
            case 3 -> { cross(g, x, y, 3, 6, col); g.fill(x, y, x + 1, y + 1, col); }
            case 4 -> {
                g.fill(x - 4, y - 4, x + 5, y - 3, col);
                g.fill(x - 4, y + 4, x + 5, y + 5, col);
                g.fill(x - 4, y - 3, x - 3, y + 4, col);
                g.fill(x + 4, y - 3, x + 5, y + 4, col);
            }
            case 5 -> {
                for (int i = 2; i <= 5; i++)
                    for (int sx = -1; sx <= 1; sx += 2)
                        for (int sy = -1; sy <= 1; sy += 2)
                            g.fill(x + sx * i, y + sy * i, x + sx * i + 1, y + sy * i + 1, col);
            }
            case 6 -> {
                for (int a = 0; a < 360; a += 10) {
                    int px = x + (int) Math.round(Math.cos(Math.toRadians(a)) * 5);
                    int py = y + (int) Math.round(Math.sin(Math.toRadians(a)) * 5);
                    g.fill(px, py, px + 1, py + 1, col);
                }
            }
            default -> {
                g.fill(x - 5, y, x + 6, y + 1, col);
                g.fill(x, y + 1, x + 1, y + 6, col);
            }
        }
    }

    private static void cross(GuiGraphics g, int x, int y, int gap, int len, int col) {
        g.fill(x - len, y, x - gap + 1, y + 1, col);
        g.fill(x + gap, y, x + len + 1, y + 1, col);
        g.fill(x, y - len, x + 1, y - gap + 1, col);
        g.fill(x, y + gap, x + 1, y + len + 1, col);
    }

    private static final float[] glow = new float[8];
    private static final long[] last = new long[8];

    // клавиша плавно загорается и гаснет
    private static void key(GuiGraphics g, Minecraft mc, int id, String t, String sub, boolean down,
                            int x, int y, int w, int h) {
        long now = System.nanoTime();
        float step = Math.min(1f, (now - last[id]) / 1e9f * 18);
        last[id] = now;
        glow[id] += ((down ? 1 : 0) - glow[id]) * step;
        float k = glow[id];
        int a = UI.accent();
        int press = Math.round(k * 2);
        UI.round(g, x, y + 2, w, h, 0x70000000);
        y += press;
        UI.round(g, x - 1, y - 1, w + 2, h + 2, ((int) (k * 90) << 24) | (a & 0xFFFFFF));
        UI.round(g, x, y, w, h, 0xD010121E);
        UI.round(g, x, y, w, h, ((int) (k * 230) << 24) | (a & 0xFFFFFF));
        g.fill(x + 4, y + h - 2, x + w - 4, y + h - 1, UI.mix(a, UI.shift(a), id / 7f));
        int text = k > 0.5f ? 0xFF101018 : 0xFFFFFFFF;
        // длинные подписи и SHIFT ужимаем под ширину клавиши
        float s = Math.min(1f, (w - 2f) / mc.font.width(t));
        g.pose().pushMatrix();
        g.pose().translate(x + w / 2f, y + (sub.isEmpty() ? h / 2f : 7));
        g.pose().scale(s, s);
        g.drawString(mc.font, t, -mc.font.width(t) / 2, -4, text, false);
        g.pose().popMatrix();
        if (!sub.isEmpty()) {
            g.pose().pushMatrix();
            g.pose().translate(x + w / 2f, y + 13);
            g.pose().scale(0.7f, 0.7f);
            g.drawString(mc.font, sub, -mc.font.width(sub) / 2, 0, text, false);
            g.pose().popMatrix();
        }
    }
}
