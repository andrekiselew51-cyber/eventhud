package dev.eventhud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;

/** Страница «Друзья»: ввести код друга — добавить его образ или взять его настройки. */
public class FriendScreen extends Shell {
    private EditBox box;
    private final boolean config; // true — берём настройки, false — добавляем друга
    private String typed = "";
    private String status = "Попроси друга прислать его код";

    FriendScreen(Screen parent, boolean config) {
        super(config ? "Конфиг друга" : "Друзья", 8);
        this.config = config;
    }

    @Override
    void build() {
        box = input(left + 16, top + 70, wide - 32, config ? "Код настроек друга: EH2:..." : "Код друга: TV1;Ник;...");
        box.setValue(typed);
        box.setResponder(v -> typed = v);
        setInitialFocus(box);
    }

    @Override
    void content(GuiGraphics g, int mx, int my) {
        int x = left + 8, w = wide - 16;
        panel(g, x, top + 52, w, 70);
        txt(g, config ? "Вставь код настроек друга" : "Вставь код друга, чтобы видеть его образ", x + 8, top + 58, 0xFFFFFFFF, w - 16);
        Glass.pane(g, left + 16, top + 70, wide - 32, 20, 6, 0x20FFFFFF);
        int by = top + 96, bw = (w - 16 - 18) / 4;
        btn(g, mx, my, x + 8, by, bw, 18, "Вставить", false, () -> box.setValue(minecraft.keyboardHandler.getClipboard().trim()));
        btn(g, mx, my, x + 8 + (bw + 6), by, bw, 18, config ? "Применить" : "Добавить", true, this::add);
        btn(g, mx, my, x + 8 + (bw + 6) * 2, by, bw, 18, "Мой код", false, () -> {
            if (config) Extra.copyCode(minecraft);
            else Looks.copy();
            status = "Твой код скопирован. Отправь его другу";
        });
        btn(g, mx, my, x + 8 + (bw + 6) * 3, by, bw, 18, "Назад", false, this::onClose);
        txt(g, status, x + 3, top + 132, 0xFFCCCCDD, w - 6);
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
}
