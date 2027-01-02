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
    static final String[] SIDE = {"Все", "Бой", "Визуал", "Образ", "HUD", "Клиент", "Настройки",
            "Метки", "Друзья", "Ивенты", "Бинды"};
    private static final String[] MARK = {"▦", "⚔", "☀", "✦", "▣", "⚙", "☰", "⚑", "♥", "★", "⌨"};
    static final int[][] SHOWS = {{FIGHT, VISUAL, SWORD, HANDS, COSMETIC, HUD, INFO, CLIENT, THEMES, MENU},
            {FIGHT}, {VISUAL, SWORD, HANDS}, {COSMETIC}, {HUD, INFO, MARKS}, {CLIENT, THEMES}, {MENU}};
    private static final int SIDEBAR = 3, HEAD = 48, GAP = 5;
    private static int LINE = 14;      // высота строки зависит от размера текста
    private static float TEXT = 0.75f;  // масштаб текста

    /** Карточка: название и подписи настроек, которые в неё входят (до двоеточия). */
    private record Group(String title, String... labels) {}
    private static final Group[] GROUPS = {
            new Group("Arrows", "Arrows", "Вид Arrows", "Цвет Arrows", "Память Arrows, сек"),
            new Group("SpookyTime", "Цена за штуку (/ah)", "Дешёвые зелёным (/ah)", "Дешевле на, %", "Таймеры предметов",
                    "Трапка, сек", "Пласт, сек", "Явная пыль, сек", "Дезориентация, сек"),
            new Group("Зум", "Сила зума", "Плавный зум", "Зум колёсиком"),
            new Group("Кольцо цели", "Кольцо цели", "Вид кольца"),
            new Group("Круги прыжка", "Круги при прыжке", "Вид кругов"),
            new Group("Эффект удара", "Эффект удара", "Цвет удара", "Пузырь при ударе", "Звук удара", "Отметка удара", "Урон цифрами",
                    "Дрон при победе", "Дрон", "Анимация тотема"),
            new Group("Анимация меча", "Анимация меча", "Сила анимации", "Скорость анимации", "Скорость точно", "Размер меча",
                    "Парящий меч", "Без взмаха", "Огонь меча", "След меча"),
            new Group("Скины", "Скин меча", "Меч без раскраски", "Меч без свечения", "Скин кирки", "Скин лопаты",
                    "Скин топора", "Скин булавы", "Скин лука", "Скин щита", "Скин тотема"),
            new Group("Руки", "Правая X", "Левая X", "Правая Y", "Левая Y", "Правая Z", "Левая Z",
                    "Сменить руку (клавиша R)", "Статичные руки", "Без смены предмета"),
            new Group("Небо и мир", "Небо", "Частицы в мире", "Без неба (FPS)", "Без дождя", "Яркость", "Обводка блока", "Толщина обводки"),
            new Group("Вид меню", "Цвет меню", "Размер текста", "Тёмное меню (оранжевое)", "Непрозрачность", "Стиль меню", "Значки"),
            new Group("Стример", "Режим стримера", "Адрес сервера"),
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
    private int left, top, wide, tall, deepest;

    @Override
    protected void init() {
        lines.clear();
        cards.clear();
        cardOn.clear();
        switches.clear();
        applySize();
        wide = Math.min(Config.INSTANCE.menuSize == 0 ? 520 : 580, width - 12);
        tall = Math.min(330, height - 12);
        left = (width - wide) / 2;
        top = (height - tall) / 2;

        EditBox search = new EditBox(font, left + wide - 126, top + 31, 118, 12, Component.literal("Поиск"));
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
        int columns = Config.INSTANCE.menuSize == 0 && space >= 470 ? 4 : space >= 340 ? 3 : 2;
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
    public void removed() {
        Glass.dark = false;
        Glass.palette = 0;
        super.removed();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Glass.dark = Config.INSTANCE.wexMenu;
        Glass.palette = Config.INSTANCE.menuPalette;
        int accent = Glass.dark ? swamp(0xFFFF7A1A, 0xFF93B84A) : UI.accent(), soft = accent & 0xFFFFFF;
        window(g, font, left, top, wide, tall, find.isEmpty() ? side : -1, mouseX, mouseY, accent, soft, this::busy);
        g.drawString(font, "§l" + (find.isEmpty() ? SIDE[side] : "Найдено"), left + 10, top + 33, 0xFFFFFFFF, false);
        if (gallery()) {
            boolean over = onGallery(mouseX, mouseY);
            Glass.pane(g, left + 70, top + 28, 130, 16, 7, over ? 0x60000000 | soft : 0x40000000 | soft);
            small(g, side == 2 ? "§lНебо с картинками ›" : "§lГардероб с картинками ›", left + 76, top + 32, 0xFFFFFFFF, 118);
        }
        Glass.pane(g, left + wide - 130, top + 28, 124, 16, 7, 0x20FFFFFF);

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
        int accent = Glass.dark ? swamp(0xFFFF7A1A, 0xFF93B84A) : UI.accent();
        boolean over = w.isMouseOver(mouseX, mouseY);
        String text = w.getMessage().getString();
        var state = switches.get(w);
        int at = text.startsWith("Друзья:") || text.startsWith("GPS:") ? -1 : text.indexOf(": ");
        int dots = line.settings() != null ? 7 : 0;
        if (over) UI.round(g, x, y, cell, LINE - 1, 0x18FFFFFF);
        if (!(w instanceof MenuScreen.Slider)) y += (LINE - 14) / 2;
        if (w instanceof MenuScreen.Slider slider) {
            small(g, at < 0 ? text : text.substring(0, at), x + 3, y + 1, 0xFFD8DCEA, cell - 36);
            if (at >= 0) small(g, text.substring(at + 2), x + cell - 28, y + 1, 0xFFFFFFFF, 26);
            g.fill(x + 3, y + LINE - 4, x + cell - 3, y + LINE - 3, 0x40FFFFFF);
            int to = x + 3 + (int) ((cell - 6) * slider.progress());
            g.fill(x + 3, y + LINE - 4, to, y + LINE - 3, accent);
            UI.round(g, to - 2, y + LINE - 6, 5, 5, 0xFFFFFFFF);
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

    /** Окно меню: тень, стекло, шапка с листом нори и плашки разделов. Рисуют и ClickGui, и страницы меток, друзей, ивентов, биндов. */
    static void window(GuiGraphics g, net.minecraft.client.gui.Font font, int left, int top, int wide, int tall,
                       int active, int mouseX, int mouseY, int accent, int soft, java.util.function.IntPredicate busy) {
        // стекло: игра сама размывает мир позади, а пластины полупрозрачные
        for (int i = 3; i > 0; i--)
            Glass.round(g, left - i, top - i + 2, wide + i * 2, tall + i * 2, 12 + i, 0x14000000);
        Glass.pane(g, left, top, wide, tall, 12, (int) (Config.INSTANCE.menuOpacity * 130) << 24 | 0x16213A);
        if (!Glass.dark) g.fillGradient(left + 12, top + tall - 60, left + wide - 12, top + tall - 3, soft, 0x20000000 | soft);
        // шапка: лист нори и название слева, плашки разделов справа, под ними линия
        int lx = left + 9, ly = top + 7;
        UI.round(g, lx, ly, 11, 11, 0xFF1C4A2B);                         // лист нори: тёмно-зелёный квадрат
        for (int k = 0; k < 3; k++) g.fill(lx + 1, ly + 2 + k * 3, lx + 10, ly + 3 + k * 3, 0xFF2F7D46); // прожилки
        g.fill(lx + 8, ly + 1, lx + 10, ly + 2, 0xFF4FA866);
        g.drawString(font, "§lNori", lx + 15, top + 9, accent, false);
        g.drawString(font, "§lVisuals", lx + 15 + font.width("§lNori") + 3, top + 9, 0xFFFFFFFF, false);
        int[] t = tabs(font, left, wide);
        for (int i = 0; i < SIDE.length; i++) {
            int x = t[i * 2], w = t[i * 2 + 1];
            boolean on = i == active;
            boolean over = mouseX >= x && mouseX < x + w && mouseY >= top + 5 && mouseY < top + 20;
            Glass.pane(g, x, top + 5, w, 15, 7, on ? 0x40000000 | soft : over ? 0x28FFFFFF : 0x14FFFFFF);
            smallText(g, font, SIDE[i], x + 5, top + 9, on ? 0xFFFFFFFF : 0xFFD0D8E8, w - 10);
            if (busy != null && i < SHOWS.length && busy.test(i)) UI.round(g, x + w - 5, top + 7, 3, 3, 0xFF55FF7A);
        }
        g.fill(left + 6, top + 25, left + wide - 6, top + 26, 0x30FFFFFF);
    }

    static int lineHeight() { return LINE; }

    /** Размеры строки и текста по выбранному размеру. */
    static void applySize() {
        int size = Math.floorMod(Config.INSTANCE.menuSize, 3);
        LINE = new int[]{14, 16, 18}[size];
        TEXT = new float[]{0.75f, 0.9f, 1.05f}[size];
    }

    /** Переход по плашке раздела из любого окна меню. */
    static void go(net.minecraft.client.Minecraft mc, net.minecraft.client.gui.screens.Screen from, int i) {
        if (i == 7) mc.setScreen(new MarksScreen());
        else if (i == 8) mc.setScreen(new FriendScreen(from, false));
        else if (i == 9) mc.setScreen(new EventsScreen(from));
        else if (i == 10) mc.setScreen(new BindsScreen(from));
        else {
            side = i;
            offset = 0;
            find = "";
            if (from instanceof ClickGui gui) gui.rebuildWidgets();
            else mc.setScreen(new ClickGui());
        }
    }

    /** Какая плашка под курсором, или -1. */
    static int tabAt(net.minecraft.client.gui.Font font, int left, int top, int wide, double mx, double my) {
        if (my < top + 5 || my >= top + 20) return -1;
        int[] t = tabs(font, left, wide);
        for (int i = 0; i < SIDE.length; i++) if (mx >= t[i * 2] && mx < t[i * 2] + t[i * 2 + 1]) return i;
        return -1;
    }

    /** Положение плашек разделов в шапке: пары (x, ширина), подогнанные под ширину окна. */
    static int[] tabs(net.minecraft.client.gui.Font font, int left, int wide) {
        int n = SIDE.length, start = left + 104, room = wide - 104 - 8;
        float total = 2 * (n - 1);
        for (String name : SIDE) total += font.width(name) * TEXT + 10;
        float fit = Math.min(1f, room / total);
        int[] r = new int[n * 2];
        float x = start;
        for (int i = 0; i < n; i++) {
            int w = Math.round((font.width(SIDE[i]) * TEXT + 10) * fit);
            r[i * 2] = Math.round(x);
            r[i * 2 + 1] = w;
            x += w + 2 * fit;
        }
        return r;
    }

    static int swamp(int orange, int green) { return Config.INSTANCE.menuPalette == 1 ? green : orange; }

    /** Мелкий текст, который всегда помещается в отведённую ширину. */
    private void small(GuiGraphics g, String text, int x, int y, int color, int room) { smallText(g, font, text, x, y, color, room); }

    static void smallText(GuiGraphics g, net.minecraft.client.gui.Font font, String text, int x, int y, int color, int room) {
        float fit = Math.min(TEXT, room / (float) Math.max(1, font.width(text)));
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
        if (gallery() && onGallery(mx, my)) {
            minecraft.setScreen(new TileScreen(side == 2));
            return true;
        }
        int tab = tabAt(font, left, top, wide, mx, my);
        if (tab >= 0) { go(minecraft, this, tab); return true; }
        return super.mouseClicked(event, twice);
    }

    // на вкладках «Визуал» и «Образ» — кнопка выбора по картинкам
    private static boolean gallery() { return find.isEmpty() && (side == 2 || side == 3); }

    private boolean onGallery(double mx, double my) {
        return mx >= left + 70 && mx < left + 200 && my >= top + 28 && my < top + 44;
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
