package dev.eventhud;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    static final String[] TABS = {"Руки", "Оружие", "Визуал", "Косметика", "HUD", "Бой", "Клиент", "Метки", "Инфо", "Меню", "Темы", "Избранное"};
    static final int HANDS = 0, SWORD = 1, VISUAL = 2, COSMETIC = 3, HUD = 4, FIGHT = 5, CLIENT = 6, MARKS = 7, INFO = 8, MENU = 9, THEMES = 10, FAV = 11;
    private static final int W = 416, H = 232, ROWS = 7;

    /** Одна настройка: вкладка, подпись (по ней идёт поиск) и как создать её кнопку. */
    record Option(int tab, Supplier<String> label, Factory factory) {}
    interface Factory { AbstractWidget create(int x, int y, int w); }

    static int tab;
    private String query = "";
    private int scroll, left, top, total;
    private float opened, slide;
    private int slideTab = -1;
    private static final String[] ICONS = {"✋", "⚔", "☀", "✦", "▣", "☠", "⚙", "⚑", "ℹ", "☰", "★", "♥"};
    private final java.util.Map<AbstractWidget, net.minecraft.world.item.ItemStack> iconOf = new java.util.HashMap<>();
    private final java.util.Map<AbstractWidget, String> keyOf = new java.util.HashMap<>();
    private AbstractWidget hovered;
    private long hoveredAt;
    private EditBox search, name, coords;
    final List<Option> options = new ArrayList<>();
    private final List<AbstractWidget> drawn = new ArrayList<>();
    private final List<AbstractWidget> tabs = new ArrayList<>();
    final java.util.Map<AbstractWidget, BooleanSupplier> switches = new java.util.HashMap<>();
    /** Включена ли настройка-переключатель, по названию — чтобы узнавать это без создания виджета. */
    static final java.util.Map<String, BooleanSupplier> TOGGLES = new java.util.HashMap<>();
    private final java.util.Map<AbstractWidget, Float> anim = new java.util.HashMap<>();
    private final java.util.Map<AbstractWidget, Float> glow = new java.util.HashMap<>();
    private final List<AbstractWidget> gears = new ArrayList<>();
    static final java.util.Map<String, String> SETTINGS = java.util.Map.ofEntries(
            java.util.Map.entry("GPS", "gps"), java.util.Map.entry("Счётчик зелий", "potions"), java.util.Map.entry("Стрелка GPS", "gpsarrow"), java.util.Map.entry("Компас", "compass"),
            java.util.Map.entry("FPS и скорость", "fps"), java.util.Map.entry("CPS", "fps"),
            java.util.Map.entry("Клавиши", "keys"), java.util.Map.entry("Прочность брони", "armor"),
            java.util.Map.entry("Счётчики предметов", "counters"), java.util.Map.entry("Часы", "clock"),
            java.util.Map.entry("Таймеры зелий", "effects"), java.util.Map.entry("Свободные слоты", "stats"),
            java.util.Map.entry("Статистика", "stats"), java.util.Map.entry("Кто под прицелом", "target"),
            java.util.Map.entry("Рюкзак на экране", "inventory"), java.util.Map.entry("Свой прицел", "crosshair"),
            java.util.Map.entry("Время мира", "info"), java.util.Map.entry("Погода", "info"),
            java.util.Map.entry("Дата", "info"), java.util.Map.entry("Опыт", "info"),
            java.util.Map.entry("Игроков онлайн", "info"), java.util.Map.entry("Высота", "info"));

    public MenuScreen() { super(Component.literal("Nori Visuals")); }

    @Override
    protected void init() {
        if (!Config.INSTANCE.frostApplied) {
            Config.INSTANCE.frostApplied = true;
            Config.INSTANCE.menuTheme = 5;
            Config.INSTANCE.hudStyle = 3;
            Config.save();
        }
        if (!Config.INSTANCE.depthApplied) {
            Config.INSTANCE.depthApplied = true;
            Config.INSTANCE.menuTheme = 6;
            Config.save();
        }
        if (!Config.INSTANCE.winterApplied) {
            Config.INSTANCE.winterApplied = true;
            Config.INSTANCE.menuTheme = 7;
            Config.save();
        }
        if (!Config.INSTANCE.glassApplied) {
            Config.INSTANCE.glassApplied = true;
            Config.INSTANCE.menuTheme = 12;
            Config.save();
        }
        if (!Config.INSTANCE.bigTextApplied) { // один раз сделать текст крупнее
            Config.INSTANCE.bigTextApplied = true;
            Config.INSTANCE.menuText = 0.9;
            Config.save();
        }
        drawn.clear();
        tabs.clear();
        switches.clear();
        anim.clear();
        glow.clear();
        gears.clear();
        iconOf.clear();
        keyOf.clear();
        left = width / 2 - W / 2;
        top = Math.max(2, height / 2 - H / 2);

        search = new EditBox(font, left + 236, top + 9, 170, 14, Component.literal("Поиск"));
        search.setHint(Component.literal("Поиск..."));
        search.setValue(query);
        if (frost() || glass()) search.setBordered(false);
        search.setResponder(text -> {
            if (text.equals(query)) return;
            query = text;
            scroll = 0;
            rebuildWidgets();
        });
        addRenderableWidget(search);

        for (int i = 0; i < TABS.length; i++) {
            int t = i;
            tabs.add(addWidget(button(TABS[i], left + 8, top + 27 + i * 17, 74, () -> {
                tab = t;
                scroll = 0;
                query = "";
                rebuildWidgets();
            })));
        }

        fill();
        String find = query.trim().toLowerCase(java.util.Locale.ROOT);
        var shown = options.stream().filter(o -> find.isEmpty()
                ? (tab == FAV ? Config.INSTANCE.favorites.contains(key(o.label().get())) : o.tab() == tab)
                : (o.label().get() + " " + TABS[o.tab()]).toLowerCase(java.util.Locale.ROOT).contains(find)).toList();

        int columns = 2, x0 = left + 94, y0 = top + 36, cell = 154;
        boolean preview = find.isEmpty() && tab == COSMETIC;
        if (preview) { columns = 1; cell = 200; }
        int rows = (shown.size() + columns - 1) / columns;
        total = rows;
        scroll = Math.max(0, Math.min(scroll, rows - ROWS));

        if (find.isEmpty() && tab == MARKS) marks();
        else for (int i = scroll * columns; i < Math.min(shown.size(), (scroll + ROWS) * columns); i++) {
            var w = shown.get(i).factory().create(x0 + (i % columns) * (cell + 6),
                    y0 + (i / columns - scroll) * 27, cell);
            drawn.add(addWidget(w));
            String key = key(shown.get(i).label().get());
            keyOf.put(w, key);
            if (Config.INSTANCE.menuIcons) iconOf.put(w, MenuArt.icon(key, shown.get(i).tab()));
            String id = SETTINGS.get(shown.get(i).label().get());
            if (id != null) {
                String title = shown.get(i).label().get();
                w.setWidth(cell - 22);
                gears.add(addWidget(button("⚙", w.getX() + cell - 20, w.getY(), 20,
                        () -> minecraft.setScreen(new StyleScreen(this, id, title)))));
            }
        }
        if (!query.isEmpty()) setFocused(search);
    }

    private static String key(String label) {
        int at = label.indexOf(':');
        return at < 0 ? label : label.substring(0, at);
    }

    // правая кнопка мыши добавляет функцию в «Избранное» и убирает из него
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (event.button() == 1)
            for (var w : drawn) {
                String key = keyOf.get(w);
                if (key == null || !w.isMouseOver(event.x(), event.y())) continue;
                var fav = Config.INSTANCE.favorites;
                if (!fav.remove(key)) fav.add(key);
                Config.save();
                rebuildWidgets();
                return true;
            }
        return super.mouseClicked(event, twice);
    }

    private static int[] wearing() {
        Config c = Config.INSTANCE;
        return new int[]{c.mask, c.hat, c.backpack, 0, 0, c.glasses, c.scarf, c.tail, c.wings ? 1 : 0, c.wingStyle};
    }

    private void wear(int[] o) {
        if (o == null || o.length < 10) return;
        Config c = Config.INSTANCE;
        c.mask = o[0]; c.hat = o[1]; c.backpack = o[2];
        c.glasses = o[5]; c.scarf = o[6]; c.tail = o[7]; c.wings = o[8] == 1; c.wingStyle = o[9];
        Config.save();
        rebuildWidgets();
    }

    private void randomOutfit() {
        var r = new java.util.Random();
        wear(new int[]{r.nextInt(GearLayer.MASKS.length), r.nextInt(GearLayer.HATS.length), r.nextInt(GearLayer.PACKS.length),
                0, 0, r.nextInt(GearLayer.GLASSES.length),
                r.nextInt(GearLayer.SCARVES.length), r.nextInt(GearLayer.TAILS.length), 1, r.nextInt(Skins.WINGS.length)});
    }

    private static int look() { return Math.floorMod(Config.INSTANCE.menuTheme, 13); }

    private static boolean depth() { return look() == 6; }

    private float tiltX, tiltY; // куда «повёрнуто» меню, следует за мышью

    // толстая плита: боковые грани и тень смещаются вслед за мышью
    private void depthPanel(GuiGraphics g, int mouseX, int mouseY, float delta) {
        float goalX = Config.INSTANCE.menuAnim ? (mouseX - width / 2f) / width * 2 : 0;
        float goalY = Config.INSTANCE.menuAnim ? (mouseY - height / 2f) / height * 2 : 0;
        tiltX += (Math.max(-1, Math.min(1, goalX)) - tiltX) * Math.min(1f, delta * 0.25f);
        tiltY += (Math.max(-1, Math.min(1, goalY)) - tiltY) * Math.min(1f, delta * 0.25f);
        int accent = UI.accent();
        float sx = -tiltX * 12, sy = 10 - tiltY * 7;
        for (int i = 3; i >= 1; i--) // мягкая тень на расстоянии
            UI.round(g, left + Math.round(sx * 1.6f) - i * 2, top + Math.round(sy * 1.6f) - i * 2,
                    W + i * 4, H + i * 4, 0x22000000);
        for (int i = 10; i >= 1; i--) // боковая грань
            UI.round(g, left + Math.round(sx * i / 10), top + Math.round(sy * i / 10), W, H,
                    UI.mix(accent, 0xFF05060C, 0.35f + i * 0.06f));
        UI.round(g, left - 1, top - 1, W + 2, H + 2, accent);
        UI.round(g, left, top, W, H, 0xFF161A2A);
        g.fillGradient(left + 2, top + 2, left + W - 2, top + H / 2, 0x22FFFFFF, 0x00FFFFFF);
        // утопленная область с настройками и выступающая боковая колонка
        g.fill(left + 90, top + 33, left + W - 4, top + H - 4, 0xFF0D101C);
        g.fill(left + 90, top + 33, left + W - 4, top + 35, 0x90000000);
        g.fill(left + 90, top + 35, left + 92, top + H - 4, 0x70000000);
        UI.round(g, left + 7, top + 7, 80, H - 8, 0xFF07080F);
        UI.round(g, left + 4, top + 4, 80, H - 8, 0xFF222840);
        g.fill(left + 6, top + 4, left + 82, top + 5, 0x50FFFFFF);
    }

    // выпуклая кнопка: чем ближе мышь, тем выше поднимается
    private static void block(GuiGraphics g, int x, int y, int w, int h, float lift, int face, int side) {
        int up = Math.round(lift * 2);
        UI.round(g, x + 3, y + 4, w, h, 0x80000000);
        for (int i = 3; i >= 1; i--) UI.round(g, x, y - up + i, w, h, side);
        UI.round(g, x, y - up, w, h, face);
        g.fill(x + 2, y - up, x + w - 2, y - up + 1, 0x60FFFFFF);
        g.fill(x + 2, y - up + h - 1, x + w - 2, y - up + h, 0x50000000);
    }

    private static boolean winter() { return look() == 7; }
    private static boolean glass() { return look() == 12; }

    // морозные темы рисуют текст без прямоугольников
    private static boolean frost() { return look() == 5 || winter() || look() == 8 || look() == 9; }

    // матовое стекло с инеем по краям
    private void frostPanel(GuiGraphics g, boolean moving) {
        UI.round(g, left - 1, top - 1, W + 2, H + 2, 0x90E8F8FF);
        UI.round(g, left, top, W, H, (int) (Config.INSTANCE.menuOpacity * 190) << 24 | 0x5E7C96);
        g.fillGradient(left + 2, top + 2, left + W - 2, top + H / 2, 0x40FFFFFF, 0x00FFFFFF);
        g.fillGradient(left + 2, top + H - 40, left + W - 2, top + H - 2, 0x00FFFFFF, 0x38D8F4FF);
        var random = new java.util.Random(7);
        for (int i = 0; i < 420; i++) { // кристаллики гуще у краёв
            int edge = (int) (Math.pow(random.nextDouble(), 3) * 26) + 1;
            boolean side = random.nextBoolean(), far = random.nextBoolean();
            int x = side ? (far ? left + W - edge - 2 : left + edge) : left + 3 + random.nextInt(W - 7);
            int y = side ? top + 3 + random.nextInt(H - 7) : (far ? top + H - edge - 2 : top + edge);
            int size = random.nextInt(9) == 0 ? 2 : 1;
            g.fill(x, y, x + size, y + size, (30 + random.nextInt(90)) << 24 | 0xFFFFFF);
        }
        if (moving) {
            double time = System.currentTimeMillis() / 1000.0;
            for (int i = 0; i < 18; i++) { // редкий снежок
                int x = left + 8 + (i * 71) % (W - 16);
                int y = top + 4 + (int) ((time * (8 + i % 4) + i * 43) % (H - 8));
                g.fill(x, y, x + 1, y + 1, 0x80FFFFFF);
            }
        }
        g.fill(left + 92, top + 30, left + W - 10, top + 31, 0x60FFFFFF);
        g.fill(left + 86, top + 12, left + 87, top + H - 12, 0x40FFFFFF);
    }

    // объёмная ледяная плита со снегом и сосульками
    private void winterPanel(GuiGraphics g, int mouseX, int mouseY, float delta) {
        boolean moving = Config.INSTANCE.menuAnim;
        float goalX = moving ? (mouseX - width / 2f) / width * 2 : 0;
        float goalY = moving ? (mouseY - height / 2f) / height * 2 : 0;
        tiltX += (Math.max(-1, Math.min(1, goalX)) - tiltX) * Math.min(1f, delta * 0.25f);
        tiltY += (Math.max(-1, Math.min(1, goalY)) - tiltY) * Math.min(1f, delta * 0.25f);
        float sx = -tiltX * 12, sy = 10 - tiltY * 7;
        for (int i = 3; i >= 1; i--)
            UI.round(g, left + Math.round(sx * 1.6f) - i * 2, top + Math.round(sy * 1.6f) - i * 2,
                    W + i * 4, H + i * 4, 0x22000000);
        for (int i = 10; i >= 1; i--) // толщина льда
            UI.round(g, left + Math.round(sx * i / 10), top + Math.round(sy * i / 10), W, H,
                    UI.mix(0xFF9FD8F5, 0xFF0B2038, 0.15f + i * 0.08f));
        UI.round(g, left - 1, top - 1, W + 2, H + 2, 0xFFE6F8FF);
        UI.round(g, left, top, W, H, 0xFF1E3A5C);
        g.fillGradient(left + 2, top + 2, left + W - 2, top + H - 2, 0x402F6C9A, 0x00102A48);
        g.fillGradient(left + 2, top + 2, left + W - 2, top + 60, 0x38FFFFFF, 0x00FFFFFF);
        g.fill(left + 86, top + 34, left + 87, top + H - 12, 0x40FFFFFF);
        // сугроб внизу
        for (int x = 3; x < W - 3; x += 2) {
            int tall = 5 + (int) (3 * Math.sin(x / 23.0) + 2 * Math.sin(x / 7.0));
            g.fill(left + x, top + H - tall - 1, left + x + 2, top + H - 1, 0xE0EAF8FF);
        }
        if (moving) {
            double time = System.currentTimeMillis() / 1000.0;
            for (int i = 0; i < 45; i++) {
                int x = left + 4 + (int) ((i * 71 + Math.sin(time + i) * 6 + W) % (W - 8));
                int y = top + 4 + (int) ((time * (9 + i % 5 * 3) + i * 43) % (H - 14));
                int size = i % 9 == 0 ? 2 : 1;
                g.fill(x, y, x + size, y + size, i % 3 == 0 ? 0xB0FFFFFF : 0x60FFFFFF);
            }
        }
    }

    // снежная шапка, сосульки и мигающие лампочки по верхнему краю
    private void garland(GuiGraphics g, boolean moving) {
        for (int x = -2; x < W + 2; x += 2) {
            int up = 4 + (int) (2 * Math.sin(x / 17.0) + 1.5 * Math.sin(x / 5.0));
            g.fill(left + x, top - up, left + x + 2, top + 2, 0xFFF4FCFF);
        }
        for (int x = 14; x < W - 10; x += 29) {
            int len = 3 + (x * 7) % 6;
            g.fill(left + x, top + 2, left + x + 2, top + 2 + len / 2, 0xD0E6F8FF);
            g.fill(left + x, top + 2 + len / 2, left + x + 1, top + 2 + len, 0xC0BFE8FF);
        }
        int[] bulbs = {0xFFFF4D5E, 0xFFFFD23C, 0xFF4DE87A, 0xFF4DB8FF, 0xFFE070FF};
        long beat = moving ? System.currentTimeMillis() / 450 : 0;
        int span = W / 8;
        for (int x = 0; x < span * 8; x++) { // провод провисает дугами
            double part = (x % span) / (double) span;
            int y = top - 1 + (int) Math.round(Math.sin(part * Math.PI) * 4);
            g.fill(left + x, y, left + x + 1, y + 1, 0xFF1F5A34);
        }
        for (int i = 0; i < 32; i++) {
            int x = i * span / 4 + span / 8;
            int y = top + (int) Math.round(Math.sin((x % span) / (double) span * Math.PI) * 4);
            int color = bulbs[i % bulbs.length];
            boolean lit = (i + beat) % 3 != 0;
            if (lit) UI.round(g, left + x - 4, y - 2, 9, 11, color & 0x50FFFFFF);
            g.fill(left + x - 1, y, left + x + 2, y + 2, 0xFF303A44);
            UI.round(g, left + x - 2, y + 2, 5, 6, lit ? color : UI.mix(color, 0xFF101820, 0.55f));
            if (lit) g.fill(left + x - 1, y + 3, left + x, y + 5, 0xC0FFFFFF);
        }
    }

    void fill() {
        Config c = Config.INSTANCE;
        options.clear();
        slider(HANDS, "Размер рук", 0.4, 1.2, c.handSize, v -> c.handSize = v);
        slider(HANDS, "Правая X", -1, 1, c.rightX, v -> c.rightX = v);
        slider(HANDS, "Левая X", -1, 1, c.leftX, v -> c.leftX = v);
        slider(HANDS, "Правая Y", -1, 1, c.rightY, v -> c.rightY = v);
        slider(HANDS, "Левая Y", -1, 1, c.leftY, v -> c.leftY = v);
        slider(HANDS, "Правая Z", -1, 1, c.rightZ, v -> c.rightZ = v);
        slider(HANDS, "Левая Z", -1, 1, c.leftZ, v -> c.leftZ = v);
        action(HANDS, "Сменить руку (клавиша R)", Pocket::otherHand);
        toggle(HANDS, "Статичные руки", () -> c.staticHands, () -> c.staticHands = !c.staticHands);
        toggle(HANDS, "Без смены предмета", () -> c.noEquip, () -> c.noEquip = !c.noEquip);

        cycle(SWORD, "Анимация меча", Swords.NAMES, () -> c.swingStyle, i -> c.swingStyle = i);
        cycle(SWORD, "Скин меча", Skins.BLADES, () -> c.swordSkin, i -> c.swordSkin = i);
        toggle(SWORD, "Меч без раскраски", () -> c.noSwordSkin, () -> c.noSwordSkin = !c.noSwordSkin);
        toggle(SWORD, "Меч без свечения", () -> c.noGlint, () -> c.noGlint = !c.noGlint);
        cycle(SWORD, "Скин кирки", Skins.TOOLS, () -> c.pickSkin, i -> c.pickSkin = i);
        cycle(SWORD, "Скин лопаты", Skins.SHOVELS, () -> c.shovelSkin, i -> c.shovelSkin = i);
        cycle(SWORD, "Скин топора", Skins.TOOLS, () -> c.axeSkin, i -> c.axeSkin = i);
        cycle(SWORD, "Скин булавы", Skins.MACES, () -> c.maceSkin, i -> c.maceSkin = i);
        cycle(SWORD, "Скин лука", Skins.SMALL, () -> c.bowSkin, i -> c.bowSkin = i);
        cycle(SWORD, "Скин щита", Skins.SMALL, () -> c.shieldSkin, i -> c.shieldSkin = i);
        cycle(SWORD, "Скин тотема", Skins.SMALL, () -> c.totemSkin, i -> c.totemSkin = i);
        slider(SWORD, "Сила анимации", 0.3, 2, c.swingPower, v -> c.swingPower = v);
        cycle(SWORD, "Скорость анимации", Swords.SPEEDS, Swords::speedIndex, Swords::setSpeed);
        slider(SWORD, "Скорость точно", 0.25, 3, c.swingSpeed, v -> c.swingSpeed = v);
        slider(SWORD, "Размер меча", 0.5, 2, c.swordSize, v -> c.swordSize = v);
        toggle(SWORD, "Парящий меч", () -> c.swordFloat, () -> c.swordFloat = !c.swordFloat);
        toggle(SWORD, "Без взмаха", () -> c.noSwing, () -> c.noSwing = !c.noSwing);
        toggle(SWORD, "Огонь меча", () -> c.swordFx, () -> c.swordFx = !c.swordFx);
        toggle(SWORD, "След меча", () -> c.swordTrail, () -> c.swordTrail = !c.swordTrail);

        slider(VISUAL, "Яркость", 0, 10, c.brightness, v -> c.brightness = v);
        slider(VISUAL, "Сила зума", 1.5, 8, c.zoomPower, v -> c.zoomPower = v);
        toggle(VISUAL, "Плавный зум", () -> c.smoothZoom, () -> c.smoothZoom = !c.smoothZoom);
        action(VISUAL, "Нарисовать прицел", () -> {
            c.crosshair = true;
            c.crosshairStyle = 8;
            minecraft.setScreen(new CrosshairScreen(this));
        });
        toggle(VISUAL, "Зум колёсиком", () -> c.wheelZoom, () -> c.wheelZoom = !c.wheelZoom);
        toggle(VISUAL, "Дрон при победе", () -> c.droneKill, () -> c.droneKill = !c.droneKill);
        action(VISUAL, "Дрон: проверить", () -> { onClose(); Drone.test(); });
        toggle(VISUAL, "Анимация тотема", () -> c.totemShow, () -> c.totemShow = !c.totemShow);
        toggle(VISUAL, "Свой прицел", () -> c.crosshair, () -> c.crosshair = !c.crosshair);
        cycle(VISUAL, "Прицел", Extras.STYLES, () -> c.crosshairStyle, i -> c.crosshairStyle = i);
        toggle(VISUAL, "Без неба (FPS)", () -> c.noSky, () -> c.noSky = !c.noSky);
        cycle(VISUAL, "Небо", Skins.SKY, () -> c.sky, i -> c.sky = i);
        cycle(VISUAL, "Обводка блока", Outline.NAMES, () -> c.outline, i -> c.outline = i);
        slider(VISUAL, "Толщина обводки", 0.5, 4, c.outlineWidth, v -> c.outlineWidth = v);
        toggle(VISUAL, "Без тряски урона", () -> c.noHurtCam, () -> c.noHurtCam = !c.noHurtCam);
        toggle(VISUAL, "Без огня на экране", () -> c.noFire, () -> c.noFire = !c.noFire);
        toggle(VISUAL, "Без дождя", () -> c.noRain, () -> c.noRain = !c.noRain);

        action(COSMETIC, "Случайный образ", this::randomOutfit);
        action(COSMETIC, "Снять всё", () -> wear(new int[]{0, 0, 0, 0, 0, 0, 0, 0, 0, c.wingStyle}));
        action(COSMETIC, "Запомнить образ 1", () -> { c.outfit1 = wearing(); Config.save(); });
        action(COSMETIC, "Надеть образ 1", () -> wear(c.outfit1));
        action(COSMETIC, "Запомнить образ 2", () -> { c.outfit2 = wearing(); Config.save(); });
        action(COSMETIC, "Надеть образ 2", () -> wear(c.outfit2));
        action(COSMETIC, "Друзья: копировать мой код", Looks::copy);
        action(COSMETIC, "Отправить образ друзьям", () -> { onClose(); Looks.share(); });
        action(COSMETIC, "Добавить друга", () -> minecraft.setScreen(new FriendScreen(this, false)));
        for (String friend : c.friendLooks.keySet())
            action(COSMETIC, "Убрать друга " + friend, () -> { c.friendLooks.remove(friend); Config.save(); rebuildWidgets(); });
        toggle(COSMETIC, "Крылья", () -> c.wings, () -> c.wings = !c.wings);
        cycle(COSMETIC, "Вид крыльев", Skins.WINGS, () -> c.wingStyle, i -> c.wingStyle = i);
        slider(COSMETIC, "Размер крыльев", 0.5, 1.8, c.wingSize, v -> c.wingSize = v);
        slider(COSMETIC, "Взмах крыльев", 0, 3, c.wingSpeed, v -> c.wingSpeed = v);
        slider(COSMETIC, "Высота крыльев", -0.4, 0.4, c.wingHeight, v -> c.wingHeight = v);
        cycle(COSMETIC, "Маска", GearLayer.MASKS, () -> c.mask, i -> c.mask = i);
        cycle(COSMETIC, "Шапка", GearLayer.HATS, () -> c.hat, i -> c.hat = i);
        cycle(COSMETIC, "Рюкзак", GearLayer.PACKS, () -> c.backpack, i -> c.backpack = i);
        cycle(COSMETIC, "Очки", GearLayer.GLASSES, () -> c.glasses, i -> c.glasses = i);
        cycle(COSMETIC, "Шарф", GearLayer.SCARVES, () -> c.scarf, i -> c.scarf = i);
        cycle(COSMETIC, "Хвост", GearLayer.TAILS, () -> c.tail, i -> c.tail = i);
        toggle(CLIENT, "Цена за штуку (/ah)", () -> c.unitPrice, () -> c.unitPrice = !c.unitPrice);
        toggle(CLIENT, "Дешёвые зелёным (/ah)", () -> c.cheapGreen, () -> c.cheapGreen = !c.cheapGreen);
        slider(CLIENT, "Дешевле на, %", 5, 60, c.cheapPercent, v -> c.cheapPercent = (int) Math.round(v));
        toggle(CLIENT, "Таймеры предметов", () -> c.itemTimers, () -> c.itemTimers = !c.itemTimers);
        slider(CLIENT, "Трапка, сек", 0, 60, c.trapSeconds, v -> c.trapSeconds = (int) Math.round(v));
        slider(CLIENT, "Пласт, сек", 0, 60, c.layerSeconds, v -> c.layerSeconds = (int) Math.round(v));
        slider(CLIENT, "Явная пыль, сек", 0, 60, c.dustSeconds, v -> c.dustSeconds = (int) Math.round(v));
        slider(CLIENT, "Дезориентация, сек", 0, 60, c.disorientSeconds, v -> c.disorientSeconds = (int) Math.round(v));
        toggle(CLIENT, "Быстрый сундук", () -> c.shiftSweep, () -> c.shiftSweep = !c.shiftSweep);
        toggle(CLIENT, "Просмотр шалкера", () -> c.shulkerView, () -> c.shulkerView = !c.shulkerView);
        toggle(CLIENT, "Таймер динамита", () -> c.tntTimer, () -> c.tntTimer = !c.tntTimer);
        toggle(INFO, "Подбор предметов", () -> c.pickups, () -> c.pickups = !c.pickups);
        toggle(INFO, "Путь и время сессии", () -> c.sessionInfo, () -> c.sessionInfo = !c.sessionInfo);
        action(CLIENT, "Замок слота: K, координаты: J", () -> {});
        cycle(COSMETIC, "Эффект удара", Extra.EFFECTS, () -> c.hitEffect, i -> c.hitEffect = i);
        cycle(COSMETIC, "Цвет удара", Extra.HIT_COLORS, () -> c.hitColor, i -> c.hitColor = i);
        toggle(COSMETIC, "Пузырь при ударе", () -> c.hitBubble, () -> c.hitBubble = !c.hitBubble);
        cycle(VISUAL, "Частицы в мире", Extra.WORLD_FX, () -> c.worldFx, i -> c.worldFx = i);
        toggle(CLIENT, "Режим стримера", () -> c.streamer, () -> c.streamer = !c.streamer);
        cycle(COSMETIC, "Звук удара", Extra.SOUNDS, () -> c.hitSound, i -> c.hitSound = i);
        toggle(COSMETIC, "Нимб", () -> c.halo, () -> c.halo = !c.halo);
        toggle(COSMETIC, "След за игроком", () -> c.trail, () -> c.trail = !c.trail);

        toggle(HUD, "Клиентский HUD", () -> c.cardHud, () -> c.cardHud = !c.cardHud);
        cycle(HUD, "Значок сверху", CardHud.LOGOS, () -> c.cardLogo, i -> c.cardLogo = i);
        toggle(HUD, "GPS", () -> c.gps, () -> c.gps = !c.gps);
        toggle(HUD, "Счётчик зелий", () -> c.potions, () -> c.potions = !c.potions);
        toggle(HUD, "Инфо о еде", () -> c.foodInfo, () -> c.foodInfo = !c.foodInfo);
        toggle(HUD, "Стрелка GPS", () -> c.gpsArrow, () -> c.gpsArrow = !c.gpsArrow);
        action(HUD, "GPS: куда смотрю", () -> { c.gpsArrow = true; Gps.aim(); onClose(); });
        action(HUD, "GPS: из буфера", () -> { c.gpsArrow = true; Gps.fromClipboard(); onClose(); });
        action(HUD, "GPS: выключить", Gps::off);
        toggle(HUD, "Список функций", () -> c.moduleList, () -> c.moduleList = !c.moduleList);
        toggle(VISUAL, "Кольцо цели", () -> c.targetRing, () -> c.targetRing = !c.targetRing);
        cycle(VISUAL, "Вид кольца", CheatHud.RINGS, () -> c.ringStyle, i -> c.ringStyle = i);
        toggle(VISUAL, "Круги при прыжке", () -> c.jumpCircles, () -> c.jumpCircles = !c.jumpCircles);
        cycle(VISUAL, "Вид кругов", CheatHud.CIRCLES, () -> c.circleStyle, i -> c.circleStyle = i);
        toggle(HUD, "Моделька видимого", () -> c.seenModel, () -> c.seenModel = !c.seenModel);
        toggle(HUD, "Arrows", () -> c.arrows, () -> c.arrows = !c.arrows);
        cycle(HUD, "Вид Arrows", Hud.ARROW_STYLES, () -> c.arrowStyle, i -> c.arrowStyle = i);
        cycle(HUD, "Цвет Arrows", Hud.ARROW_COLORS, () -> c.arrowColor, i -> c.arrowColor = i);
        slider(HUD, "Память Arrows, сек", 0, 20, c.arrowMemory, v -> c.arrowMemory = (int) Math.round(v));
        toggle(HUD, "Компас", () -> c.compass, () -> c.compass = !c.compass);
        toggle(HUD, "Счётчики предметов", () -> c.counters, () -> c.counters = !c.counters);
        toggle(HUD, "CPS", () -> c.cps, () -> c.cps = !c.cps);
        toggle(HUD, "Прочность брони", () -> c.armor, () -> c.armor = !c.armor);
        toggle(HUD, "Клавиши", () -> c.keys, () -> c.keys = !c.keys);
        toggle(HUD, "Часы", () -> c.clock, () -> c.clock = !c.clock);
        toggle(HUD, "Сытость", () -> c.saturation, () -> c.saturation = !c.saturation);
        toggle(HUD, "Предмет в руке", () -> c.heldItem, () -> c.heldItem = !c.heldItem);
        toggle(HUD, "Имя блока", () -> c.blockName, () -> c.blockName = !c.blockName);
        toggle(HUD, "Коорд. Незера", () -> c.netherCoords, () -> c.netherCoords = !c.netherCoords);
        toggle(HUD, "Свободные слоты", () -> c.freeSlots, () -> c.freeSlots = !c.freeSlots);
        toggle(HUD, "Статистика", () -> c.session, () -> c.session = !c.session);
        action(HUD, "Двигать HUD", () -> minecraft.setScreen(new Drag()));

        toggle(FIGHT, "Бинды в левую руку", () -> c.bindsOffhand, () -> c.bindsOffhand = !c.bindsOffhand);
        toggle(FIGHT, "Урон цифрами", () -> c.damageNumbers, () -> c.damageNumbers = !c.damageNumbers);
        toggle(FIGHT, "Отсчёт щита", () -> c.shieldTimer, () -> c.shieldTimer = !c.shieldTimer);
        toggle(FIGHT, "Панель у прицела", () -> c.crosshairPanel, () -> c.crosshairPanel = !c.crosshairPanel);
        toggle(FIGHT, "Итоги боя", () -> c.fightSummary, () -> c.fightSummary = !c.fightSummary);
        toggle(FIGHT, "Заряд удара", () -> c.attackBar, () -> c.attackBar = !c.attackBar);
        toggle(FIGHT, "Перезарядка предмета", () -> c.itemCooldown, () -> c.itemCooldown = !c.itemCooldown);
        toggle(FIGHT, "Нет тотема", () -> c.totemWarn, () -> c.totemWarn = !c.totemWarn);
        toggle(FIGHT, "Инвентарь полон", () -> c.fullWarn, () -> c.fullWarn = !c.fullWarn);
        toggle(FIGHT, "Комбо", () -> c.combo, () -> c.combo = !c.combo);
        toggle(FIGHT, "Дальность удара", () -> c.reach, () -> c.reach = !c.reach);
        toggle(FIGHT, "Отметка удара", () -> c.hitMarker, () -> c.hitMarker = !c.hitMarker);
        toggle(FIGHT, "Низкое здоровье", () -> c.lowHp, () -> c.lowHp = !c.lowHp);
        toggle(FIGHT, "Сигнал брони", () -> c.armorWarn, () -> c.armorWarn = !c.armorWarn);
        toggle(FIGHT, "Сигнал голода", () -> c.hungerWarn, () -> c.hungerWarn = !c.hungerWarn);

        toggle(CLIENT, "Турбо FPS", () -> Config.INSTANCE.turboSaved != null, () -> {
            Turbo.toggle(minecraft);
            rebuildWidgets();
        });
        toggle(CLIENT, "Без травы", () -> c.noGrass, () -> {
            c.noGrass = !c.noGrass;
            minecraft.levelRenderer.allChanged();
        });
        var video = minecraft.options;
        slider(CLIENT, "Плавные чанки, сек", 0, 2, video.chunkSectionFadeInTime().get(), v -> {
            video.chunkSectionFadeInTime().set(v);
            video.save();
        });
        action(CLIENT, "FPS: слабый ПК", () -> Care.preset(minecraft, 0));
        toggle(CLIENT, "Напоминать о перерыве", () -> c.breakReminder, () -> c.breakReminder = !c.breakReminder);
        toggle(CLIENT, "Скоро ночь", () -> c.nightWarn, () -> c.nightWarn = !c.nightWarn);
        toggle(CLIENT, "Всего в инвентаре", () -> c.stackTotal, () -> c.stackTotal = !c.stackTotal);
        action(CLIENT, "История ивентов", () -> minecraft.setScreen(new EventsScreen(this)));
        action(CLIENT, "Сообщения и заметки", () -> minecraft.setScreen(new TextsScreen(this)));
        toggle(CLIENT, "Звук ивента", () -> c.eventSound, () -> c.eventSound = !c.eventSound);
        toggle(CLIENT, "Надпись об ивенте", () -> c.eventTitle, () -> c.eventTitle = !c.eventTitle);
        toggle(CLIENT, "Таймер до ивента", () -> c.eventTimer, () -> c.eventTimer = !c.eventTimer);
        toggle(CLIENT, "Подписи меток", () -> c.labels, () -> c.labels = !c.labels);
        toggle(CLIENT, "Заметки на экране", () -> c.showNotes, () -> c.showNotes = !c.showNotes);
        toggle(CLIENT, "Время в чате", () -> c.chatTime, () -> c.chatTime = !c.chatTime);
        action(CLIENT, "Копировать код настроек", () -> Extra.copyCode(minecraft));
        action(CLIENT, "Взять конфиг друга", () -> minecraft.setScreen(new FriendScreen(this, true)));
        if (c.profiles.containsKey(Extra.BEFORE))
            action(CLIENT, "Вернуть мои настройки", () -> { Config.loadProfile(Extra.BEFORE); rebuildWidgets(); });
        toggle(CLIENT, "Автоспринт", () -> c.autoSprint, () -> c.autoSprint = !c.autoSprint);
        toggle(CLIENT, "Присесть: вкл/выкл", () -> c.toggleSneak, () -> c.toggleSneak = !c.toggleSneak);
        toggle(CLIENT, "Память (RAM)", () -> c.ram, () -> c.ram = !c.ram);
        toggle(CLIENT, "Уровень света", () -> c.light, () -> c.light = !c.light);
        toggle(CLIENT, "Таймер (B / N)", () -> c.timer, () -> c.timer = !c.timer);
        slider(CLIENT, "Таймер, мин", 0, 60, c.timerMinutes, v -> c.timerMinutes = (int) Math.round(v));
        for (String id : new String[]{"PvP", "Ивент", "Стройка"}) {
            action(CLIENT, "Сохранить " + id, () -> Config.saveProfile(id));
            action(CLIENT, "Включить " + id, () -> { Config.loadProfile(id); rebuildWidgets(); });
        }

        toggle(INFO, "Кто под прицелом", () -> c.targetInfo, () -> c.targetInfo = !c.targetInfo);
        toggle(INFO, "Рюкзак на экране", () -> c.inventory, () -> c.inventory = !c.inventory);
        toggle(INFO, "Время мира", () -> c.gameTime, () -> c.gameTime = !c.gameTime);
        toggle(INFO, "Погода", () -> c.weather, () -> c.weather = !c.weather);
        toggle(INFO, "Дата", () -> c.date, () -> c.date = !c.date);
        toggle(INFO, "Опыт", () -> c.xp, () -> c.xp = !c.xp);
        toggle(INFO, "Игроков онлайн", () -> c.online, () -> c.online = !c.online);
        toggle(INFO, "Высота", () -> c.height, () -> c.height = !c.height);
        toggle(INFO, "Высота падения", () -> c.fall, () -> c.fall = !c.fall);
        toggle(INFO, "Прочность элитр", () -> c.elytra, () -> c.elytra = !c.elytra);
        toggle(INFO, "Воздух под водой", () -> c.air, () -> c.air = !c.air);
        toggle(INFO, "Натяжение лука", () -> c.bowPower, () -> c.bowPower = !c.bowPower);
        toggle(INFO, "Скрыть таблицу справа", () -> c.hideScoreboard, () -> c.hideScoreboard = !c.hideScoreboard);
        toggle(INFO, "Скрыть полосу босса", () -> c.hideBossBar, () -> c.hideBossBar = !c.hideBossBar);
        toggle(INFO, "Скрыть значки эффектов", () -> c.hideEffectIcons, () -> c.hideEffectIcons = !c.hideEffectIcons);

        String[] themes = {"тёмное", "стекло", "3D", "неон", "аврора", "мороз", "объём", "новогоднее",
                "космос", "сакура", "ночной неон", "чистый", "жидкое стекло"};
        toggle(MENU, "Тёмное меню (оранжевое)", () -> c.wexMenu, () -> c.wexMenu = !c.wexMenu);
        cycle(MENU, "Цвет меню", new String[]{"оранжевый", "болотный"}, () -> c.menuPalette, i -> c.menuPalette = i);
        cycle(MENU, "Размер текста", new String[]{"маленький", "средний", "большой"}, () -> c.menuSize, i -> c.menuSize = i);
        slider(MENU, "Непрозрачность", 0.3, 1, c.menuOpacity, v -> c.menuOpacity = v);
        String[] accents = {"белый", "голубой", "красный", "зелёный", "розовый", "золотой"};
        cycle(MENU, "Цвет", accents, () -> c.color, i -> c.color = i);

        String[] looks = {"новый", "стекло", "минимал", "без фона"};
        cycle(MENU, "Стиль HUD", looks, () -> c.hudStyle, i -> c.hudStyle = i);

        // цвет меню, стиль меню, стиль HUD, крылья
        theme("Тема: Лёд", 1, 4, 0, 4);
        theme("Тема: Огонь", 2, 3, 0, 3);
        theme("Тема: Лес", 3, 2, 0, 8);
        theme("Тема: Сакура", 4, 1, 1, 9);
        theme("Тема: Золото", 5, 2, 0, 7);
        theme("Тема: Тишина", 0, 0, 2, -1);
        action(THEMES, "Наиграно: " + c.playSeconds / 3600 + " ч " + c.playSeconds / 60 % 60 + " мин", () -> {});
        action(THEMES, "Смертей: " + c.deaths, () -> {});

        toggle(MARKS, "Маяк на метке", () -> c.beacon, () -> c.beacon = !c.beacon);
        toggle(MARKS, "Метка смерти", () -> c.deathMark, () -> c.deathMark = !c.deathMark);
    }

    private void marks() {
        Config c = Config.INSTANCE;
        int x = left + 94;
        int n = 0;
        for (Option o : options)
            if (o.tab() == MARKS) drawn.add(addWidget(o.factory().create(x + (n++) * 160, top + 36, 154)));
        name = addRenderableWidget(new EditBox(font, x, top + 64, 154, 18, Component.literal("Название")));
        name.setHint(Component.literal("Название метки"));
        coords = addRenderableWidget(new EditBox(font, x + 160, top + 64, 154, 18, Component.literal("X Y Z")));
        coords.setHint(Component.literal("X Y Z (пусто = тут)"));
        drawn.add(addWidget(button("+ Добавить метку", x, top + 86, 314, this::addMark)));
        // последние 4 метки, нажатие удаляет
        for (int i = c.marks.size() - 1, row = 0; i >= 0 && row < 4; i--, row++) {
            int index = i;
            var m = c.marks.get(i);
            drawn.add(addWidget(button("✖ " + m.name() + " (" + m.x() + " " + m.y() + " " + m.z() + ")",
                    x, top + 110 + row * 22, 314, () -> { c.marks.remove(index); rebuildWidgets(); })));
        }
    }

    private void addMark() {
        var p = minecraft.player;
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
        rebuildWidgets();
    }

    // ---------- виды кнопок ----------

    private Button button(String text, int x, int y, int w, Runnable action) {
        // вкладки слева стоят плотнее, чем карточки
        int tall = x == left + 8 ? 17 : 22;
        return Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, tall).build();
    }

    private void theme(String label, int color, int menu, int hud, int wing) {
        action(THEMES, label, () -> {
            Config c = Config.INSTANCE;
            c.color = color;
            c.menuTheme = menu;
            c.hudStyle = hud;
            c.wings = wing >= 0;
            if (wing >= 0) c.wingStyle = wing;
            Config.save();
            rebuildWidgets();
        });
    }

    private void action(int t, String label, Runnable run) {
        options.add(new Option(t, () -> label, (x, y, w) -> button(label, x, y, w, run)));
    }

    private void toggle(int t, String label, BooleanSupplier on, Runnable flip) {
        TOGGLES.put(label, on);
        options.add(new Option(t, () -> label, (x, y, w) -> {
            var b = button(label, x, y, w, flip);
            // после загрузки профиля INSTANCE другой, поэтому экран всегда пересобирается
            switches.put(b, on);
            return b;
        }));
    }

    private void cycle(int t, String label, String[] values, java.util.function.IntSupplier get,
                       java.util.function.IntConsumer set) {
        Supplier<String> text = () -> label + ": " + values[Math.floorMod(get.getAsInt(), values.length)];
        options.add(new Option(t, text, (x, y, w) -> button(text.get(), x, y, w, () -> {
            set.accept((Math.floorMod(get.getAsInt(), values.length) + 1) % values.length);
            rebuildWidgets();
        })));
    }

    private void slider(int t, String label, double min, double max, double start, DoubleConsumer set) {
        options.add(new Option(t, () -> label, (x, y, w) -> new Slider(x, y, w, (start - min) / (max - min)) {
            { updateMessage(); }
            @Override protected void updateMessage() {
                setMessage(Component.literal(label + ": " + String.format("%.2f", min + value * (max - min))));
            }
            @Override protected void applyValue() { set.accept(min + value * (max - min)); }
        }));
    }

    abstract static class Slider extends AbstractSliderButton {
        Slider(int x, int y, int w, double start) { super(x, y, w, 22, Component.empty(), start); }
        double progress() { return value; }
    }

    // ---------- рисование ----------

    /** Только стандартные элементы экрана (поиск), без оформления этого меню. */
    void renderWidgets(GuiGraphics g, int mouseX, int mouseY, float delta) { super.render(g, mouseX, mouseY, delta); }

    static MenuScreen open() { return new ClickGui(); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Config c = Config.INSTANCE;
        opened += (1 - opened) * (c.menuAnim ? Math.min(1f, delta * 0.35f) : 1);
        int theme = look();
        int alpha = (int) (c.menuOpacity * 255) << 24;
        int accent = UI.accent(), soft = accent & 0xFFFFFF;
        int grow = Math.round((1 - opened) * 14);
        g.pose().pushMatrix();
        g.pose().translate(0, (1 - opened) * 40); // меню выплывает снизу
        if (glass()) Glass.menu(g, left, top, W, H, accent, (float) c.menuOpacity, c.menuAnim);
        else if (look() >= 8) MenuArt.panel(g, look(), left, top, W, H, c.menuAnim);
        else if (depth()) depthPanel(g, mouseX, mouseY, delta);
        else if (winter()) winterPanel(g, mouseX, mouseY, delta);
        else if (frost()) frostPanel(g, c.menuAnim);
        else {
        if (theme == 2) // толщина панели
            for (int i = 6; i > 0; i--)
                UI.round(g, left + i, top + i, W, H, 0xFF000000 | (0x05050A + (6 - i) * 0x040406));
        if (theme == 3) // свечение
            for (int i = 6; i > 0; i--)
                UI.round(g, left - i, top - i, W + i * 2, H + i * 2, ((7 - i) * 14) << 24 | soft);
        else UI.round(g, left - 1 + grow, top - 1 + grow, W + 2 - grow * 2, H + 2 - grow * 2,
                (theme == 1 ? 0x70FFFFFF : 0x50000000 | soft));
        UI.round(g, left + grow, top + grow, W - grow * 2, H - grow * 2,
                alpha | (theme == 1 ? 0x3A4458 : theme == 2 ? 0x1C1C2A : theme == 3 ? 0x05050A : 0x0C0C14));
        if (theme == 4) { // северное сияние: две цветные волны
            double t = c.menuAnim ? System.currentTimeMillis() / 4000.0 : 0;
            for (int x = 4; x < W - 4; x += 4) {
                int rgb = java.awt.Color.HSBtoRGB((float) (0.5 + 0.22 * Math.sin(t + x / 90.0)), 0.75f, 1f) & 0xFFFFFF;
                int tall = 70 + (int) (35 * Math.sin(t * 2 + x / 40.0));
                g.fillGradient(left + x, top + 3, left + x + 4, top + 3 + tall, 0x50000000 | rgb, rgb);
            }
        }
        frame(g, c.menuAnim);
        UI.round(g, left + 4, top + 4, 82, H - 8, theme == 1 ? 0x22FFFFFF : 0x60202030);
        if (theme == 1) { // блики на стекле
            g.fillGradient(left + 2, top + 2, left + W - 2, top + 70, 0x30FFFFFF, 0x00FFFFFF);
            g.fill(left + 3, top + 1, left + W - 3, top + 2, 0x80FFFFFF);
        }
        g.fillGradient(left + 90, top + 4, left + W - 4, top + 30, 0x55000000 | soft, soft);
        }
        if (glass()) Glass.logo(g, font, left + 9, top + 9, accent);
        else {
            int letter = left + 14;
            double hueTime = c.menuAnim ? System.currentTimeMillis() / 1500.0 : 0;
            for (int i = 0; i < "Nori Visuals".length(); i++) {
                String ch = "§l" + "Nori Visuals".charAt(i);
                float mixed = (float) (0.5 + 0.5 * Math.sin(hueTime + i * 0.5));
                g.drawString(font, ch, letter, top + 13, UI.mix(accent, UI.shift(accent), mixed), false);
                letter += font.width(ch);
            }
        }
        String heading = "§l" + (query.isBlank() ? TABS[tab] : "Найдено");
        if (glass()) Glass.text(g, font, heading, left + 96, top + 13);
        else g.drawString(font, heading, left + 96, top + 13, 0xFFFFFFFF, false);

        if (c.menuAnim && !frost() && !depth() && !glass() && look() != 11) {
            double time = System.currentTimeMillis() / 1000.0;
            // искры медленно поднимаются за карточками
            for (int i = 0; i < 24; i++) {
                int px = left + 92 + (i * 53) % (W - 100);
                double rise = (time * (6 + i % 5) + i * 31) % (H - 40);
                int py = top + H - 6 - (int) rise;
                int fade = (int) (90 * (1 - rise / (H - 40)));
                g.fill(px, py, px + 1 + i % 2, py + 1 + i % 2, fade << 24 | soft);
            }
            // блик бежит по верхней кромке
            int shine = left + 90 + (int) (time * 90 % (W - 140));
            g.fillGradient(shine, top + 29, shine + 46, top + 31, 0xFF000000 | soft, soft);
        }
        if (!frost() && !depth() && !glass()) g.fill(left + 94, top + 30, left + W - 10, top + 31, 0x50000000 | soft);

        super.render(g, mouseX, mouseY, delta);
        if (winter()) garland(g, c.menuAnim);

        if (slideTab != tab) { slideTab = tab; slide = c.menuAnim ? 1 : 0; }
        slide += (0 - slide) * Math.min(1f, delta * 0.3f);

        for (int i = 0; i < tabs.size(); i++) {
            var w = tabs.get(i);
            boolean active = i == tab && query.isBlank();
            float k = glow(w, active || w.isMouseOver(mouseX, mouseY), delta);
            if (depth())
                block(g, w.getX(), w.getY(), w.getWidth(), 14, k, active ? UI.mix(UI.accent(), 0xFF161A2A, 0.45f) : 0xFF2C3352,
                        0xFF10131F);
            else if (glass()) {
                if (active) Glass.pane(g, w.getX(), w.getY(), w.getWidth(), 16, 7, 0x60000000 | (UI.accent() & 0xFFFFFF));
                else if (k > 0.05f) Glass.round(g, w.getX(), w.getY(), w.getWidth(), 16, 7, (int) (k * 40) << 24 | 0xFFFFFF);
            }
            else if (!frost()) UI.round(g, w.getX(), w.getY(), w.getWidth(), 17, ((int) (k * (active ? 90 : 45)) << 24) | soft);
            if (active && !frost() && !depth() && !glass()) g.fill(w.getX(), w.getY() + 3, w.getX() + 2, w.getY() + 14, accent);
            label(g, ICONS[i] + " " + (winter() ? "§l" : "") + TABS[i], w.getX() + 7 + Math.round(k * 3), w.getY() + (depth() ? 3 - Math.round(k * 2) : 5),
                    active ? 0xFFFFFFFF : frost() || glass() ? 0xFFD4E8F6 : 0xFF9A9AAE, false, frost() || glass());
            if (active && frost()) g.fill(w.getX() + 7, w.getY() + 15, w.getX() + 62, w.getY() + 16, 0xFFBDEBFF);
        }
        // карточки выезжают при смене вкладки
        g.pose().pushMatrix();
        g.pose().translate(slide * 24, 0);
        int order = 0;
        for (var w : drawn) {
            g.pose().pushMatrix();
            g.pose().translate(slide * 6 * order++, 0); // карточки въезжают по очереди
            card(g, w, mouseX, mouseY, delta);
            var icon = iconOf.get(w);
            if (icon != null) g.renderItem(icon, w.getX() + 2, w.getY() + 3);
            if (tab != FAV && c.favorites.contains(keyOf.getOrDefault(w, "")))
                g.drawString(font, "♥", w.getX() + w.getWidth() - 6, w.getY() - 2, 0xFFFF6F91);
            g.pose().popMatrix();
        }
        for (var w : gears) card(g, w, mouseX, mouseY, delta);
        g.pose().popMatrix();

        footer(g, mouseX, mouseY);
        // сколько переключателей на странице включено
        if (!switches.isEmpty()) {
            long on = switches.values().stream().filter(BooleanSupplier::getAsBoolean).count();
            g.drawString(font, on + "/" + switches.size(), left + 196, top + 13, 0xFF9A9AAE);
        }
        boolean preview = query.isBlank() && tab == COSMETIC;
        if (preview) preview(g, mouseX, mouseY);
        if (query.isBlank() && tab == MARKS) {
            g.drawString(font, "Ивенты из чата:", left + 96, top + 202, 0xFFFFFF55);
            var last = More.events.peekFirst();
            g.drawString(font, last == null ? "пока нет" : font.plainSubstrByWidth(last, 308),
                    left + 96, top + 214, 0xFFFFFFFF);
        } else {
            if (drawn.isEmpty()) g.drawCenteredString(font, tab == FAV && query.isBlank() ? "Правая кнопка по функции добавит её сюда" : "Ничего не найдено", left + 251, top + 100, 0xFF9A9AAE);
            if (total > ROWS) {
                int track = ROWS * 27 - 5, bar = track * ROWS / total;
                int y = top + 36 + (track - bar) * scroll / (total - ROWS);
                g.fill(left + W - 7, y, left + W - 5, y + bar, accent);
            }
        }
        tooltip(g, mouseX, mouseY);
        g.pose().popMatrix();
    }

    private void tooltip(GuiGraphics g, int mouseX, int mouseY) {
        AbstractWidget over = null;
        for (var w : drawn) if (w.isMouseOver(mouseX, mouseY)) over = w;
        if (over != hovered) { hovered = over; hoveredAt = System.currentTimeMillis(); }
        if (over == null || System.currentTimeMillis() - hoveredAt < 500) return;
        String key = keyOf.get(over);
        if (key == null) return;
        String first = MenuArt.HINTS.getOrDefault(key, key);
        String second = Config.INSTANCE.favorites.contains(key) ? "ПКМ: убрать из избранного" : "ПКМ: в избранное";
        int wide = Math.max(font.width(first), font.width(second)) + 8;
        int x = Math.min(mouseX + 8, width - wide - 2), y = Math.min(mouseY + 10, height - 26);
        g.nextStratum(); // поверх значков
        UI.round(g, x, y, wide, 24, 0xF0101018);
        g.drawString(font, first, x + 4, y + 3, 0xFFFFFFFF);
        g.drawString(font, second, x + 4, y + 13, 0xFF9A9AAE);
    }

    static final java.util.Map<String, String> HINTS = java.util.Map.ofEntries(
            java.util.Map.entry("GPS", "Карточка с координатами и направлением"),
            java.util.Map.entry("Стрелка GPS", "V — метка, куда смотришь; H — к ивенту"),
            java.util.Map.entry("Arrows", "Видимые игроки и полоса локатора"),
            java.util.Map.entry("Плавные чанки, сек", "Новые участки мира появляются плавно"),
            java.util.Map.entry("FPS: слабый ПК", "Уменьшает дальность и частицы в настройках игры"),
            java.util.Map.entry("Турбо FPS", "Трава, частицы, листва и мелочь. Дальность не меняется"),
            java.util.Map.entry("Крылья", "Видны только тебе, смотри через F5"),
            java.util.Map.entry("Подписи меток", "Название и расстояние прямо над точкой"),
            java.util.Map.entry("Дрон при победе", "На побеждённого пикирует дрон. Видишь только ты"),
            java.util.Map.entry("Быстрый сундук", "Shift + веди мышью по вещам — они переложатся"),
            java.util.Map.entry("Копировать код настроек", "Поделись своим HUD с другом"));

    // цвета плавно бегут по контуру панели
    private void frame(GuiGraphics g, boolean moving) {
        double t = moving ? System.currentTimeMillis() / 5000.0 : 0;
        int around = 2 * (W + H);
        for (int d = 0; d < around; d += 4) {
            float hue = (float) (0.52 + 0.18 * Math.sin((d / (double) around + t) * Math.PI * 2));
            int col = 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.7f, 1f);
            if (d < W) g.fill(left + d, top - 2, left + Math.min(W, d + 4), top, col);
            else if (d < W + H) g.fill(left + W, top + d - W, left + W + 2, top + Math.min(H, d - W + 4), col);
            else if (d < 2 * W + H) {
                int x = left + W - (d - W - H);
                g.fill(Math.max(left, x - 4), top + H, x, top + H + 2, col);
            } else {
                int y = top + H - (d - 2 * W - H);
                g.fill(left - 2, Math.max(top, y - 4), left, y, col);
            }
        }
    }

    private static float textSize() { return (float) Config.INSTANCE.menuText; }

    /** Надпись меню в выбранном размере; y — как у обычной строки, центр строки не смещается. */
    private void label(GuiGraphics g, String text, int x, int y, int color, boolean centered, boolean shadow) {
        g.pose().pushMatrix();
        g.pose().translate(x, y + 4);
        if (glass()) text = "§l" + text;
        float size = centered ? Math.min(textSize(), 146f / font.width(text)) : textSize(); // не шире плитки
        g.pose().scale(size, size);
        int from = centered ? -font.width(text) / 2 : 0;
        if (glass()) Glass.text(g, font, text, from, -4);
        else g.drawString(font, text, from, -4, color, shadow);
        g.pose().popMatrix();
    }

    private void footer(GuiGraphics g, int mouseX, int mouseY) {
        int y = top + H + 5;
        if (y + 14 > height) return;
        String text = "Значок ⚙ открывает настройки блока";
        for (var w : drawn)
            if (w.isMouseOver(mouseX, mouseY)) {
                String label = w.getMessage().getString().split(":")[0];
                text = HINTS.getOrDefault(w.getMessage().getString(), HINTS.getOrDefault(label, label));
            }
        int half = Math.round(font.width(text) * textSize()) / 2 + 8;
        if (!frost()) UI.round(g, width / 2 - half, y, half * 2, 14, 0xD0101018);
        label(g, text, width / 2, y + 3, 0xFFCCCCDD, true, true);
    }

    private float glow(AbstractWidget w, boolean on, float delta) {
        float now = glow.getOrDefault(w, 0f);
        now += ((on ? 1 : 0) - now) * Math.min(1f, delta * 0.5f);
        glow.put(w, now);
        return now;
    }

    private void card(GuiGraphics g, AbstractWidget w, int mouseX, int mouseY, float delta) {
        int accent = UI.accent(), soft = accent & 0xFFFFFF;
        int x = w.getX(), y = w.getY(), wide = w.getWidth();
        float k = glow(w, w.isMouseOver(mouseX, mouseY), delta);
        if (glass()) {
            glassCard(g, w, k, delta);
            return;
        }
        y -= Math.round(k * (depth() ? 2 : 1));
        if (depth()) {
            var state = switches.get(w);
            boolean active = state != null && state.getAsBoolean();
            y += Math.round(k * 2);
            block(g, x, y, wide, 20, k, active ? UI.mix(accent, 0xFF1C2136, 0.68f) : 0xFF2A3150,
                    active ? UI.mix(accent, 0xFF05060C, 0.55f) : 0xFF151A2C);
            y -= Math.round(k * 2);
        } else {
        if (frost()) {
            frostCard(g, w, k, delta);
            return;
        }
        UI.round(g, x - 1, y - 1, wide + 2, 24, ((int) (k * 150) << 24) | soft);
        int theme = look();
        if (theme == 1) {
            UI.round(g, x, y, wide, 22, 0x26FFFFFF);
            g.fill(x + 3, y, x + wide - 3, y + 1, 0x55FFFFFF);
        } else if (theme == 2) {
            UI.round(g, x + 2, y + 3, wide, 22, 0xFF05050A);
            UI.round(g, x, y, wide, 22, k > 0.5f ? 0xFF34344C : 0xFF29293C);
            g.fill(x + 2, y, x + wide - 2, y + 1, 0xFF55557A);
            g.fill(x + 2, y + 21, x + wide - 2, y + 22, 0xFF14141F);
        } else if (theme == 4) {
            UI.round(g, x, y, wide, 22, 0xB0101522);
            g.fill(x + 3, y, x + wide - 3, y + 1, 0x70000000 | soft);
        } else if (theme == 3) {
            UI.round(g, x, y, wide, 22, 0x90000000 | soft);
            UI.round(g, x + 1, y + 1, wide - 2, 20, 0xFF08080F);
        } else if (theme == 10) {
            UI.round(g, x, y, wide, 22, 0xC0000000 | soft);
            UI.round(g, x + 1, y + 1, wide - 2, 20, 0xFF0A0A12);
        } else if (theme == 11) {
            UI.round(g, x, y, wide, 22, k > 0.5f ? 0xFF353B49 : 0xFF272C37);
        } else UI.round(g, x, y, wide, 22, 0xFF1A1A27);
        }
        String text = w.getMessage().getString();
        var on = switches.get(w);
        int pad = iconOf.containsKey(w) ? 17 : 0;
        if (on != null && on.getAsBoolean() && !depth()) {
            g.fillGradient(x + 2, y + 1, x + wide - 2, y + 21, 0x30000000 | soft, soft);
            g.fill(x, y + 4, x + 2, y + 18, accent);
        }
        if (w instanceof Slider slider) {
            g.fill(x + 5, y + 17, x + wide - 5, y + 19, 0xFF303044);
            int to = x + 5 + (int) ((wide - 10) * slider.progress());
            g.fill(x + 5, y + 17, to, y + 19, accent);
            UI.round(g, to - 2, y + 15, 5, 6, 0xFFFFFFFF);
            label(g, text, x + pad + (wide - pad) / 2, y + 4, 0xFFFFFFFF, true, true);
        } else if (on != null) {
            float goal = on.getAsBoolean() ? 1 : 0;
            float now = anim.getOrDefault(w, goal);
            now += (goal - now) * Math.min(1f, delta * 0.6f);
            anim.put(w, now);
            float fit = Math.min(textSize(), (wide - 38f - pad) / font.width(text));
            g.pose().pushMatrix();
            g.pose().translate(x + 6 + pad, y + 11);
            g.pose().scale(fit, fit);
            g.drawString(font, text, 0, -4, 0xFFFFFFFF);
            g.pose().popMatrix();
            UI.round(g, x + wide - 28, y + 6, 22, 10, goal == 1 ? accent : 0xFF45455C);
            UI.round(g, x + wide - 27 + Math.round(now * 12), y + 7, 8, 8, goal == 1 ? 0xFF101018 : 0xFFFFFFFF);
        } else {
            label(g, text, x + pad + (wide - pad) / 2, y + 7, 0xFFFFFFFF, true, true);
        }
    }

    // стеклянная плитка: светлеет под мышью, включённая подкрашена акцентом
    private void glassCard(GuiGraphics g, AbstractWidget w, float k, float delta) {
        int x = w.getX(), y = w.getY() - Math.round(k), wide = w.getWidth();
        int soft = UI.accent() & 0xFFFFFF;
        var on = switches.get(w);
        boolean active = on != null && on.getAsBoolean();
        int alpha = 0x1C + (int) (k * 0x20);
        Glass.pane(g, x, y, wide, 22, 8, active ? (alpha + 0x1E) << 24 | soft : alpha << 24 | 0xFFFFFF);
        String text = w.getMessage().getString();
        int pad = iconOf.containsKey(w) ? 17 : 0;
        if (w instanceof Slider slider) {
            label(g, text, x + pad + (wide - pad) / 2, y + 4, 0xFFFFFFFF, true, true);
            int to = x + 8 + (int) ((wide - 16) * slider.progress());
            Glass.round(g, x + 8, y + 16, wide - 16, 3, 1, 0x50FFFFFF);
            Glass.round(g, x + 8, y + 16, Math.max(3, to - x - 8), 3, 1, 0xFF000000 | soft);
            Glass.round(g, to - 3, y + 14, 7, 7, 3, 0xFFFFFFFF);
        } else if (on != null) {
            float goal = active ? 1 : 0;
            float now = anim.getOrDefault(w, goal);
            now += (goal - now) * Math.min(1f, delta * 0.6f);
            anim.put(w, now);
            String bold = "§l" + text;
            float fit = Math.min(textSize(), (wide - 36f - pad) / font.width(bold));
            g.pose().pushMatrix();
            g.pose().translate(x + 5 + pad, y + 11);
            g.pose().scale(fit, fit);
            Glass.text(g, font, bold, 0, -4);
            g.pose().popMatrix();
            Glass.round(g, x + wide - 28, y + 5, 23, 12, 6, active ? 0xE0000000 | soft : 0x50FFFFFF);
            Glass.round(g, x + wide - 27 + Math.round(now * 11), y + 6, 10, 10, 5, 0xFFFFFFFF);
        } else {
            label(g, text, x + pad + (wide - pad) / 2, y + 7, 0xFFFFFFFF, true, true);
        }
    }

    // без прямоугольников: крупный текст прямо на стекле
    private void frostCard(GuiGraphics g, AbstractWidget w, float k, float delta) {
        int x = w.getX(), y = w.getY(), wide = w.getWidth();
        String text = (winter() ? "§l" : "") + w.getMessage().getString();
        var on = switches.get(w);
        int color = k > 0.5f ? 0xFFFFFFFF : 0xFFEAF6FF;
        int pad = iconOf.containsKey(w) ? 17 : 0;
        float room = (on != null ? wide - 34f : wide - 6f) - pad;
        float fit = Math.min(textSize(), room / font.width(text));
        boolean slider = w instanceof Slider;
        g.pose().pushMatrix();
        g.pose().translate(on != null ? x + 4 + pad : x + pad + (wide - pad) / 2f, y + (slider ? 8 : 11));
        g.pose().scale(fit, fit);
        g.drawString(font, text, on != null ? 0 : -font.width(text) / 2, -4, color);
        g.pose().popMatrix();
        if (slider) {
            int to = x + 5 + (int) ((wide - 10) * ((Slider) w).progress());
            g.fill(x + 5, y + 18, x + wide - 5, y + 19, 0x60FFFFFF);
            g.fill(x + 5, y + 17, to, y + 19, 0xFFBDEBFF);
            UI.round(g, to - 2, y + 15, 5, 6, 0xFFFFFFFF);
        } else if (on != null) {
            float goal = on.getAsBoolean() ? 1 : 0;
            float now = anim.getOrDefault(w, goal);
            now += (goal - now) * Math.min(1f, delta * 0.6f);
            anim.put(w, now);
            UI.round(g, x + wide - 26, y + 6, 22, 10, goal == 1 ? 0xE09FE0FF : 0x50FFFFFF);
            UI.round(g, x + wide - 25 + Math.round(now * 12), y + 7, 8, 8, 0xFFFFFFFF);
        }
        if (k > 0.05f) { // тонкая ледяная черта под тем, на что навели
            int half = (int) (wide / 2f * k);
            g.fill(x + wide / 2 - half, y + 22, x + wide / 2 + half, y + 23, 0xC0DDF6FF);
        }
    }

    // какую косметику показывать на картинке: ту, на чью кнопку навели
    private int shownKind;

    private void preview(GuiGraphics g, int mouseX, int mouseY) {
        for (var w : drawn) {
            if (!w.isMouseOver(mouseX, mouseY)) continue;
            String label = w.getMessage().getString();
            if (label.startsWith("Крылья") || label.contains("крыл")) shownKind = 0;
            else if (label.startsWith("Маска")) shownKind = 1;
            else if (label.startsWith("Шапка")) shownKind = 2;
            else if (label.startsWith("Рюкзак")) shownKind = 3;
            else if (label.startsWith("Очки")) shownKind = 6;
            else if (label.startsWith("Шарф")) shownKind = 7;
            else if (label.startsWith("Хвост")) shownKind = 8;
        }
        Config c = Config.INSTANCE;
        boolean pointing = false;
        for (var w : drawn) {
            String k = keyOf.getOrDefault(w, "");
            if (w.isMouseOver(mouseX, mouseY) && java.util.List.of("Крылья", "Вид крыльев", "Маска", "Шапка", "Рюкзак",
                    "Очки", "Шарф", "Хвост").contains(k)) pointing = true;
        }
        if (!pointing && minecraft.player != null) {
            int px = left + 300, py = top + 40;
            UI.round(g, px, py, 108, 186, 0xFF1A1A27);
            g.drawCenteredString(font, "Твой образ", px + 54, py + 6, UI.accent());
            net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(
                    g, px + 2, py + 18, px + 106, py + 172, 55, 0.0625f, mouseX, mouseY, minecraft.player);
            g.drawCenteredString(font, "Спина: F5", px + 54, py + 174, 0xFF9A9AAE);
            return;
        }
        String kind = "wings", id, name;
        switch (shownKind) {
            case 1 -> { kind = "mask"; int i = Math.floorMod(c.mask, GearLayer.MASKS.length);
                id = GearLayer.MASK_ID[i]; name = "Маска: " + GearLayer.MASKS[i]; }
            case 2 -> { kind = "hat"; int i = Math.floorMod(c.hat, GearLayer.HATS.length);
                id = GearLayer.HAT_ID[i]; name = "Шапка: " + GearLayer.HATS[i]; }
            case 3 -> { kind = "pack"; int i = Math.floorMod(c.backpack, GearLayer.PACKS.length);
                id = GearLayer.PACK_ID[i]; name = "Рюкзак: " + GearLayer.PACKS[i]; }
            case 6 -> { kind = "glasses"; int i = Math.floorMod(c.glasses, GearLayer.GLASSES.length);
                id = GearLayer.GLASSES_ID[i]; name = "Очки: " + GearLayer.GLASSES[i]; }
            case 7 -> { kind = "scarf"; int i = Math.floorMod(c.scarf, GearLayer.SCARVES.length);
                id = GearLayer.SCARF_ID[i]; name = "Шарф: " + GearLayer.SCARVES[i]; }
            case 8 -> { kind = "tail"; int i = Math.floorMod(c.tail, GearLayer.TAILS.length);
                id = GearLayer.TAIL_ID[i]; name = "Хвост: " + GearLayer.TAILS[i]; }
            default -> { int i = Math.floorMod(c.wingStyle, Skins.WINGS.length);
                id = WingsLayer.FILES[i]; name = "Крылья: " + Skins.WINGS[i]; }
        }
        int x = left + 300, y = top + 40;
        UI.round(g, x, y, 108, 150, 0xFF1A1A27);
        float fit = Math.min(1f, 102f / font.width(name));
        g.pose().pushMatrix();
        g.pose().translate(x + 54, y + 10);
        g.pose().scale(fit, fit);
        g.drawString(font, name, -font.width(name) / 2, -4, UI.accent());
        g.pose().popMatrix();
        // сначала персонаж, поверх него выбранная вещь
        String base = switch (kind) {
            case "mask", "hat", "glasses", "scarf" -> "head";
            case "pack" -> "back";
            case "tail" -> "side";
            default -> kind;
        };
        g.blit(RenderPipelines.GUI_TEXTURED, GearLayer.picture("base_" + base), x + 6, y + 17, 0, 0, 96, 120, 96, 120);
        if (id != null)
            g.blit(RenderPipelines.GUI_TEXTURED, GearLayer.picture(kind + "_" + id), x + 6, y + 17, 0, 0, 96, 120, 96, 120);
        g.drawCenteredString(font, "В игре: F5", x + 54, y + 138, 0xFF9A9AAE);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (total > ROWS) {
            int next = Math.max(0, Math.min(total - ROWS, scroll - (int) Math.signum(sy)));
            if (next != scroll) { scroll = next; rebuildWidgets(); }
            return true;
        }
        return super.mouseScrolled(x, y, sx, sy);
    }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean isPauseScreen() { return false; }

    // перетаскивание HUD: выбери блок кнопкой и тяни мышью
    static class Drag extends Screen {
        private int target;
        Drag() { super(Component.literal("Двигать HUD")); }

        @Override
        protected void init() {
            String[] names = {"FPS/таймер", "Метки", "Клавиши"};
            for (int i = 0; i < 3; i++) {
                int t = i;
                addRenderableWidget(Button.builder(Component.literal((t == target ? "» " : "") + names[i]),
                        b -> { target = t; rebuildWidgets(); }).bounds(width / 2 - 150 + i * 100, height / 2, 98, 20).build());
            }
            addRenderableWidget(Button.builder(Component.literal("Сбросить"), b -> {
                Config c = Config.INSTANCE;
                c.infoX = c.infoY = c.marksX = c.marksY = c.keysX = c.keysY = 0;
            }).bounds(width / 2 - 50, height / 2 + 24, 100, 20).build());
        }

        @Override
        public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
            Config c = Config.INSTANCE;
            if (target == 0) { c.infoX += (float) dx; c.infoY += (float) dy; }
            else if (target == 1) { c.marksX += (float) dx; c.marksY += (float) dy; }
            else { c.keysX += (float) dx; c.keysY += (float) dy; }
            return true;
        }

        @Override
        public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {}

        @Override
        public void removed() { Config.save(); }

        @Override
        public boolean isPauseScreen() { return false; }
    }
}
