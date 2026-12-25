package dev.eventhud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Быстрые сообщения и заметки на экране. */
public class TextsScreen extends Screen {
    private final Screen parent;

    TextsScreen(Screen parent) {
        super(Component.literal("Сообщения и заметки"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Config c = Config.INSTANCE;
        for (int i = 0; i < 3; i++) {
            box(40 + i * 22, "Сообщение " + (i + 1), c.messages, i);
            box(122 + i * 22, "Заметка " + (i + 1), c.notes, i);
        }
        var filter = new EditBox(font, width / 2 - 150, 188, 300, 18, Component.literal("Фильтр"));
        filter.setMaxLength(200);
        filter.setHint(Component.literal("Скрывать в чате слова (через запятую)"));
        filter.setValue(c.chatFilter);
        filter.setResponder(text -> c.chatFilter = text);
        addRenderableWidget(filter);
        var pals = new EditBox(font, width / 2 - 150, 208, 300, 18, Component.literal("Друзья"));
        pals.setMaxLength(300);
        pals.setHint(Component.literal("Ники друзей (через запятую)"));
        pals.setValue(c.friends);
        pals.setResponder(text -> c.friends = text);
        addRenderableWidget(pals);
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
                .bounds(width / 2 - 50, Math.min(228, height - 20), 100, 18).build());
    }

    private void box(int y, String hint, String[] values, int i) {
        var box = new EditBox(font, width / 2 - 150, y, 300, 18, Component.literal(hint));
        box.setMaxLength(200);
        box.setHint(Component.literal(hint));
        box.setValue(values[i]);
        box.setResponder(text -> values[i] = text);
        addRenderableWidget(box);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "Быстрые сообщения (клавиши задаются в настройках управления)", width / 2, 26, UI.accent());
        g.drawCenteredString(font, "Заметки на экране", width / 2, 110, UI.accent());
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
