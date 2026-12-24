package dev.eventhud;

import java.util.function.DoubleConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    private static final String[] TABS = {"Руки", "Визуал", "Косметика", "Метки", "Ещё", "HUD", "Плюс", "Стиль", "Скины", "Клиент"};
    private static int tab;
    private EditBox name, coords;
    private int left, top, n;
    private final java.util.List<AbstractWidget> drawn = new java.util.ArrayList<>();
    private final java.util.Map<AbstractWidget, Boolean> switches = new java.util.HashMap<>();
    private static final java.util.Map<String, Float> anim = new java.util.HashMap<>();

    public MenuScreen() { super(Component.literal("EventHUD")); }

    @Override
    protected void init() {
        Config c = Config.INSTANCE;
        drawn.clear();
        switches.clear();
        left = width / 2 - 120;
        top = Math.max(2, height / 2 - 115);
        for (int i = 0; i < TABS.length; i++) {
            int t = i;
            add(TABS[i], left - 78, top + 27 + i * 20, 70, () -> { tab = t; rebuildWidgets(); });
        }
        n = 0;
        if (tab == 0) {
            slider("Правая X", -1, 1, c.rightX, v -> c.rightX = v);
            slider("Левая X", -1, 1, c.leftX, v -> c.leftX = v);
            slider("Правая Y", -1, 1, c.rightY, v -> c.rightY = v);
            slider("Левая Y", -1, 1, c.leftY, v -> c.leftY = v);
            slider("Правая Z", -1, 1, c.rightZ, v -> c.rightZ = v);
            slider("Левая Z", -1, 1, c.leftZ, v -> c.leftZ = v);
            slider("Скорость взмаха", 0.25, 3, c.swingSpeed, v -> c.swingSpeed = v);
            slider("Размер меча", 0.5, 2, c.swordSize, v -> c.swordSize = v);
            toggle("Статичные руки", c.staticHands, () -> c.staticHands = !c.staticHands);
            toggle("Без взмаха", c.noSwing, () -> c.noSwing = !c.noSwing);
            toggle("Без смены предмета", c.noEquip, () -> c.noEquip = !c.noEquip);
        } else if (tab == 1) {
            slider("Яркость", 0, 10, c.brightness, v -> c.brightness = v);
            slider("Сила зума", 1.5, 8, c.zoomPower, v -> c.zoomPower = v);
            toggle("Плавный зум", c.smoothZoom, () -> c.smoothZoom = !c.smoothZoom);
            toggle("Свой прицел", c.crosshair, () -> c.crosshair = !c.crosshair);
            cell("Прицел: " + Extras.STYLES[c.crosshairStyle],
                    () -> { c.crosshairStyle = (c.crosshairStyle + 1) % Extras.STYLES.length; rebuildWidgets(); });
            toggle("Автоспринт", c.autoSprint, () -> c.autoSprint = !c.autoSprint);
        } else if (tab == 5) {
            toggle("Стрелки локатора", c.arrows, () -> c.arrows = !c.arrows);
            toggle("Компас", c.compass, () -> c.compass = !c.compass);
            toggle("Счётчики", c.counters, () -> c.counters = !c.counters);
            toggle("FPS и скорость", c.fps, () -> c.fps = !c.fps);
            toggle("CPS", c.cps, () -> c.cps = !c.cps);
            toggle("Таймер (B / N)", c.timer, () -> c.timer = !c.timer);
            slider("Таймер, мин", 0, 60, c.timerMinutes, v -> c.timerMinutes = (int) Math.round(v));
            toggle("Прочность", c.armor, () -> c.armor = !c.armor);
            toggle("Сигнал брони", c.armorWarn, () -> c.armorWarn = !c.armorWarn);
            toggle("Клавиши", c.keys, () -> c.keys = !c.keys);
            toggle("Таймеры зелий", c.effects, () -> c.effects = !c.effects);
            toggle("Часы", c.clock, () -> c.clock = !c.clock);
            cell("Двигать HUD", () -> minecraft.setScreen(new Drag()));
        } else if (tab == 6) {
            toggle("Низкое здоровье", c.lowHp, () -> c.lowHp = !c.lowHp);
            toggle("Отметка удара", c.hitMarker, () -> c.hitMarker = !c.hitMarker);
            toggle("Имя блока", c.blockName, () -> c.blockName = !c.blockName);
            toggle("Коорд. Незера", c.netherCoords, () -> c.netherCoords = !c.netherCoords);
            toggle("Свободные слоты", c.freeSlots, () -> c.freeSlots = !c.freeSlots);
            toggle("Статистика", c.session, () -> c.session = !c.session);
        } else if (tab == 7) {
            cell("Обводка: " + Outline.NAMES[c.outline],
                    () -> { c.outline = (c.outline + 1) % Outline.NAMES.length; rebuildWidgets(); });
            slider("Толщина", 0.5, 4, c.outlineWidth, v -> c.outlineWidth = v);
            toggle("Комбо", c.combo, () -> c.combo = !c.combo);
            toggle("Дальность удара", c.reach, () -> c.reach = !c.reach);
            cell("Буст FPS", () -> {
                var o = minecraft.options;
                o.entityShadows().set(false);
                o.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
                o.biomeBlendRadius().set(0);
                o.save();
            });
        } else if (tab == 2) {
            toggle("Нимб", c.halo, () -> c.halo = !c.halo);
            toggle("След", c.trail, () -> c.trail = !c.trail);
            toggle("Крылья", c.wings, () -> c.wings = !c.wings);
            toggle("Огонь меча", c.swordFx, () -> c.swordFx = !c.swordFx);
            toggle("След меча", c.swordTrail, () -> c.swordTrail = !c.swordTrail);
            String[] colors = {"белый", "голубой", "красный", "зелёный", "розовый", "золотой"};
            cell("Цвет: " + colors[c.color], () -> { c.color = (c.color + 1) % colors.length; rebuildWidgets(); });
        } else if (tab == 4) {
            toggle("Маяк на метке", c.beacon, () -> c.beacon = !c.beacon);
            toggle("Метка смерти", c.deathMark, () -> c.deathMark = !c.deathMark);
            String[] profiles = {"PvP", "Ивент", "Стройка"};
            for (int i = 0; i < 3; i++) {
                String id = profiles[i];
                add("Сохр. " + id, left + 5 + i * 104, top + 116, 102, () -> Config.saveProfile(id));
                add("Вкл. " + id, left + 5 + i * 104, top + 138, 102, () -> { Config.loadProfile(id); rebuildWidgets(); });
            }
        } else if (tab == 8) {
            cell("Небо: " + Skins.SKY[Skins.skyIndex()],
                    () -> { c.sky = (Skins.skyIndex() + 1) % Skins.SKY.length; rebuildWidgets(); });
            int sword = Math.floorMod(c.swordSkin, Skins.SWORD.length);
            cell("Меч: " + Skins.SWORD[sword],
                    () -> { c.swordSkin = (sword + 1) % Skins.SWORD.length; rebuildWidgets(); });
            toggle("Крылья", c.wings, () -> c.wings = !c.wings);
            int wing = Math.floorMod(c.wingStyle, Skins.WINGS.length);
            cell("Вид: " + Skins.WINGS[wing],
                    () -> { c.wingStyle = (wing + 1) % Skins.WINGS.length; rebuildWidgets(); });
        } else if (tab == 9) {
            toggle("Присесть: вкл/выкл", c.toggleSneak, () -> c.toggleSneak = !c.toggleSneak);
            toggle("Без тряски урона", c.noHurtCam, () -> c.noHurtCam = !c.noHurtCam);
            toggle("Без огня на экране", c.noFire, () -> c.noFire = !c.noFire);
            toggle("Без дождя", c.noRain, () -> c.noRain = !c.noRain);
            toggle("Память (RAM)", c.ram, () -> c.ram = !c.ram);
            toggle("Уровень света", c.light, () -> c.light = !c.light);
            toggle("Адрес сервера", c.server, () -> c.server = !c.server);
        } else {
            name = addRenderableWidget(new EditBox(font, left + 5, top + 46, 153, 20, Component.literal("Название")));
            name.setHint(Component.literal("Название метки"));
            coords = addRenderableWidget(new EditBox(font, left + 162, top + 46, 153, 20, Component.literal("X Y Z")));
            coords.setHint(Component.literal("X Y Z (пусто = тут)"));
            add("+ Добавить метку", left + 5, top + 70, 310, this::addMark);
            // последние 6 меток, нажатие удаляет
            for (int i = c.marks.size() - 1, row = 0; i >= 0 && row < 6; i--, row++) {
                int index = i;
                var m = c.marks.get(i);
                add("✖ " + m.name() + " (" + m.x() + " " + m.y() + " " + m.z() + ")", left + 5, top + 94 + row * 22, 310,
                        () -> { c.marks.remove(index); rebuildWidgets(); });
            }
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

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        UI.round(g, left - 86, top, 411, 232, 0xE80E0E16);
        UI.round(g, left - 82, top + 4, 78, 224, 0xFF171722);
        g.drawString(font, "§lEventHUD", left - 74, top + 12, UI.accent(), false);
        g.drawString(font, "§l" + TABS[tab], left + 6, top + 12, 0xFFFFFFFF, false);
        g.fill(left + 5, top + 24, left + 315, top + 25, 0xFF2A2A3A);
        super.render(g, mouseX, mouseY, delta);
        restyle(g, mouseX, mouseY, delta);
        if (tab == 4) {
            g.drawString(font, "Ивенты из чата:", left + 6, top + 164, 0xFFFFFF55);
            int y = top + 176;
            for (String e : More.events) {
                g.drawString(font, font.plainSubstrByWidth(e, 308), left + 6, y, 0xFFFFFFFF);
                y += 10;
            }
        }
    }

    // все кнопки и ползунки рисуем сами
    private void restyle(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int accent = UI.accent();
        for (var w : drawn) {
            int x = w.getX(), y = w.getY(), wide = w.getWidth();
            boolean hover = mouseX >= x && mouseX < x + wide && mouseY >= y && mouseY < y + 20;
            String text = w.getMessage().getString();
            UI.round(g, x, y, wide, 20, hover ? 0xFF2E2E42 : 0xFF1D1D2A);
            if (x < left) {
                if (text.equals(TABS[tab])) g.fill(x, y + 3, x + 2, y + 17, accent);
                g.drawString(font, text, x + 8, y + 6, text.equals(TABS[tab]) ? 0xFFFFFFFF : 0xFF9090A0);
            } else if (w instanceof Slider slider) {
                g.fill(x + 3, y + 17, x + 3 + (int) ((wide - 6) * slider.progress()), y + 19, accent);
                g.drawCenteredString(font, text, x + wide / 2, y + 5, 0xFFFFFFFF);
            } else if (switches.containsKey(w)) {
                float goal = switches.get(w) ? 1 : 0;
                float now = anim.getOrDefault(text, goal);
                now += (goal - now) * Math.min(1f, delta * 0.6f);
                anim.put(text, now);
                g.drawString(font, text, x + 6, y + 6, 0xFFFFFFFF);
                UI.round(g, x + wide - 26, y + 5, 20, 10, goal == 1 ? accent : 0xFF45455C);
                UI.round(g, x + wide - 25 + Math.round(now * 10), y + 6, 8, 8, 0xFF101018);
            } else {
                g.drawCenteredString(font, text, x + wide / 2, y + 6, 0xFFFFFFFF);
            }
        }
    }

    private abstract static class Slider extends AbstractSliderButton {
        Slider(int x, int y, int w, int h, double start) { super(x, y, w, h, Component.empty(), start); }
        double progress() { return value; }
    }

    private void add(String text, int x, int y, int w, Runnable action) {
        drawn.add(addWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, 20).build()));
    }

    private void cell(String text, Runnable action) {
        add(text, left + 5 + (n % 2) * 157, top + 30 + (n / 2) * 22, 153, action);
        n++;
    }

    private void toggle(String text, boolean on, Runnable action) {
        cell(text, () -> { action.run(); rebuildWidgets(); });
        switches.put(drawn.get(drawn.size() - 1), on);
    }

    private void slider(String label, double min, double max, double start, DoubleConsumer set) {
        drawn.add(addWidget(new Slider(left + 5 + (n % 2) * 157, top + 30 + (n / 2) * 22, 153, 20,
                (start - min) / (max - min)) {
            { updateMessage(); }
            @Override protected void updateMessage() {
                setMessage(Component.literal(label + ": " + String.format("%.2f", min + value * (max - min))));
            }
            @Override protected void applyValue() { set.accept(min + value * (max - min)); }
        }));
        n++;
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
