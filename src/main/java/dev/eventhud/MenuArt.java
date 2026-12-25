package dev.eventhud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.Map;

/** Новые стили меню, значки функций и подсказки. Всё рисуется кодом, картинок нет. */
class MenuArt {
    /** 8 — космос, 9 — сакура, 10 — ночной неон, 11 — чистый. */
    static void panel(GuiGraphics g, int look, int left, int top, int w, int h, boolean moving) {
        double time = moving ? System.currentTimeMillis() / 1000.0 : 0;
        switch (look) {
            case 8 -> {
                UI.round(g, left - 1, top - 1, w + 2, h + 2, 0xFF5B6CFF);
                UI.round(g, left, top, w, h, 0xFF0A0B1E);
                g.fillGradient(left + 2, top + 2, left + w - 2, top + h - 2, 0x503A1E6E, 0x00101030);
                for (int i = 0; i < 90; i++) {
                    int x = left + 3 + (i * 97) % (w - 7), y = top + 3 + (i * 53) % (h - 7);
                    int a = 80 + (int) (100 * Math.abs(Math.sin(time * 1.3 + i)));
                    int size = i % 11 == 0 ? 2 : 1;
                    g.fill(x, y, x + size, y + size, a << 24 | 0xFFFFFF);
                }
                double fall = time % 5; // падающая звезда раз в пять секунд
                if (moving && fall < 1) {
                    int x = left + w - 30 - (int) (fall * 240), y = top + 10 + (int) (fall * 110);
                    for (int i = 0; i < 24; i++)
                        g.fill(x + i * 2, y - i, x + i * 2 + 2, y - i + 1, (255 - i * 10) << 24 | 0xFFF4C0);
                }
            }
            case 9 -> {
                UI.round(g, left - 1, top - 1, w + 2, h + 2, 0xFFFFC4DC);
                UI.round(g, left, top, w, h, 0xFF4A2740);
                g.fillGradient(left + 2, top + 2, left + w - 2, top + h - 2, 0x60FF8FBF, 0x102A1030);
                for (int i = 0; i < 26; i++) { // лепестки
                    int x = left + 4 + (int) ((i * 71 + Math.sin(time + i) * 10 + w) % (w - 10));
                    int y = top + 4 + (int) ((time * (10 + i % 4 * 4) + i * 37) % (h - 10));
                    g.fill(x, y, x + 3, y + 2, 0xB0FFB7D5);
                    g.fill(x + 1, y + 2, x + 3, y + 3, 0x90FF8FBF);
                }
            }
            case 10 -> {
                for (int i = 5; i > 0; i--) {
                    int rgb = java.awt.Color.HSBtoRGB((float) (time / 8), 0.8f, 1f) & 0xFFFFFF;
                    UI.round(g, left - i, top - i, w + i * 2, h + i * 2, ((6 - i) * 22) << 24 | rgb);
                }
                UI.round(g, left, top, w, h, 0xFF05050A);
            }
            default -> {
                UI.round(g, left - 1, top - 1, w + 2, h + 2, 0xFF3A404E);
                UI.round(g, left, top, w, h, 0xFF191C24);
                UI.round(g, left + 4, top + 4, 82, h - 8, 0xFF21252F);
            }
        }
    }

    static final Map<String, String> HINTS = Map.ofEntries(
            Map.entry("Яркость", "Светлее в темноте"), Map.entry("Свой прицел", "Свой рисунок прицела"),
            Map.entry("Турбо FPS", "Больше кадров, дальность не меняется"), Map.entry("Без травы", "Трава и цветы не рисуются"),
            Map.entry("Замок слота", "K ставит замок, J копирует координаты"), Map.entry("Просмотр шалкера", "Всё содержимое в подсказке предмета"),
            Map.entry("Таймер динамита", "Секунды над подожжённым TNT"), Map.entry("Подбор предметов", "Справа пишет, что подобрал"),
            Map.entry("Метка смерти", "Запоминает, где ты погиб"), Map.entry("Маяк на метке", "Столб частиц над меткой"),
            Map.entry("Плавный зум", "Приближение без рывка"), Map.entry("Значки", "Картинки возле функций"),
            Map.entry("Случайный образ", "Наденет случайную косметику"), Map.entry("Снять всё", "Убирает всю косметику"),
            Map.entry("Комбо", "Считает удары подряд"), Map.entry("Дальность удара", "С какого расстояния ударил"),
            Map.entry("Сигнал брони", "Предупредит, что броня ломается"), Map.entry("Нет тотема", "Напомнит взять тотем"),
            Map.entry("Маска", "Видна только тебе, смотри через F5"), Map.entry("Хвост", "Качается при ходьбе, F5"),
            Map.entry("Автоспринт", "Бег без зажатой клавиши"), Map.entry("Двигать HUD", "Перетащи блоки мышью"));

