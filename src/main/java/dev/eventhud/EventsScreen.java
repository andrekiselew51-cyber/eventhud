package dev.eventhud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import java.util.List;

/** Страница «Ивенты»: ивенты, шахты и маяки по анархиям. Нажатие по записи с координатами включает GPS. */
public class EventsScreen extends Shell {
    private static int kind;       // фильтр: 0 — все
    private static String anarchy = ""; // пусто — все анархии
    private int scroll, total, shown = 1;

    EventsScreen(Screen parent) { super("Ивенты, шахты и маяки", 9); }

    @Override
    void build() {}

    @Override
    void content(GuiGraphics g, int mx, int my) {
        int x = left + 8, y = top + 50, w = wide - 16;
        for (int i = 0; i < Feed.KINDS.length; i++) {
            int k = i;
            btn(g, mx, my, x + i * 64, y, 60, 16, Feed.KINDS[i], kind == i, () -> { kind = k; scroll = 0; });
        }
        btn(g, mx, my, x + w - 150, y, 150, 16, "Анархия: " + (anarchy.isEmpty() ? "все" : anarchy), false, () -> {
            List<String> all = Feed.anarchies();
            int at = anarchy.isEmpty() ? -1 : all.indexOf(anarchy);
            anarchy = at + 1 < all.size() ? all.get(at + 1) : "";
            scroll = 0;
        });
        int rowH = line() + 6, listTop = y + 22, listH = tall - (listTop - top) - 40;
        int max = Math.max(1, listH / rowH), row = 0, skipped = 0;
        shown = max;
        total = 0;
        panel(g, x, listTop - 2, w, max * rowH + 4);
        boolean any = false;
        for (var e : Feed.LIST) {
            if ((kind != 0 && e.kind() != kind) || (!anarchy.isEmpty() && !e.anarchy().equals(anarchy))) continue;
            any = true;
            total++;
            if (skipped++ < scroll) continue;
            if (row >= max) continue;
            String where = e.at() == null ? "" : "  [" + e.at()[0] + " " + e.at()[1] + " " + e.at()[2] + "]";
            String text = (e.at() == null ? "" : "➤ ") + e.time() + " · " + Feed.KINDS[e.kind()] + " · №" + e.anarchy() + where + "  " + e.text();
            int ry = listTop + row * rowH;
            boolean go = e.at() != null;
            boolean over = go && mx >= x && mx < x + w && my >= ry && my < ry + rowH;
            if (over) UI.round(g, x + 2, ry, w - 4, rowH - 1, 0x22FFFFFF);
            txt(g, text, x + 8, ry + 4, go ? 0xFFFFFFFF : 0xFFAAB0C0, w - 16);
            if (go) btn0(x, ry, w, rowH, () -> { Gps.set(minecraft, e.at()[0], e.at()[1], e.at()[2], e.dim()); minecraft.setScreen(null); });
            row++;
        }
        if (!any) txt(g, "Пока ничего не было — ивенты, шахты и маяки появятся, когда сервер напишет о них", x + 8, listTop + 8, 0xFFAAB0C0, w - 16);
        String now = minecraft.level == null ? "?" : Feed.anarchy(minecraft);
        txt(g, "Сейчас ты на анархии: " + now + "  (записывается, пока ты играешь)", x + 3, top + tall - 24, 0xFF9A9AAE, w - 100);
        btn(g, mx, my, x + w - 90, top + tall - 28, 90, 16, "Очистить", false, () -> { Feed.LIST.clear(); scroll = 0; });
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, Math.min(Math.max(0, total - shown), scroll - (int) Math.signum(sy)));
        return true;
    }
}
