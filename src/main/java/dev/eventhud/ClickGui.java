package dev.eventhud;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Меню колонками, как в чит-клиентах. Только внешний вид: кнопки и настройки те же, что в обычном меню.
 * Левая кнопка — включить, правая — настройки блока (если есть), колесо — листать колонку.
 */
class ClickGui extends MenuScreen {
    private static final String[] NAMES = {"Бой", "Визуал", "HUD", "Образ", "Разное"};
    private static final int[][] GROUPS = {{FIGHT}, {VISUAL, SWORD, HANDS}, {HUD, INFO, MARKS}, {COSMETIC, THEMES}, {CLIENT, MENU}};
    private static final int ROW = 13, GAP = 4;
    private static final int[] offset = new int[NAMES.length];
    private static String find = "";

    /** Строка колонки: кнопка и, если есть, ключ её настроек. */
    private record Line(AbstractWidget widget, String settings, String label) {}

    private final List<Line> lines = new ArrayList<>();
    private final int[] size = new int[NAMES.length];
    private int x0, y0, wide, rows;

    @Override
    protected void init() {
        lines.clear();
        switches.clear();
        wide = Math.min(104, (width - GAP * (NAMES.length + 1)) / NAMES.length);
        x0 = (width - (wide + GAP) * NAMES.length + GAP) / 2;
        y0 = 44;
        rows = Math.max(3, (height - y0 - ROW - 10) / ROW);

        EditBox search = new EditBox(font, width / 2 - 70, 8, 140, 14, Component.literal("Поиск"));
        search.setHint(Component.literal("Поиск..."));
        search.setValue(find);
        search.setResponder(text -> {
            if (text.equals(find)) return;
            find = text;
            java.util.Arrays.fill(offset, 0);
            rebuildWidgets();
        });
        addRenderableWidget(search);

        fill();
        String wanted = find.trim().toLowerCase(Locale.ROOT);
        for (int col = 0; col < NAMES.length; col++) {
            var mine = new ArrayList<Option>();
            for (int tab : GROUPS[col])
                for (Option o : options)
                    if (o.tab() == tab && o.label().get().toLowerCase(Locale.ROOT).contains(wanted)) mine.add(o);
            size[col] = mine.size();
            offset[col] = Math.max(0, Math.min(offset[col], mine.size() - rows));
            for (int i = offset[col]; i < Math.min(mine.size(), offset[col] + rows); i++) {
                String label = mine.get(i).label().get();
                var w = mine.get(i).factory().create(x0 + col * (wide + GAP), y0 + ROW + 2 + (i - offset[col]) * ROW, wide);
                w.setHeight(ROW);
                lines.add(new Line(addWidget(w), SETTINGS.get(label), label));
            }
        }
        if (!find.isEmpty()) setFocused(search);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int accent = UI.accent(), soft = accent & 0xFFFFFF;
        g.fill(0, 0, width, height, 0x70000000);
        g.drawString(font, "§lTopVisual", 8, 11, accent);
        for (int col = 0; col < NAMES.length; col++) {
            int x = x0 + col * (wide + GAP);
            int tall = ROW + 4 + Math.min(rows, size[col]) * ROW;
            UI.round(g, x, y0, wide, tall, 0xF0101016);
            g.fill(x + 2, y0 + ROW, x + wide - 2, y0 + ROW + 1, accent);
            g.drawCenteredString(font, "§l" + NAMES[col], x + wide / 2, y0 + 3, 0xFFFFFFFF);
            if (size[col] > rows) { // полоска прокрутки
                int track = rows * ROW, thumb = Math.max(8, track * rows / size[col]);
                int top = y0 + ROW + 2 + (track - thumb) * offset[col] / (size[col] - rows);
                g.fill(x + wide - 2, top, x + wide - 1, top + thumb, accent);
            }
        }
        String hint = null;
        for (Line line : lines) {
            var w = line.widget();
            int x = w.getX(), y = w.getY();
            var state = switches.get(w);
            boolean on = state != null && state.getAsBoolean();
            boolean over = w.isMouseOver(mouseX, mouseY);
            if (on) g.fill(x + 1, y, x + wide - 3, y + ROW - 1, 0x60000000 | soft);
            else if (over) g.fill(x + 1, y, x + wide - 3, y + ROW - 1, 0x30FFFFFF);
            if (w instanceof MenuScreen.Slider slider)
                g.fill(x + 3, y + ROW - 2, x + 3 + (int) ((wide - 8) * slider.progress()), y + ROW - 1, accent);
            String text = w.getMessage().getString();
            float fit = Math.min(0.75f, (wide - (line.settings() == null ? 9f : 16f)) / Math.max(1, font.width(text)));
            g.pose().pushMatrix();
            g.pose().translate(x + 4, y + ROW / 2f - 0.5f);
            g.pose().scale(fit, fit);
            g.drawString(font, text, 0, -4, on ? 0xFFFFFFFF : state != null ? 0xFF9A9AAE : 0xFFD8D8E4, false);
            g.pose().popMatrix();
            if (line.settings() != null) g.drawString(font, "⋮", x + wide - 9, y + 2, 0xFF9A9AAE, false);
            if (over) hint = line.settings() != null ? "Правая кнопка мыши — настройки" : HINTS.get(line.label());
        }
        g.drawCenteredString(font, hint != null ? hint : "Метки и избранное — в обычном меню (кнопка в «Разное»)",
                width / 2, height - 10, 0xFFAAAABB);
        renderWidgets(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (event.button() == 1) {
            for (Line line : lines)
                if (line.settings() != null && line.widget().isMouseOver(event.x(), event.y())) {
                    minecraft.setScreen(new StyleScreen(this, line.settings(), line.label()));
                    return true;
                }
            return true;
        }
        return super.mouseClicked(event, twice);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        for (int col = 0; col < NAMES.length; col++) {
            int left = x0 + col * (wide + GAP);
            if (x < left || x >= left + wide) continue;
            offset[col] = Math.max(0, Math.min(size[col] - rows, offset[col] - (int) Math.signum(sy) * 2));
            rebuildWidgets();
            return true;
        }
        return false;
    }
}