    private static final Object[][] WORDS = {
            {"крыл", Items.ELYTRA}, {"меча", Items.DIAMOND_SWORD}, {"меч", Items.DIAMOND_SWORD}, {"кирк", Items.DIAMOND_PICKAXE},
            {"лопат", Items.DIAMOND_SHOVEL}, {"топор", Items.DIAMOND_AXE}, {"лук", Items.BOW}, {"щит", Items.SHIELD},
            {"тотем", Items.TOTEM_OF_UNDYING}, {"GPS", Items.COMPASS}, {"Компас", Items.COMPASS}, {"коорд", Items.FILLED_MAP},
            {"метк", Items.FILLED_MAP}, {"Маяк", Items.BEACON}, {"зум", Items.SPYGLASS}, {"Яркость", Items.TORCH},
            {"свет", Items.LANTERN}, {"огонь", Items.BLAZE_POWDER}, {"Огонь", Items.BLAZE_POWDER}, {"дожд", Items.WATER_BUCKET},
            {"Погода", Items.WATER_BUCKET}, {"FPS", Items.REDSTONE}, {"трав", Items.SHORT_GRASS}, {"зель", Items.POTION},
            {"еде", Items.BREAD}, {"Сытость", Items.COOKED_BEEF}, {"голод", Items.APPLE}, {"брон", Items.DIAMOND_CHESTPLATE},
            {"шалкер", Items.SHULKER_BOX}, {"динамит", Items.TNT}, {"Час", Items.CLOCK}, {"врем", Items.CLOCK}, {"Время", Items.CLOCK},
            {"Таймер", Items.CLOCK}, {"ивент", Items.BELL}, {"Маска", Items.CARVED_PUMPKIN}, {"Шапка", Items.LEATHER_HELMET},
            {"Рюкзак", Items.BUNDLE}, {"Плащ", Items.RED_BANNER}, {"Питомец", Items.SLIME_BALL}, {"Очки", Items.GLASS_PANE},
            {"Шарф", Items.RED_WOOL}, {"Хвост", Items.FEATHER}, {"образ", Items.ARMOR_STAND}, {"Снять", Items.BARRIER},
            {"Нимб", Items.GOLD_INGOT}, {"След", Items.LEATHER_BOOTS}, {"Небо", Items.ENDER_EYE}, {"Обводк", Items.GLASS},
            {"Прицел", Items.TARGET}, {"прицел", Items.TARGET}, {"рук", Items.STICK}, {"Правая", Items.STICK}, {"Левая", Items.STICK},
            {"Замок", Items.IRON_DOOR}, {"Подбор", Items.HOPPER}, {"сесси", Items.LEATHER_BOOTS}, {"Тема", Items.PAINTING},
            {"Цвет", Items.PINK_DYE}, {"Стиль", Items.PAINTING}, {"чат", Items.PAPER}, {"Сообщ", Items.PAPER},
            {"Журнал", Items.BOOK}, {"Смерт", Items.SKELETON_SKULL}, {"удар", Items.IRON_SWORD}, {"Комбо", Items.IRON_SWORD},
            {"Игрок", Items.PLAYER_HEAD}, {"Высот", Items.LADDER}, {"Опыт", Items.EXPERIENCE_BOTTLE}};

    private static final Item[] BY_TAB = {Items.STICK, Items.DIAMOND_SWORD, Items.ENDER_EYE, Items.ARMOR_STAND, Items.ITEM_FRAME,
            Items.IRON_SWORD, Items.COMPARATOR, Items.FILLED_MAP, Items.BOOK, Items.PAINTING, Items.NETHER_STAR};

    static ItemStack icon(String key, int tab) {
        for (Object[] pair : WORDS)
            if (key.contains((String) pair[0])) return new ItemStack((Item) pair[1]);
        return new ItemStack(BY_TAB[Math.floorMod(tab, BY_TAB.length)]);
    }
}
