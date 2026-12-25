package dev.eventhud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Последние ивенты. Нажатие по ивенту с координатами включает GPS. */
public class EventsScreen extends Screen {
    private final Screen parent;

    EventsScreen(Screen parent) {
        super(Component.literal("История ивентов"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int rows = Math.min(Events.history.size(), Math.max(1, (height - 70) / 22));
        for (int i = 0; i < rows; i++) {
            var e = Events.history.get(i);
            String text = font.plainSubstrByWidth((e.at() == null ? "" : "➤ ") + e.time() + " " + e.text(), 350);
            var button = Button.builder(Component.literal(text), b -> {
                Gps.set(minecraft, e.at()[0], e.at()[1], e.at()[2], e.dim());
                minecraft.setScreen(null);
            }).bounds(width / 2 - 180, 30 + i * 22, 360, 20).build();
            button.active = e.at() != null;
            addRenderableWidget(button);
        }
        addRenderableWidget(Button.builder(Component.literal("Назад"), b -> onClose())
                .bounds(width / 2 - 50, height - 28, 100, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 12, UI.accent());
        if (Events.history.isEmpty())
            g.drawCenteredString(font, "Пока ивентов не было", width / 2, height / 2, 0xFFAAAAAA);
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
