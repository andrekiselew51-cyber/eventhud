package dev.eventhud;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Меню «разделы слева, карточки справа», как в чит-клиентах. Только расположение: настройки те же, что в обычном меню.
 * Левая кнопка — включить или переключить, правая — настройки блока (если есть ⋮), колесо — листать.
 */
class ClickGui extends MenuScreen {
    private static final String[] SIDE = {"Все", "Бой", "Визуал", "Образ", "HUD", "Клиент", "Настройки",
            "Метки", "Друзья", "События"};
    private static final String[] MARK = {"▦", "⚔", "☀", "✦", "▣", "⚙", "☰", "⚑", "♥", "★"};
    private static final int[][] SHOWS = {{FIGHT, VISUAL, SWORD, HANDS, COSMETIC, HUD, INFO, CLIENT, THEMES, MENU},
            {FIGHT}, {VISUAL, SWORD, HANDS}, {COSMETIC}, {HUD, INFO, MARKS}, {CLIENT, THEMES}, {MENU}};
    private static final int LINE = 14, SIDEBAR = 82, HEAD = 26, GAP = 5;

    /** Карточка: название и подписи настроек, которые в неё входят (до двоеточия). */
    private record Group(String title, String... labels) {}
    private static final Group[] GROUPS = {
            new Group("Зум", "Сила зума", "Плавный зум", "Зум колёсиком"),
            new Group("Кольцо цели", "Кольцо цели", "Вид кольца"),
            new Group("Круги прыжка", "Круги при прыжке", "Вид кругов"),
            new Group("Эффект удара", "Эффект удара", "Звук удара", "Отметка удара", "Урон цифрами",
                    "Дрон при победе", "Дрон", "Анимация тотема"),
            new Group("Анимация меча", "Анимация меча", "Сила анимации", "Скорость взмаха", "Размер меча",
                    "Парящий меч", "Без взмаха", "Огонь меча", "След меча"),
            new Group("Скины", "Скин меча", "Меч без раскраски", "Меч без свечения", "Скин кирки", "Скин лопаты",
                    "Скин топора", "Скин булавы", "Скин лука", "Скин щита", "Скин тотема"),
            new Group("Руки", "Правая X", "Левая X", "Правая Y", "Левая Y", "Правая Z", "Левая Z",
                    "Сменить руку (клавиша R)", "Статичные руки", "Без смены предмета"),
            new Group("Небо и мир", "Небо", "Без неба (FPS)", "Без дождя", "Яркость", "Обводка блока", "Толщина обводки"),
            new Group("Прицел", "Свой прицел", "Прицел", "Нарисовать прицел"),
            new Group("Экран", "Без тряски урона", "Без огня на экране"),
            new Group("Крылья", "Крылья", "Вид крыльев", "Размер крыльев", "Взмах крыльев", "Высота крыльев"),
            new Group("Наряд", "Маска", "Шапка", "Рюкзак", "Очки", "Шарф", "Хвост", "Нимб", "След за игроком"),
    };

    private record Line(AbstractWidget widget, String settings, String label) {}
    private record Card(String title, int x, int y, int w, int h) {}

    private static int side = 2, offset;
    private static String find = "";
    private static float barY = -100; // плавная полоска под выбранным разделом, как в читах

    /** Есть ли в разделе хоть один включённый переключатель — зелёная точка у названия. */
    private boolean busy(int tabSet) {
        for (int tab : SHOWS[tabSet])
            for (Option o : options) {
                if (o.tab() != tab) continue;
                var state = TOGGLES.get(o.label().get());
                if (state != null && state.getAsBoolean()) return true;
            }
        return false;
    }

    private final List<Line> lines = new ArrayList<>();
    private final List<Card> cards = new ArrayList<>();
    private final java.util.Map<String, Boolean> cardOn = new java.util.HashMap<>();
    private int left, top, wide, tall, deepest, panel;
    private static final net.minecraft.resources.ResourceLocation WAIFU =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("eventhud", "textures/preview/waifu.png");

