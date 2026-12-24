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
    private static final String[] TABS = {"Руки", "Меч", "Визуал", "Косметика", "HUD", "Бой", "Клиент", "Метки", "Инфо"};
    private static final int HANDS = 0, SWORD = 1, VISUAL = 2, COSMETIC = 3, HUD = 4, FIGHT = 5, CLIENT = 6, MARKS = 7, INFO = 8;
    private static final int W = 416, H = 232, ROWS = 7;

    /** Одна настройка: вкладка, подпись (по ней идёт поиск) и как создать её кнопку. */
    private record Option(int tab, Supplier<String> label, Factory factory) {}
    private interface Factory { AbstractWidget create(int x, int y, int w); }

    private static int tab;
    private String query = "";
    private int scroll, left, top, total;
    private float opened;
    private EditBox search, name, coords;
    private final List<Option> options = new ArrayList<>();
    private final List<AbstractWidget> drawn = new ArrayList<>();
    private final List<AbstractWidget> tabs = new ArrayList<>();
    private final java.util.Map<AbstractWidget, BooleanSupplier> switches = new java.util.HashMap<>();
    private final java.util.Map<AbstractWidget, Float> anim = new java.util.HashMap<>();
    private final java.util.Map<AbstractWidget, Float> glow = new java.util.HashMap<>();

    public MenuScreen() { super(Component.literal("EventHUD")); }

    @Override
    protected void init() {
        drawn.clear();
        tabs.clear();
        switches.clear();
        anim.clear();
        glow.clear();
        left = width / 2 - W / 2;
        top = Math.max(2, height / 2 - H / 2);

        search = new EditBox(font, left + 236, top + 9, 170, 14, Component.literal("Поиск"));
        search.setHint(Component.literal("Поиск..."));
        search.setValue(query);
        search.setResponder(text -> {
            if (text.equals(query)) return;
            query = text;
            scroll = 0;
            rebuildWidgets();
        });
        addRenderableWidget(search);

        for (int i = 0; i < TABS.length; i++) {
            int t = i;
            tabs.add(addWidget(button(TABS[i], left + 8, top + 32 + i * 22, 74, () -> {
                tab = t;
                scroll = 0;
                query = "";
                rebuildWidgets();
            })));
        }

        fill();
        String find = query.trim().toLowerCase(java.util.Locale.ROOT);
        var shown = options.stream().filter(o -> find.isEmpty() ? o.tab() == tab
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
        }
        if (!query.isEmpty()) setFocused(search);
    }

    private void fill() {
        Config c = Config.INSTANCE;
        options.clear();
        slider(HANDS, "Правая X", -1, 1, c.rightX, v -> c.rightX = v);
        slider(HANDS, "Левая X", -1, 1, c.leftX, v -> c.leftX = v);
        slider(HANDS, "Правая Y", -1, 1, c.rightY, v -> c.rightY = v);
        slider(HANDS, "Левая Y", -1, 1, c.leftY, v -> c.leftY = v);
        slider(HANDS, "Правая Z", -1, 1, c.rightZ, v -> c.rightZ = v);
        slider(HANDS, "Левая Z", -1, 1, c.leftZ, v -> c.leftZ = v);
        toggle(HANDS, "Статичные руки", () -> c.staticHands, () -> c.staticHands = !c.staticHands);
        toggle(HANDS, "Без смены предмета", () -> c.noEquip, () -> c.noEquip = !c.noEquip);

        cycle(SWORD, "Анимация меча", Swords.NAMES, () -> c.swingStyle, i -> c.swingStyle = i);
        cycle(SWORD, "Скин меча", Skins.SWORD, () -> c.swordSkin, i -> c.swordSkin = i);
        slider(SWORD, "Скорость взмаха", 0.25, 3, c.swingSpeed, v -> c.swingSpeed = v);
        slider(SWORD, "Размер меча", 0.5, 2, c.swordSize, v -> c.swordSize = v);
        toggle(SWORD, "Парящий меч", () -> c.swordFloat, () -> c.swordFloat = !c.swordFloat);
        toggle(SWORD, "Без взмаха", () -> c.noSwing, () -> c.noSwing = !c.noSwing);
        toggle(SWORD, "Огонь меча", () -> c.swordFx, () -> c.swordFx = !c.swordFx);
        toggle(SWORD, "След меча", () -> c.swordTrail, () -> c.swordTrail = !c.swordTrail);

        slider(VISUAL, "Яркость", 0, 10, c.brightness, v -> c.brightness = v);
        slider(VISUAL, "Сила зума", 1.5, 8, c.zoomPower, v -> c.zoomPower = v);
        toggle(VISUAL, "Плавный зум", () -> c.smoothZoom, () -> c.smoothZoom = !c.smoothZoom);
        toggle(VISUAL, "Свой прицел", () -> c.crosshair, () -> c.crosshair = !c.crosshair);
        cycle(VISUAL, "Прицел", Extras.STYLES, () -> c.crosshairStyle, i -> c.crosshairStyle = i);
        cycle(VISUAL, "Небо", Skins.SKY, () -> c.sky, i -> c.sky = i);
        cycle(VISUAL, "Обводка блока", Outline.NAMES, () -> c.outline, i -> c.outline = i);
        slider(VISUAL, "Толщина обводки", 0.5, 4, c.outlineWidth, v -> c.outlineWidth = v);
        toggle(VISUAL, "Без тряски урона", () -> c.noHurtCam, () -> c.noHurtCam = !c.noHurtCam);
        toggle(VISUAL, "Без огня на экране", () -> c.noFire, () -> c.noFire = !c.noFire);
        toggle(VISUAL, "Без дождя", () -> c.noRain, () -> c.noRain = !c.noRain);

        toggle(COSMETIC, "Крылья", () -> c.wings, () -> c.wings = !c.wings);
        cycle(COSMETIC, "Вид крыльев", Skins.WINGS, () -> c.wingStyle, i -> c.wingStyle = i);
        slider(COSMETIC, "Размер крыльев", 0.5, 1.8, c.wingSize, v -> c.wingSize = v);
        toggle(COSMETIC, "Нимб", () -> c.halo, () -> c.halo = !c.halo);
        toggle(COSMETIC, "След за игроком", () -> c.trail, () -> c.trail = !c.trail);
        String[] colors = {"белый", "голубой", "красный", "зелёный", "розовый", "золотой"};
        cycle(COSMETIC, "Цвет меню", colors, () -> c.color, i -> c.color = i);

        toggle(HUD, "Стрелки локатора", () -> c.arrows, () -> c.arrows = !c.arrows);
        toggle(HUD, "Компас", () -> c.compass, () -> c.compass = !c.compass);
        toggle(HUD, "Счётчики предметов", () -> c.counters, () -> c.counters = !c.counters);
        toggle(HUD, "FPS и скорость", () -> c.fps, () -> c.fps = !c.fps);
        toggle(HUD, "CPS", () -> c.cps, () -> c.cps = !c.cps);
        toggle(HUD, "Прочность брони", () -> c.armor, () -> c.armor = !c.armor);
        toggle(HUD, "Клавиши", () -> c.keys, () -> c.keys = !c.keys);
        toggle(HUD, "Таймеры зелий", () -> c.effects, () -> c.effects = !c.effects);
        toggle(HUD, "Часы", () -> c.clock, () -> c.clock = !c.clock);
        toggle(HUD, "Сытость", () -> c.saturation, () -> c.saturation = !c.saturation);
        toggle(HUD, "Предмет в руке", () -> c.heldItem, () -> c.heldItem = !c.heldItem);
        toggle(HUD, "Имя блока", () -> c.blockName, () -> c.blockName = !c.blockName);
        toggle(HUD, "Коорд. Незера", () -> c.netherCoords, () -> c.netherCoords = !c.netherCoords);
        toggle(HUD, "Свободные слоты", () -> c.freeSlots, () -> c.freeSlots = !c.freeSlots);
        toggle(HUD, "Статистика", () -> c.session, () -> c.session = !c.session);
        action(HUD, "Двигать HUD", () -> minecraft.setScreen(new Drag()));

        toggle(FIGHT, "Заряд удара", () -> c.attackBar, () -> c.attackBar = !c.attackBar);
        toggle(FIGHT, "Перезарядка предмета", () -> c.itemCooldown, () -> c.itemCooldown = !c.itemCooldown);
        toggle(FIGHT, "Комбо", () -> c.combo, () -> c.combo = !c.combo);
        toggle(FIGHT, "Дальность удара", () -> c.reach, () -> c.reach = !c.reach);
        toggle(FIGHT, "Отметка удара", () -> c.hitMarker, () -> c.hitMarker = !c.hitMarker);
        toggle(FIGHT, "Низкое здоровье", () -> c.lowHp, () -> c.lowHp = !c.lowHp);
        toggle(FIGHT, "Сигнал брони", () -> c.armorWarn, () -> c.armorWarn = !c.armorWarn);
        toggle(FIGHT, "Сигнал голода", () -> c.hungerWarn, () -> c.hungerWarn = !c.hungerWarn);

        toggle(CLIENT, "Автоспринт", () -> c.autoSprint, () -> c.autoSprint = !c.autoSprint);
        toggle(CLIENT, "Присесть: вкл/выкл", () -> c.toggleSneak, () -> c.toggleSneak = !c.toggleSneak);
        toggle(CLIENT, "Память (RAM)", () -> c.ram, () -> c.ram = !c.ram);
        toggle(CLIENT, "Уровень света", () -> c.light, () -> c.light = !c.light);
        toggle(CLIENT, "Адрес сервера", () -> c.server, () -> c.server = !c.server);
        toggle(CLIENT, "Таймер (B / N)", () -> c.timer, () -> c.timer = !c.timer);
        slider(CLIENT, "Таймер, мин", 0, 60, c.timerMinutes, v -> c.timerMinutes = (int) Math.round(v));
        action(CLIENT, "Буст FPS", () -> {
            var o = minecraft.options;
            o.entityShadows().set(false);
            o.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
            o.biomeBlendRadius().set(0);
            o.save();
        });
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
        return Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, 22).build();
    }

    private void action(int t, String label, Runnable run) {
        options.add(new Option(t, () -> label, (x, y, w) -> button(label, x, y, w, run)));
    }

    private void toggle(int t, String label, BooleanSupplier on, Runnable flip) {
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

    private abstract static class Slider extends AbstractSliderButton {
        Slider(int x, int y, int w, double start) { super(x, y, w, 22, Component.empty(), start); }
        double progress() { return value; }
    }

    // ---------- рисование ----------

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        opened += (1 - opened) * Math.min(1f, delta * 0.35f);
        int accent = UI.accent(), soft = accent & 0xFFFFFF;
        int grow = Math.round((1 - opened) * 14);
        UI.round(g, left - 2 + grow, top - 2 + grow, W + 4 - grow * 2, H + 4 - grow * 2, 0x50000000 | soft);
        UI.round(g, left + grow, top + grow, W - grow * 2, H - grow * 2, 0xF20C0C14);
        UI.round(g, left + 4, top + 4, 82, H - 8, 0xFF14141F);
        g.fillGradient(left + 90, top + 4, left + W - 4, top + 30, 0x55000000 | soft, soft);
        g.drawString(font, "§lEventHUD", left + 14, top + 13, accent, false);
        g.drawString(font, "§l" + (query.isBlank() ? TABS[tab] : "Найдено"), left + 96, top + 13, 0xFFFFFFFF, false);

        super.render(g, mouseX, mouseY, delta);

        for (int i = 0; i < tabs.size(); i++) {
            var w = tabs.get(i);
            boolean active = i == tab && query.isBlank();
            float k = glow(w, active || w.isMouseOver(mouseX, mouseY), delta);
            UI.round(g, w.getX(), w.getY(), w.getWidth(), 20, ((int) (k * (active ? 90 : 45)) << 24) | soft);
            if (active) g.fill(w.getX(), w.getY() + 4, w.getX() + 2, w.getY() + 16, accent);
            g.drawString(font, TABS[i], w.getX() + 8 + Math.round(k * 3), w.getY() + 6,
                    active ? 0xFFFFFFFF : 0xFF9A9AAE, false);
        }
        for (var w : drawn) card(g, w, mouseX, mouseY, delta);

        boolean preview = query.isBlank() && tab == COSMETIC;
        if (preview) preview(g);
        if (query.isBlank() && tab == MARKS) {
            g.drawString(font, "Ивенты из чата:", left + 96, top + 202, 0xFFFFFF55);
            var last = More.events.peekFirst();
            g.drawString(font, last == null ? "пока нет" : font.plainSubstrByWidth(last, 308),
                    left + 96, top + 214, 0xFFFFFFFF);
        } else {
            if (drawn.isEmpty()) g.drawCenteredString(font, "Ничего не найдено", left + 251, top + 100, 0xFF9A9AAE);
            if (total > ROWS) {
                int track = ROWS * 27 - 5, bar = track * ROWS / total;
                int y = top + 36 + (track - bar) * scroll / (total - ROWS);
                g.fill(left + W - 7, y, left + W - 5, y + bar, accent);
            }
        }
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
        UI.round(g, x - 1, y - 1, wide + 2, 24, ((int) (k * 150) << 24) | soft);
        UI.round(g, x, y, wide, 22, 0xFF1A1A27);
        String text = w.getMessage().getString();
        var on = switches.get(w);
        if (w instanceof Slider slider) {
            g.fill(x + 5, y + 17, x + wide - 5, y + 19, 0xFF303044);
            int to = x + 5 + (int) ((wide - 10) * slider.progress());
            g.fill(x + 5, y + 17, to, y + 19, accent);
            UI.round(g, to - 2, y + 15, 5, 6, 0xFFFFFFFF);
            g.drawCenteredString(font, text, x + wide / 2, y + 4, 0xFFFFFFFF);
        } else if (on != null) {
            float goal = on.getAsBoolean() ? 1 : 0;
            float now = anim.getOrDefault(w, goal);
            now += (goal - now) * Math.min(1f, delta * 0.6f);
            anim.put(w, now);
            g.drawString(font, font.plainSubstrByWidth(text, wide - 36), x + 7, y + 7, 0xFFFFFFFF);
            UI.round(g, x + wide - 28, y + 6, 22, 10, goal == 1 ? accent : 0xFF45455C);
            UI.round(g, x + wide - 27 + Math.round(now * 12), y + 7, 8, 8, goal == 1 ? 0xFF101018 : 0xFFFFFFFF);
        } else {
            g.drawCenteredString(font, text, x + wide / 2, y + 7, 0xFFFFFFFF);
        }
    }

    // картинка выбранных крыльев
    private void preview(GuiGraphics g) {
        int x = left + 300, y = top + 40;
        UI.round(g, x, y, 108, 150, 0xFF1A1A27);
        var texture = WingsLayer.texture(Config.INSTANCE.wingStyle);
        g.drawCenteredString(font, Skins.WINGS[Math.floorMod(Config.INSTANCE.wingStyle, Skins.WINGS.length)],
                x + 54, y + 8, UI.accent());
        g.blit(RenderPipelines.GUI_TEXTURED, texture, x + 22, y + 36, 0, 0, 64, 64, 64, 64);
        g.drawCenteredString(font, "В игре: F5", x + 54, y + 128, 0xFF9A9AAE);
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
