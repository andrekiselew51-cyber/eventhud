package dev.eventhud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import java.util.Locale;

/**
 * Образы: свой и друзей. Сервера у мода нет, поэтому друзья обмениваются кодами:
 * «TV1;Ник;числа». Числа идут в порядке маска, шапка, рюкзак, 0, 0, очки, шарф, хвост, крылья, вид крыльев.
 */
class Looks {
    static int[] mine() {
        Config c = Config.INSTANCE;
        return new int[]{c.mask, c.hat, c.backpack, 0, 0, c.glasses, c.scarf, c.tail, c.wings ? 1 : 0, c.wingStyle};
    }

    /** Что рисовать на этом игроке; null — ничего. */
    static int[] of(AvatarRenderState state) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return null;
        if (state.id == mc.player.getId()) return mine();
        if (Config.INSTANCE.friendLooks.isEmpty()) return null; // без друзей чужих игроков не проверяем
        if (!(mc.level.getEntity(state.id) instanceof Player other)) return null;
        int[] look = Config.INSTANCE.friendLooks.get(other.getName().getString().toLowerCase(Locale.ROOT));
        return look != null && look.length == 10 ? look : null;
    }

    static void copy() {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        var code = new StringBuilder("TV1;").append(mc.player.getName().getString()).append(';');
        for (int v : mine()) code.append(v).append(',');
        mc.keyboardHandler.setClipboard(code.substring(0, code.length() - 1));
        say("Код образа скопирован. Отправь его другу");
    }

    /** Добавляет друга по коду. Возвращает ник или null, если это не код. */
    static String add(String code) {
        var parts = code.trim().split(";");
        if (parts.length != 3 || !parts[0].equals("TV1") || !parts[1].matches("[A-Za-z0-9_]{1,16}")
                || !parts[2].matches("\\d{1,3}(,\\d{1,3}){9}")) return null;
        var numbers = parts[2].split(",");
        int[] look = new int[10];
        for (int i = 0; i < 10; i++) look[i] = Integer.parseInt(numbers[i]);
        Config.INSTANCE.friendLooks.put(parts[1].toLowerCase(Locale.ROOT), look);
        Config.save();
        return parts[1];
    }

    private static void say(String text) {
        var p = Minecraft.getInstance().player;
        if (p != null) p.displayClientMessage(Component.literal(text), true);
    }
}