    @Override
    protected void init() {
        lines.clear();
        cards.clear();
        cardOn.clear();
        switches.clear();
        wide = Math.min(520, width - 12);
        tall = Math.min(330, height - 12);
        // справа, как в читах, картинка — если места не хватает, просто не рисуем её
        panel = width - 12 >= wide + 66 ? 60 : 0;
        left = (width - wide - (panel > 0 ? panel + 6 : 0)) / 2;
        top = (height - tall) / 2;

        EditBox search = new EditBox(font, left + wide - 126, top + 7, 118, 12, Component.literal("Поиск"));
        search.setHint(Component.literal("Поиск..."));
        search.setBordered(false);
        search.setValue(find);
        search.setResponder(text -> {
            if (text.equals(find)) return;
            find = text;
            offset = 0;
            rebuildWidgets();
        });
        addRenderableWidget(search);

        fill();
        layout();
        if (offset > Math.max(0, deepest - (tall - HEAD - 4))) { // прокрутили дальше конца
            offset = Math.max(0, deepest - (tall - HEAD - 4));
            lines.forEach(line -> removeWidget(line.widget()));
            lines.clear();
            cards.clear();
            layout();
        }
        if (!find.isEmpty()) setFocused(search);
    }

    private static String name(Option o) {
        String label = o.label().get();
        int at = label.indexOf(':');
        // «Друзья: копировать…» и «GPS: из буфера» — это названия, а не значения
        return at < 0 || label.startsWith("Друзья:") || label.startsWith("GPS:") ? label : label.substring(0, at);
    }

    /** Раскладывает карточки по колонкам: каждая идёт туда, где пока короче. */
    private void layout() {
        String wanted = find.trim().toLowerCase(Locale.ROOT);
        var pool = new ArrayList<Option>();
        for (int tab : SHOWS[wanted.isEmpty() ? side : 0])
            for (Option o : options)
                if (o.tab() == tab && o.label().get().toLowerCase(Locale.ROOT).contains(wanted)) pool.add(o);

        var titles = new ArrayList<String>();
        var content = new ArrayList<List<Option>>();
        for (Group group : GROUPS) {
            var mine = new ArrayList<Option>();
            for (String label : group.labels())
                for (Option o : pool)
                    if (name(o).equals(label)) mine.add(o);
            if (mine.isEmpty()) continue;
            pool.removeAll(mine);
            titles.add(group.title());
            content.add(mine);
        }
        // остальное — по разделам, не больше восьми строк в карточке
        while (!pool.isEmpty()) {
            int tab = pool.getFirst().tab();
            var mine = new ArrayList<>(pool.stream().filter(o -> o.tab() == tab).limit(8).toList());
            pool.removeAll(mine);
            titles.add(TABS[tab]);
            content.add(mine);
        }

        int space = wide - SIDEBAR - GAP;
        int columns = space >= 384 ? 3 : 2;
        int cell = (space - columns * GAP) / columns;
        int[] height = new int[columns];
        for (int i = 0; i < content.size(); i++) {
            int column = 0;
            for (int k = 1; k < columns; k++)
                if (height[k] < height[column]) column = k;
            int x = left + SIDEBAR + GAP + column * (cell + GAP);
            int y = top + HEAD + height[column] - offset;
            var rows = content.get(i);
            int high = 17 + rows.size() * LINE + 3;
            cards.add(new Card(titles.get(i), x, y, cell, high));
            boolean lit = false;
            for (Option o : rows) {
                var state = TOGGLES.get(o.label().get());
                if (state != null && state.getAsBoolean()) { lit = true; break; }
            }
            cardOn.put(titles.get(i), lit);
            for (int r = 0; r < rows.size(); r++) {
                int at = y + 16 + r * LINE;
                if (at < top + HEAD || at + LINE > top + tall - 3) continue; // за краем окна не нажимается
                String label = rows.get(r).label().get();
                var w = rows.get(r).factory().create(x + 3, at, cell - 6);
                w.setHeight(LINE);
                lines.add(new Line(addWidget(w), SETTINGS.get(label), label));
            }
            height[column] += high + GAP;
        }
        deepest = java.util.Arrays.stream(height).max().orElse(0);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int accent = UI.accent(), soft = accent & 0xFFFFFF;
        // стекло: игра сама размывает мир позади, а пластины полупрозрачные
        for (int i = 3; i > 0; i--)
            Glass.round(g, left - i, top - i + 2, wide + i * 2, tall + i * 2, 12 + i, 0x14000000);
        Glass.pane(g, left, top, wide, tall, 12, (int) (Config.INSTANCE.menuOpacity * 130) << 24 | 0x16213A);
        if (panel > 0) {
            int px = left + wide + 6;
            Glass.pane(g, px, top, panel, tall, 12, (int) (Config.INSTANCE.menuOpacity * 130) << 24 | 0x16213A);
            int iw = panel - 6, ih = iw * 76 / 44;
            int iy = Math.max(top + 20, top + tall - ih - 4);
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, WAIFU,
                    px + (panel - iw) / 2, iy, 0, 0, iw, ih, 44, 76);
        }
        g.fillGradient(left + 12, top + tall - 60, left + wide - 12, top + tall - 3, soft, 0x20000000 | soft);
        Glass.pane(g, left + 3, top + 3, SIDEBAR - 3, tall - 6, 10, 0x1CFFFFFF);
        g.drawString(font, "✦ §lTopVisual", left + 9, top + 9, accent, false);
        // плавная полоска-индикатор ползёт к выбранному разделу, как в чит-клиентах
        if (find.isEmpty()) {
            float targetY = top + 28 + side * 16 + (side >= 7 ? 6 : 0);
            if (barY < -50) barY = targetY;
            barY += (targetY - barY) * 0.35f;
            g.fill(left + 4, (int) barY, left + 6, (int) barY + 15, accent);
        }
        for (int i = 0; i < SIDE.length; i++) {
            int y = top + 28 + i * 16 + (i >= 7 ? 6 : 0);
            boolean active = i == side && find.isEmpty();
            boolean over = mouseX >= left + 5 && mouseX < left + SIDEBAR - 2 && mouseY >= y && mouseY < y + 15;
            if (active || over) Glass.pane(g, left + 6, y, SIDEBAR - 9, 15, 6, active ? 0x40000000 | soft : 0x18FFFFFF);
            small(g, MARK[i] + "  " + SIDE[i], left + 11, y + 4, active ? 0xFFFFFFFF : 0xFFD0D8E8, SIDEBAR - 18);
            if (i < SHOWS.length && busy(i)) UI.round(g, left + SIDEBAR - 10, y + 6, 4, 4, 0xFF55FF7A);
        }
        if (minecraft.player != null && tall > 228)
            small(g, "● " + minecraft.player.getName().getString(), left + 9, top + tall - 14, 0xFF8FE3A0, SIDEBAR - 14);
        g.drawString(font, "§l" + (find.isEmpty() ? SIDE[side] : "Найдено"), left + SIDEBAR + 8, top + 9, 0xFFFFFFFF, false);
        Glass.pane(g, left + wide - 130, top + 4, 124, 16, 7, 0x20FFFFFF);

