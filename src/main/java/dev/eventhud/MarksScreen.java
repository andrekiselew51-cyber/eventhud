package dev.eventhud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;

/** Страница «Метки»: добавить метку, посмотреть и удалить старые. */
public class MarksScreen extends Shell {
    private EditBox name, coords;
    private String typedName = "", typedCoords = "";
    private int scroll, shown = 1;

    MarksScreen() { super("Метки", 7); }

    @Override
    void build() {
        int w = (wide - 32 - 6) / 2;
        name = input(left + 16, top + 88, w, "Название метки");
        name.setValue(typedName);
        name.setResponder(v -> typedName = v);
        coords = input(left + 16 + w + 6, top + 88, w, "X Y Z (пусто = тут)");
        coords.setValue(typedCoords);
        coords.setResponder(v -> typedCoords = v);
    }

    @Override
    void content(GuiGraphics g, int mx, int my) {
        Config c = Config.INSTANCE;
        int x = left + 8, w = wide - 16, half = (w - 6) / 2;
        panel(g, x, top + 52, w, 60);
        toggleRow(g, mx, my, x + 6, top + 56, half - 10, "Маяк на метке", c.beacon, () -> c.beacon = !c.beacon);
        toggleRow(g, mx, my, x + 6 + half, top + 56, half - 10, "Метка смерти", c.deathMark, () -> c.deathMark = !c.deathMark);
        int fw = (wide - 32 - 6) / 2;
        Glass.pane(g, left + 16, top + 88, fw, 20, 6, 0x20FFFFFF);
        Glass.pane(g, left + 16 + fw + 6, top + 88, fw, 20, 6, 0x20FFFFFF);
        btn(g, mx, my, x, top + 116, w, 18, "+ Добавить метку", true, this::addMark);

        int rowH = line() + 6, listTop = top + 142;
        int max = Math.max(1, (tall - (listTop - top) - 34) / rowH);
        shown = max;
        int total = c.marks.size();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, total - max)));
        panel(g, x, listTop - 2, w, max * rowH + 4);
        if (total == 0) txt(g, "Меток пока нет", x + 8, listTop + 5, 0xFFAAB0C0, w - 16);
        for (int i = 0; i < max && scroll + i < total; i++) {
            int index = total - 1 - (scroll + i);
            var m = c.marks.get(index);
            int ry = listTop + i * rowH;
            txt(g, m.name() + "  (" + m.x() + " " + m.y() + " " + m.z() + ")", x + 8, ry + 4, 0xFFFFFFFF, w - 40);
            btn(g, mx, my, x + w - 26, ry + 1, 22, rowH - 2, "✖", false, () -> { c.marks.remove(index); Config.save(); });
        }
        var last = More.events.peekFirst();
        txt(g, "Ивенты из чата: " + (last == null ? "пока нет" : last), x + 3, top + tall - 20, 0xFFFFFF55, w - 6);
    }

    private void addMark() {
        var p = minecraft.player;
        if (p == null) return;
        int x = p.getBlockX(), y = p.getBlockY(), z = p.getBlockZ();
        String text = coords.getValue().trim();
        if (!text.isEmpty()) {
            try {
                String[] s = text.split("\\s+");
                x = Integer.parseInt(s[0]); y = Integer.parseInt(s[1]); z = Integer.parseInt(s[2]);
            } catch (RuntimeException e) { coords.setValue(""); return; }
        }
        String label = name.getValue().isBlank() ? "Ивент" : name.getValue();
        Config.INSTANCE.marks.add(new Config.Mark(label, x, y, z, EventHud.dim(minecraft)));
        Config.save();
        name.setValue("");
        coords.setValue("");
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, Math.min(Math.max(0, Config.INSTANCE.marks.size() - shown), scroll - (int) Math.signum(sy)));
        return true;
    }
}
