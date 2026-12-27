package dev.eventhud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;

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

    private static final Pattern CODE = Pattern.compile("TV1;([A-Za-z0-9_]{1,16});\\d{1,3}(?:,\\d{1,3}){9}");
    private static final ArrayDeque<String> queue = new ArrayDeque<>();
    private static int pause;

    /** Отправляет свой код друзьям в личные сообщения; их мод сам подхватывает новый образ. */
    static void share() {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        var code = new StringBuilder("TV1;").append(mc.player.getName().getString()).append(';');
        for (int v : mine()) code.append(v).append(',');
        code.setLength(code.length() - 1);
        queue.clear();
        for (var info : mc.player.connection.getOnlinePlayers()) {
            String name = info.getProfile().name();
            if (Config.INSTANCE.friendLooks.containsKey(name.toLowerCase(Locale.ROOT))
                    && !name.equals(mc.player.getName().getString()))
                queue.add("msg " + name + " " + code);
        }
        say(queue.isEmpty() ? "Никого из друзей нет на сервере" : "Отправляю образ друзьям: " + queue.size());
    }

    static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) read(message.getString()); });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> read(message.getString()));
        // по одному сообщению в две секунды, чтобы сервер не счёл это спамом
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (pause > 0) pause--;
            else if (mc.player != null && !queue.isEmpty()) {
                mc.player.connection.sendCommand(queue.poll());
                pause = 40;
            }
        });
    }

    /** Обновляет образ только тем, кого ты уже сам добавил в друзья. */
    private static void read(String text) {
        if (!text.contains("TV1;")) return;
        var me = Minecraft.getInstance().player;
        var found = CODE.matcher(text);
        while (me != null && found.find()) {
            String name = found.group(1);
            int[] old = Config.INSTANCE.friendLooks.get(name.toLowerCase(Locale.ROOT));
            if (old == null || name.equalsIgnoreCase(me.getName().getString()) || add(found.group()) == null) continue;
            if (!Arrays.equals(old, Config.INSTANCE.friendLooks.get(name.toLowerCase(Locale.ROOT))))
                say("Образ друга обновлён: " + name);
        }
    }

    private static void say(String text) {
        var p = Minecraft.getInstance().player;
        if (p != null) p.displayClientMessage(Component.literal(text), true);
    }
}
