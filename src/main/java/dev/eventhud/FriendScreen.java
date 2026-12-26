package dev.eventhud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;

/** Шторка снизу: ввести код друга — добавить его образ или взять его настройки. */
public class FriendScreen extends Screen {
    private static final int HIGH = 104;
    private final Screen parent;
    private final long opened = System.currentTimeMillis();
    private final ArrayList<AbstractWidget> parts = new ArrayList<>();
    private final ArrayList<Integer> rows = new ArrayList<>(); // высота каждой части внутри шторки
    private EditBox box;
    private final boolean config; // true — берём настройки, false — добавляем друга
    private String status = "Попроси друга прислать его код";

    FriendScreen(Screen parent, boolean config) {
        super(Component.literal(config ? "Конфиг друга" : "Добавить друга"));
        this.config = config;
        this.parent = parent;
    }

    @Override
    protected void init() {
        String typed = box == null ? "" : box.getValue();
        parts.clear();
        rows.clear();
        int x = width / 2 - 150;
        box = new EditBox(font, x, 0, 300, 18, Component.literal("Код друга"));
        box.setMaxLength(100_000);
        box.setHint(Component.literal(config ? "Код настроек друга: EH2:..." : "Код друга: TV1;Ник;..."));
        box.setValue(typed);
        part(box, 30);
        part(button("Вставить", x, 72, () -> box.setValue(minecraft.keyboardHandler.getClipboard().trim())), 54);
        part(button(config ? "Применить" : "Добавить", x + 76, 72, this::add), 54);
        part(button("Мой код", x + 152, 72, () -> {
            if (config) Extra.copyCode(minecraft);
            else Looks.copy();
            status = "Твой код скопирован. Отправь его другу";
        }), 54);
        part(button("Закрыть", x + 228, 72, this::onClose), 54);
        setInitialFocus(box);
        move();
    }

    private Button button(String text, int x, int wide, Runnable run) {
        return Button.builder(Component.literal(text), b -> run.run()).bounds(x, 0, wide, 18).build();
    }

    private void part(AbstractWidget w, int row) {
        parts.add(w);
        rows.add(row);
        addRenderableWidget(w);
    }

    private void add() {
        if (config) {
            if (Extra.apply(box.getValue())) {
                status = "Готово. Вернуть свои: вкладка клиента";
                box.setValue("");
            } else status = "Это не код настроек. Он начинается с EH2:";
            return;
        }
        String name = Looks.add(box.getValue());
        if (name == null) status = "Это не код образа. Он начинается с TV1;";
        else {
            status = "Друг добавлен: " + name;
            box.setValue("");
        }
    }

    /** Верх шторки: за четверть секунды выезжает из-под экрана. */
    private int top() {
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 250f);
        float ease = 1 - (1 - t) * (1 - t) * (1 - t);
        return height - Math.round(HIGH * ease);
    }

    private void move() {
        int top = top();
        for (int i = 0; i < parts.size(); i++) parts.get(i).setY(top + rows.get(i));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        move();
        int top = top(), left = width / 2 - 164;
        UI.round(g, left, top, 328, HIGH + 4, 0xF0141420);
        g.fill(width / 2 - 18, top + 4, width / 2 + 18, top + 6, 0x80FFFFFF); // ручка шторки
        g.drawCenteredString(font, title, width / 2, top + 13, UI.accent());
        g.drawCenteredString(font, status, width / 2, top + 84, 0xFFCCCCDD);
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
