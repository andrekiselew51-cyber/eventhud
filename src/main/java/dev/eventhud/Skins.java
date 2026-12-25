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

    static final String[] SWORD = {"обычный", "огненный", "ледяной", "аметист", "неон", "кровавый",
            "золотой", "изумруд", "галактика", "бездна",
            "роза", "океан", "лайм", "закат", "конфета", "обсидиан", "снег", "лава"};
    private static final String[] SKIN_ID = {null, "fire", "ice", "amethyst", "neon", "blood",
            "gold", "emerald", "galaxy", "void",
            "rose", "ocean", "lime", "sunset", "candy", "obsidian", "snow", "lava"};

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

    /** Подменяет картинку меча, кирки, лопаты или топора в твоей руке. */
    public static ItemStack sword(ItemStack stack) {
        Config c = Config.INSTANCE;
        String tool;
        int skin;
        if (stack.is(ItemTags.SWORDS)) { tool = "sword_"; skin = c.swordSkin; }
        else if (stack.is(ItemTags.PICKAXES)) { tool = "pickaxe_"; skin = c.pickSkin; }
        else if (stack.is(ItemTags.SHOVELS)) { tool = "shovel_"; skin = c.shovelSkin; }
        else if (stack.is(ItemTags.AXES)) { tool = "axe_"; skin = c.axeSkin; }
        else return stack;
        int i = Math.floorMod(skin, SKIN_ID.length);
        if (i == 0) return stack;
        ItemStack copy = stack.copy();
        copy.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("eventhud", tool + SKIN_ID[i]));
        return copy;
    }

    static final String[] WINGS = {"ангел", "демон", "бабочка", "пламя", "лёд", "радуга",
            "тень", "золото", "изумруд", "сакура", "галактика", "токсик"};
}
