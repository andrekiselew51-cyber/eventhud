package dev.eventhud;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Настройка одного блока. Фон не затемняется, чтобы изменения было видно сразу. */
public class StyleScreen extends Screen {
    private final Screen parent;
    private final String id;
    private int n, left, top;

    StyleScreen(Screen parent, String id, String title) {
        super(Component.literal(title));
        this.parent = parent;
        this.id = id;
    }

    @Override
    protected void init() {
        n = 0;
        left = width / 2 - 155;
        top = height / 2 - 70;
        Config c = Config.INSTANCE;
        Style.S s = Style.get(id);
        slider("Сдвиг X", -400, 400, s.x, v -> s.x = (float) v);
        slider("Сдвиг Y", -250, 250, s.y, v -> s.y = (float) v);
        slider("Размер", 0.5, 2.5, s.scale, v -> s.scale = (float) v);
        cell("Цвет: " + Style.COLORS[Math.floorMod(s.color, Style.COLORS.length)],
                () -> s.color = (s.color + 1) % Style.COLORS.length);
        check("Фон", () -> !s.noBg, () -> s.noBg = !s.noBg);
        switch (id) {
            case "gps" -> {
                check("Координаты", () -> c.gpsXyz, () -> c.gpsXyz = !c.gpsXyz);
                check("Направление", () -> c.gpsDir, () -> c.gpsDir = !c.gpsDir);
                check("Биом", () -> c.gpsBiome, () -> c.gpsBiome = !c.gpsBiome);
                check("Незер", () -> c.netherCoords, () -> c.netherCoords = !c.netherCoords);
                check("Метки", () -> c.gpsMarks, () -> c.gpsMarks = !c.gpsMarks);
            }
            case "compass" -> {
                slider("Ширина", 60, 180, c.compassWidth, v -> c.compassWidth = (int) v);
                check("Метки на компасе", () -> c.compassMarks, () -> c.compassMarks = !c.compassMarks);
            }
            case "crosshair" -> cell("Форма: " + Extras.STYLES[c.crosshairStyle],
                    () -> c.crosshairStyle = (c.crosshairStyle + 1) % Extras.STYLES.length);
            default -> {}
        }
        addRenderableWidget(Button.builder(Component.literal("Сбросить"), b -> {
            c.styles.remove(id);
            rebuildWidgets();
        }).bounds(width / 2 - 104, top + 120, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
                .bounds(width / 2 + 4, top + 120, 100, 20).build());
    }

    private void cell(String text, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> { action.run(); rebuildWidgets(); })
                .bounds(left + (n % 2) * 157, top + (n / 2) * 22, 153, 20).build());
        n++;
    }

    private void check(String label, BooleanSupplier on, Runnable flip) {
        cell(label + ": " + (on.getAsBoolean() ? "вкл" : "выкл"), flip);
    }

    private void slider(String label, double min, double max, double start, DoubleConsumer set) {
        double at = Math.max(0, Math.min(1, (start - min) / (max - min)));
        addRenderableWidget(new AbstractSliderButton(left + (n % 2) * 157, top + (n / 2) * 22, 153, 20,
                Component.empty(), at) {
            { updateMessage(); }
            @Override protected void updateMessage() {
                setMessage(Component.literal(label + ": " + String.format("%.2f", min + value * (max - min))));
            }
            @Override protected void applyValue() { set.accept(min + value * (max - min)); }
        });
        n++;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        UI.round(g, left - 6, top - 22, 322, 170, 0xA00C0C14);
        g.drawCenteredString(font, "Настройка: " + title.getString(), width / 2, top - 16, UI.accent());
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {}

    @Override
    public void onClose() { minecraft.setScreen(parent); }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