        g.enableScissor(left, top + HEAD - 2, left + wide, top + tall - 3);
        for (Card card : cards) {
            Glass.pane(g, card.x(), card.y(), card.w(), card.h(), 8, 0x1CFFFFFF);
            boolean lit = cardOn.getOrDefault(card.title(), false);
            if (lit) g.fill(card.x() + 1, card.y() + 3, card.x() + 3, card.y() + card.h() - 3, accent);
            g.fill(card.x() + 3, card.y() + 14, card.x() + card.w() - 3, card.y() + 15, 0x30FFFFFF);
            small(g, "§l" + card.title(), card.x() + 6, card.y() + 4, 0xFFFFFFFF, card.w() - 12);
        }
        String hint = null;
        for (Line line : lines) {
            row(g, line, mouseX, mouseY);
            if (line.widget().isMouseOver(mouseX, mouseY))
                hint = line.settings() != null ? "Правая кнопка мыши — настройки" : HINTS.get(line.label());
        }
        g.disableScissor();
        if (hint != null && top + tall + 10 <= height) g.drawCenteredString(font, hint, width / 2, top + tall + 2, 0xFFCCCCDD);
        renderWidgets(g, mouseX, mouseY, delta);
    }

    /** Одна строка карточки: переключатель, список, ползунок или кнопка. */
    private void row(GuiGraphics g, Line line, int mouseX, int mouseY) {
        var w = line.widget();
        int x = w.getX(), y = w.getY(), cell = w.getWidth();
        int accent = UI.accent();
        boolean over = w.isMouseOver(mouseX, mouseY);
        String text = w.getMessage().getString();
        var state = switches.get(w);
        int at = text.startsWith("Друзья:") || text.startsWith("GPS:") ? -1 : text.indexOf(": ");
        int dots = line.settings() != null ? 7 : 0;
        if (over) UI.round(g, x, y, cell, LINE - 1, 0x18FFFFFF);
        if (w instanceof MenuScreen.Slider slider) {
            small(g, at < 0 ? text : text.substring(0, at), x + 3, y + 1, 0xFFD8DCEA, cell - 36);
            if (at >= 0) small(g, text.substring(at + 2), x + cell - 28, y + 1, 0xFFFFFFFF, 26);
            g.fill(x + 3, y + 10, x + cell - 3, y + 11, 0x40FFFFFF);
            int to = x + 3 + (int) ((cell - 6) * slider.progress());
            g.fill(x + 3, y + 10, to, y + 11, accent);
            UI.round(g, to - 2, y + 8, 5, 5, 0xFFFFFFFF);
        } else if (state != null) {
            boolean on = state.getAsBoolean();
            small(g, text, x + 3, y + 3, on ? 0xFFFFFFFF : 0xFFD0D8E8, cell - 27 - dots);
            UI.round(g, x + cell - 21, y + 2, 18, 9, on ? accent : 0x40FFFFFF);
            UI.round(g, x + cell - (on ? 11 : 20), y + 3, 7, 7, 0xFFFFFFFF);
        } else if (at >= 0) {
            String value = text.substring(at + 2);
            int box = Math.min(cell / 2, Math.round(font.width(value) * 0.75f) + 8);
            small(g, text.substring(0, at), x + 3, y + 3, 0xFFD8DCEA, cell - box - 8);
            UI.round(g, x + cell - box - 2, y + 1, box, 11, over ? 0x50FFFFFF : 0x2CFFFFFF);
            small(g, value, x + cell - box + 2, y + 3, 0xFFFFFFFF, box - 8);
        } else {
            UI.round(g, x + 2, y + 1, cell - 4, 11, over ? 0x50FFFFFF : 0x2CFFFFFF);
            small(g, text, x + 6, y + 3, 0xFFD8DCEA, cell - 12 - dots);
        }
        if (dots > 0) g.drawString(font, "⋮", x + cell - (state != null ? 27 : 7), y + 2, 0xFFD0D8E8, false);
    }

    /** Мелкий текст, который всегда помещается в отведённую ширину. */
    private void small(GuiGraphics g, String text, int x, int y, int color, int room) {
        float fit = Math.min(0.75f, room / (float) Math.max(1, font.width(text)));
        g.pose().pushMatrix();
        g.pose().translate(x, y + 3);
        g.pose().scale(fit, fit);
        g.drawString(font, text, 0, -4, color, true); // тень, чтобы читалось на стекле
        g.pose().popMatrix();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        double mx = event.x(), my = event.y();
        if (event.button() == 1) {
            for (Line line : lines)
                if (line.settings() != null && line.widget().isMouseOver(mx, my)) {
                    minecraft.setScreen(new StyleScreen(this, line.settings(), line.label()));
                    break;
                }
            return true;
        }
        if (mx >= left + 5 && mx < left + SIDEBAR - 2)
            for (int i = 0; i < SIDE.length; i++) {
                int y = top + 28 + i * 16 + (i >= 7 ? 6 : 0);
                if (my < y || my >= y + 15) continue;
                if (i == 7) { // метки добавляются в обычном меню
                    MenuScreen.tab = MARKS;
                    minecraft.setScreen(new MenuScreen());
                } else if (i == 8) minecraft.setScreen(new FriendScreen(this, false));
                else if (i == 9) minecraft.setScreen(new EventsScreen(this));
                else {
                    side = i;
                    offset = 0;
                    find = "";
                    rebuildWidgets();
                }
                return true;
            }
        return super.mouseClicked(event, twice);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        int next = Math.max(0, Math.min(deepest - (tall - HEAD - 4), offset - (int) Math.signum(sy) * LINE * 2));
        if (next != offset) {
            offset = next;
            rebuildWidgets();
        }
        return true;
    }
}
