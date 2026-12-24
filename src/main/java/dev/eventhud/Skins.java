package dev.eventhud;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

/** Небо, скины меча и крыльев. Всё видно только тебе. */
public class Skins {
    static final String[] SKY = {"обычное", "закат", "ночь со звёздами", "розовое", "кровавое", "мятное", "космос", "радуга"};
    private static final int[] TOP = {0, 0x3B2A6B, 0x050A24, 0xF58FD0, 0x4A0A0A, 0x4FD8B0, 0x0B0018, 0};
    private static final int[] HORIZON = {0, 0xFF8A4A, 0x14204A, 0xFFD1EC, 0xB02818, 0xCFFFEA, 0x2A0A4A, 0};

    static final String[] SWORD = {"обычный", "огненный", "ледяной", "аметист", "неон", "кровавый"};
    private static final String[] SWORD_ID = {null, "fire", "ice", "amethyst", "neon", "blood"};

    public static int skyIndex() { return Math.floorMod(Config.INSTANCE.sky, SKY.length); }

    public static int skyTop(int original) {
        int i = skyIndex();
        if (i == 0) return original;
        return 0xFF000000 | (i == 7 ? rainbow(0.6f, 0.9f) : TOP[i]);
    }

    public static int skyHorizon() {
        int i = skyIndex();
        return i == 7 ? rainbow(0.35f, 1f) : HORIZON[i];
    }

    public static float stars(float original) {
        int i = skyIndex();
        return i == 2 || i == 6 ? 1f : original;
    }

    private static int rainbow(float saturation, float light) {
        float hue = (System.currentTimeMillis() % 20000) / 20000f;
        return java.awt.Color.HSBtoRGB(hue, saturation, light) & 0xFFFFFF;
    }

    public static ItemStack sword(ItemStack stack) {
        int i = Math.floorMod(Config.INSTANCE.swordSkin, SWORD.length);
        if (i == 0 || !stack.is(ItemTags.SWORDS)) return stack;
        ItemStack copy = stack.copy();
        copy.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("eventhud", "sword_" + SWORD_ID[i]));
        return copy;
    }

    static final String[] WINGS = {"ангел", "демон", "бабочка", "пламя", "лёд", "радуга"};
    private static final String[] FEATHER = {"...####.", ".######.", "########", "######..", "#####...", "###.....", "##......"};
    private static final String[] BAT = {"......##", "...#####", ".#######", "########", "##.##.##", "#...#..#", "........"};
    private static final String[] BUTTERFLY = {".....###", "..######", "########", "####....", "######..", ".#####..", "..###..."};

    /** Маска одного крыла: слева направо = от спины наружу. */
    static String[] wingShape(int i) { return i == 1 ? BAT : i == 2 ? BUTTERFLY : FEATHER; }

    static int wingColor(int i, int x, int row) {
        return switch (i) {
            case 1 -> row < 2 ? 0x200008 : 0x8A0A14;
            case 2 -> (x + row) % 3 == 0 ? 0x201030 : x > 4 ? 0xFF66CC : 0xAA55FF;
            case 3 -> x > 5 ? 0xFFE040 : x > 2 ? 0xFF8010 : 0xD02000;
            case 4 -> x > 4 ? 0xE8FBFF : 0x5AA9FF;
            case 5 -> java.awt.Color.HSBtoRGB(x / 8f, 0.8f, 1f) & 0xFFFFFF;
            default -> 0xFFFFFF;
        };
    }
}
