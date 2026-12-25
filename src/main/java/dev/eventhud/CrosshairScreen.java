package dev.eventhud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Рисуешь прицел по клеткам: щелчок ставит или убирает точку. */
public class CrosshairScreen extends Screen {
    static final int SIZE = 15, CELL = 10;
    private final Screen parent;

    CrosshairScreen(Screen parent) {
        super(Component.literal("Свой прицел"));
        this.parent = parent;
    }

    private int left() { return width / 2 - SIZE * CELL / 2; }

    private int top() { return 28; }

    static void draw(GuiGraphics g, int x, int y, int color) {
        boolean[] dots = Config.INSTANCE.pixels;
        for (int i = 0; i < dots.length && i < SIZE * SIZE; i++)
            if (dots[i]) {
                int px = x + i % SIZE - SIZE / 2, py = y + i / SIZE - SIZE / 2;
                g.fill(px, py, px + 1, py + 1, color);
            }
    }

    @Override
    protected void init() {
        int y = top() + SIZE * CELL + 8;
        addRenderableWidget(Button.builder(Component.literal("Очистить"),
                b -> java.util.Arrays.fill(Config.INSTANCE.pixels, false)).bounds(width / 2 - 104, y, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
                .bounds(width / 2 + 4, y, 100, 20).build());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        int x = (int) Math.floor((event.x() - left()) / CELL), y = (int) Math.floor((event.y() - top()) / CELL);
        if (x >= 0 && y >= 0 && x < SIZE && y < SIZE) {
            Config.INSTANCE.pixels[y * SIZE + x] ^= true;
            return true;
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "Щёлкайте по клеткам. Цвет меняется в настройках прицела", width / 2, 12, UI.accent());
        for (int y = 0; y < SIZE; y++)
            for (int x = 0; x < SIZE; x++) {
                boolean on = Config.INSTANCE.pixels[y * SIZE + x];
                boolean middle = x == SIZE / 2 || y == SIZE / 2;
                g.fill(left() + x * CELL, top() + y * CELL, left() + x * CELL + CELL - 1, top() + y * CELL + CELL - 1,
                        on ? UI.accent() : middle ? 0x60FFFFFF : 0x30FFFFFF);
            }
        draw(g, left() + SIZE * CELL + 30, top() + 20, UI.accent()); // как будет выглядеть
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
