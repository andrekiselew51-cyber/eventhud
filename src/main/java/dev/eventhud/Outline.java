package dev.eventhud;

/** Цвет обводки блока под прицелом. */
public class Outline {
    static final String[] NAMES = {"обычная", "фиолетовая", "циан", "ретро", "радиоактивная", "огонь", "лёд", "золото", "радуга"};

    public static int color(int original) {
        double t = System.currentTimeMillis() / 1000.0;
        float wave = (float) (Math.sin(t * 4) + 1) / 2;
        return switch (Config.INSTANCE.outline) {
            case 1 -> 0xFFA040FF;
            case 2 -> 0xFF00F0FF;
            case 3 -> mix(0xFF2EC4, 0xFF9F1C, wave);
            case 4 -> mix(0x1F7A00, 0xB6FF00, wave);
            case 5 -> mix(0xFF2000, 0xFFD000, wave);
            case 6 -> mix(0x5AA9FF, 0xE8FBFF, wave);
            case 7 -> 0xFFFFC53D;
            case 8 -> 0xFF000000 | java.awt.Color.HSBtoRGB((float) (t % 3 / 3), 0.9f, 1f);
            default -> original;
        };
    }

    private static int mix(int a, int b, float k) {
        int out = 0xFF000000;
        for (int s = 0; s <= 16; s += 8)
            out |= (int) (((a >> s) & 255) * (1 - k) + ((b >> s) & 255) * k) << s;
        return out;
    }
}
