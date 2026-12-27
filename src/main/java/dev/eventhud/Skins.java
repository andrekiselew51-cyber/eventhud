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

    /** Мечи: раскраски плюс объёмные модели. */
    static final String[] BLADES = join(SWORD, "3D катана", "3D двуручник", "3D кристалл", "3D неон",
            "3D коса", "3D тесак", "3D рапира", "3D молот",
            "3D дракон", "3D пламя", "3D мороз", "3D молния", "3D сердца", "3D звёзды", "3D руны", "3D череп", "3D карамель", "3D цветы");
    private static final String[] BLADE_ID = join(SKIN_ID, "katana", "greatsword", "crystal", "lightblade",
            "scythe", "cleaver", "rapier", "hammer",
            "art_dragon", "art_flame", "art_frost", "art_bolt", "art_love", "art_stars", "art_runes", "art_skull", "art_candy", "art_bloom");

    static final String[] TOOLS = join(SWORD, "3D золотой", "3D ледяной", "3D бездна");
    private static final String[] TOOL_ID = join(SKIN_ID, "gold3d", "ice3d", "void3d");
    static final String[] SHOVELS = join(TOOLS, "3D пламя", "3D мороз", "3D сердца", "3D звёзды", "3D череп", "3D руны", "3D молния", "3D цветы");
    private static final String[] SHOVEL_ID = join(TOOL_ID, "art_flame", "art_frost", "art_love", "art_stars", "art_skull", "art_runes", "art_bolt", "art_bloom");
    /** Булавы: только объёмные модели. */
    static final String[] MACES = {"обычная", "3D золотая", "3D ледяная", "3D бездна", "3D пламя", "3D молот грома", "3D кристалл", "3D череп", "3D дракон",
            "3D сердце", "3D звезда", "3D леденец", "3D подарок", "3D ёлка", "3D снеговик", "3D шипастая", "3D тыква"};
    private static final String[] MACE_ID = {null, "gold3d", "ice3d", "void3d", "flame", "thunder", "crystal", "skull", "dragon", "heart", "star", "candy", "gift", "tree", "snowman", "spikes", "pumpkin"};
    static final String[] SMALL = {"обычный", "золотой", "ледяной", "бездна", "огненный", "роза", "лесной"};
    private static final String[] SMALL_ID = {null, "gold", "ice", "void", "fire", "rose", "forest"};

    private static String[] join(String[] base, String... more) {
        String[] all = java.util.Arrays.copyOf(base, base.length + more.length);
        System.arraycopy(more, 0, all, base.length, more.length);
        return all;
    }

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

    /** Подменяет картинку меча, кирки, лопаты, топора или булавы в твоей руке. */
    public static ItemStack sword(ItemStack stack) {
        Config c = Config.INSTANCE;
        String tool;
        int skin;
        if (stack.is(ItemTags.SWORDS)) {
            tool = "sword_";
            skin = c.noSwordSkin ? 0 : c.swordSkin;
            if (c.noGlint && stack.hasFoil()) { // убираем переливание зачарования
                stack = stack.copy();
                stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
            }
        }
        else if (stack.is(ItemTags.PICKAXES)) { tool = "pickaxe_"; skin = c.pickSkin; }
        else if (stack.is(ItemTags.SHOVELS)) { tool = "shovel_"; skin = c.shovelSkin; }
        else if (stack.is(ItemTags.AXES)) { tool = "axe_"; skin = c.axeSkin; }
        else if (stack.is(net.minecraft.world.item.Items.MACE)) { tool = "mace_"; skin = c.maceSkin; }
        else if (stack.is(net.minecraft.world.item.Items.BOW)) { tool = "bow_"; skin = c.bowSkin; }
        else if (stack.is(net.minecraft.world.item.Items.SHIELD)) { tool = "shield_"; skin = c.shieldSkin; }
        else if (stack.is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)) { tool = "totem_"; skin = c.totemSkin; }
        else return stack;
        String[] ids = tool.equals("sword_") ? BLADE_ID
                : tool.equals("shovel_") ? SHOVEL_ID
                : tool.equals("bow_") || tool.equals("shield_") || tool.equals("totem_") ? SMALL_ID : tool.equals("mace_") ? MACE_ID : TOOL_ID;
        int i = Math.floorMod(skin, ids.length);
        if (i == 0) return stack;
        ItemStack copy = stack.copy();
        copy.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("eventhud", tool + ids[i]));
        return copy;
    }

    static final String[] WINGS = {"ангел", "демон", "бабочка", "пламя", "лёд", "радуга",
            "тень", "золото", "изумруд", "сакура", "галактика", "токсик",
            "фея", "стрекоза", "механика", "кристалл", "нетопырь", "феникс", "луна", "звёзды", "молния", "листья", "кости", "неон"};
}
