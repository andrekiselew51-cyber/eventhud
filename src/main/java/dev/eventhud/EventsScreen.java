package dev.eventhud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.List;

/** Вкладка «Ивенты»: ивенты, шахты и маяки по анархиям. Нажатие по записи с координатами включает GPS. */
public class EventsScreen extends Screen {
    private static int kind;       // фильтр: 0 — все
    private static String anarchy = ""; // пусто — все анархии
    private final Screen parent;

    EventsScreen(Screen parent) {
        super(Component.literal("Ивенты, шахты и маяки"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 180;
        for (int i = 0; i < Feed.KINDS.length; i++) {
            int k = i;
            String label = (kind == i ? "§a" : "") + Feed.KINDS[i];
            addRenderableWidget(Button.builder(Component.literal(label), b -> { kind = k; rebuildWidgets(); })
                    .bounds(x + i * 62, 28, 58, 18).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Анархия: " + (anarchy.isEmpty() ? "все" : anarchy)), b -> {
            List<String> all = Feed.anarchies();
            int at = anarchy.isEmpty() ? -1 : all.indexOf(anarchy);
            anarchy = at + 1 < all.size() ? all.get(at + 1) : "";
            rebuildWidgets();
        }).bounds(x + 250, 28, 110, 18).build());

        int row = 0, max = Math.max(1, (height - 100) / 22);
        for (var e : Feed.LIST) {
            if ((kind != 0 && e.kind() != kind) || (!anarchy.isEmpty() && !e.anarchy().equals(anarchy))) continue;
            if (row >= max) break;
            String where = e.at() == null ? "" : "  [" + e.at()[0] + " " + e.at()[1] + " " + e.at()[2] + "]";
            String text = font.plainSubstrByWidth((e.at() == null ? "" : "➤ ") + e.time() + " · "
                    + Feed.KINDS[e.kind()] + " · №" + e.anarchy() + where + "  " + e.text(), 350);
            var button = Button.builder(Component.literal(text), b -> {
                Gps.set(minecraft, e.at()[0], e.at()[1], e.at()[2], e.dim());
                minecraft.setScreen(null);
            }).bounds(x, 52 + row * 22, 360, 20).build();
            button.active = e.at() != null;
            addRenderableWidget(button);
            row++;
        }
        addRenderableWidget(Button.builder(Component.literal("Очистить"), b -> { Feed.LIST.clear(); rebuildWidgets(); })
                .bounds(width / 2 - 105, height - 28, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Назад"), b -> onClose())
                .bounds(width / 2 + 5, height - 28, 100, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 10, UI.accent());
        String now = minecraft.level == null ? "?" : Feed.anarchy(minecraft);
        g.drawCenteredString(font, "Сейчас ты на анархии: " + now + "   (записываются сообщения сервера, пока ты играешь)",
                width / 2, height - 44, 0xFF9A9AAE);
        if (Feed.LIST.isEmpty())
            g.drawCenteredString(font, "Пока ничего не было — ивенты, шахты и маяки появятся, когда сервер напишет о них",
                    width / 2, height / 2, 0xFFAAAAAA);
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
