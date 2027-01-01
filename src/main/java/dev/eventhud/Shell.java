package dev.eventhud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;

/** Общая оболочка страниц меню (метки, друзья, ивенты, бинды): то же окно, шапка и плашки, что в главном меню. */
abstract class Shell extends Screen {
    private record Hit(int x, int y, int w, int h, Runnable run) {}
    private final List<Hit> hits = new ArrayList<>();
    private final int active;
    protected int left, top, wide, tall, accent, soft;

    Shell(String title, int active) {
        super(Component.literal(title));
        this.active = active;
    }

    /** Высота шапки с названием страницы. */
    static final int HEAD = 48;

    @Override
    protected final void init() {
        ClickGui.applySize();
        wide = Math.min(Config.INSTANCE.menuSize == 0 ? 520 : 580, width - 12);
        tall = Math.min(330, height - 12);
        left = (width - wide) / 2;
        top = (height - tall) / 2;
        build();
    }

    /** Создаёт поля ввода (EditBox); кнопки рисуются в content(). */
    abstract void build();

    /** Рисует содержимое страницы и регистрирует кнопки через btn(). */
    abstract void content(GuiGraphics g, int mx, int my);

    int line() { return ClickGui.lineHeight(); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Config c = Config.INSTANCE;
        Glass.dark = c.wexMenu;
        Glass.palette = c.menuPalette;
        accent = Glass.dark ? ClickGui.swamp(0xFFFF7A1A, 0xFF93B84A) : UI.accent();
        soft = accent & 0xFFFFFF;
        hits.clear();
        ClickGui.window(g, font, left, top, wide, tall, active, mouseX, mouseY, accent, soft, null);
        g.drawString(font, "§l" + title.getString(), left + 10, top + 33, 0xFFFFFFFF, false);
        content(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, delta);
    }

    /** Мелкий текст, подогнанный по ширине. */
    protected void txt(GuiGraphics g, String text, int x, int y, int color, int room) {
        ClickGui.smallText(g, font, text, x, y, color, room);
    }

    /** Карточка-панель. */
    protected void panel(GuiGraphics g, int x, int y, int w, int h) {
        Glass.pane(g, x, y, w, h, 8, 0x1CFFFFFF);
    }

    /** Кнопка в стиле меню; клик срабатывает на странице. */
    protected void btn(GuiGraphics g, int mx, int my, int x, int y, int w, int h, String label, boolean on, Runnable run) {
        boolean over = mx >= x && mx < x + w && my >= y && my < y + h;
        Glass.pane(g, x, y, w, h, 6, on ? 0x40000000 | soft : over ? 0x28FFFFFF : 0x1CFFFFFF);
        txt(g, label, x + 6, y + (h - 8) / 2 + 1, on ? 0xFFFFFFFF : 0xFFD8DCEA, w - 12);
        hits.add(new Hit(x, y, w, h, run));
    }

    /** Невидимая зона клика (строка списка). */
    protected void btn0(int x, int y, int w, int h, Runnable run) { hits.add(new Hit(x, y, w, h, run)); }

    /** Строка с переключателем. */
    protected void toggleRow(GuiGraphics g, int mx, int my, int x, int y, int w, String label, boolean on, Runnable flip) {
        boolean over = mx >= x && mx < x + w && my >= y && my < y + 14;
        if (over) UI.round(g, x, y, w, 13, 0x18FFFFFF);
        txt(g, label, x + 3, y + 3, on ? 0xFFFFFFFF : 0xFFD0D8E8, w - 27);
        UI.round(g, x + w - 21, y + 2, 18, 9, on ? accent : 0x40FFFFFF);
        UI.round(g, x + w - (on ? 11 : 20), y + 3, 7, 7, 0xFFFFFFFF);
        hits.add(new Hit(x, y, w, 14, flip));
    }

    /** Поле ввода без рамки: фон рисует страница. */
    protected net.minecraft.client.gui.components.EditBox input(int x, int y, int w, String hint) {
        var box = new net.minecraft.client.gui.components.EditBox(font, x + 4, y + 4, w - 8, 12, Component.literal(hint));
        box.setHint(Component.literal(hint));
        box.setBordered(false);
        box.setMaxLength(100_000);
        return addRenderableWidget(box);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (event.button() == 0) {
            int tab = ClickGui.tabAt(font, left, top, wide, event.x(), event.y());
            if (tab >= 0) {
                if (tab != active) ClickGui.go(minecraft, this, tab);
                return true;
            }
            for (Hit h : List.copyOf(hits))
                if (event.x() >= h.x() && event.x() < h.x() + h.w() && event.y() >= h.y() && event.y() < h.y() + h.h()) {
                    h.run().run();
                    return true;
                }
        }
        return super.mouseClicked(event, twice);
    }

    @Override
    public void removed() {
        Glass.dark = false;
        Glass.palette = 0;
        super.removed();
    }

    @Override
    public void onClose() { minecraft.setScreen(MenuScreen.open()); }

    @Override
    public boolean isPauseScreen() { return false; }
}
