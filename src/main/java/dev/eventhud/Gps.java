package dev.eventhud;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;
import java.util.regex.Pattern;

/** GPS: навёлся и нажал V — стрелка ведёт туда. H — к координатам ивента из чата. */
public class Gps {
    private static final String N = "(-?(?:0|[1-9]\\d{0,6}))(?!\\d)"; // без «000» из цен
    private static final String GAP = "(?:\\s*[,;/|]\\s*|\\s+)";
    // X: 100 Y: 64 Z: -200
    private static final Pattern NAMED = Pattern.compile("(?i)(?<![a-zа-я])[xх]\\s*[:= ]\\s*" + N
            + "(?:.{0,8}?(?<![a-zа-я])[yу]\\s*[:= ]\\s*" + N + ")?.{0,8}?(?<![a-zа-я])z\\s*[:= ]\\s*" + N);
    // 100 64 -200
    private static final Pattern XYZ = Pattern.compile("(?<![\\d:.])" + N + GAP + N + GAP + N);
    // координаты: 100 -200
    private static final Pattern XZ = Pattern.compile("(?i)(?:коорд|coord)\\p{L}*\\D{0,12}?" + N + GAP + N);
    private static int[] event; // x, y, z из последнего сообщения с координатами

    static void register(KeyMapping.Category cat) {
        KeyMapping aim = KeyBindingHelper.registerKeyBinding(new KeyMapping("GPS: метка куда смотрю",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, cat));
        KeyMapping go = KeyBindingHelper.registerKeyBinding(new KeyMapping("GPS: к ивенту из чата",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, cat));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.level == null) return;
            while (aim.consumeClick()) {
                if (p.isShiftKeyDown()) off();
                else aim();
            }
            while (go.consumeClick()) {
                if (event == null) say(mc, "В чате ещё не было координат");
                else set(mc, event[0], event[1], event[2]);
            }
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String low = message.getString().toLowerCase(java.util.Locale.ROOT);
            // сообщения об ивентах разбирает More
            if (!(low.contains("ивент") || low.contains("аирдроп") || low.contains("event"))) remember(low);
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> remember(message.getString()));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "gps"), (g, delta) -> draw(g));
    }

    /** Координаты из текста; null, если их там нет. Высота без Y берётся своя. */
    private static int[] find(String text) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        String clean = text.replaceAll("§.", "");
        var named = NAMED.matcher(clean);
        if (named.find()) return new int[]{num(named.group(1)),
                named.group(2) == null ? mc.player.getBlockY() : num(named.group(2)), num(named.group(3))};
        var full = XYZ.matcher(clean);
        while (full.find()) {
            int y = num(full.group(2));
            if (y >= -64 && y <= 320) return new int[]{num(full.group(1)), y, num(full.group(3))};
        }
        var flat = XZ.matcher(clean);
        if (flat.find()) return new int[]{num(flat.group(1)), mc.player.getBlockY(), num(flat.group(2))};
        return null;
    }

    /** Сообщение об ивенте: запоминаем и подсказываем клавишу. */
    static int[] read(String text) {
        int[] at = find(text);
        if (at == null) return null;
        event = at;
        say(Minecraft.getInstance(), "Ивент: " + at[0] + " " + at[1] + " " + at[2] + " — нажми H");
        return at;
    }

    /** Любое другое сообщение с координатами: тоже можно идти туда по H. */
    private static void remember(String text) {
        int[] at = find(text);
        if (at != null) event = at;
    }

    static void aim() {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        var hit = mc.player.pick(512, 1f, false);
        if (hit.getType() == HitResult.Type.MISS) say(mc, "Слишком далеко или смотришь в небо");
        else {
            var at = hit.getLocation();
            set(mc, Mth.floor(at.x), Mth.floor(at.y), Mth.floor(at.z));
        }
    }

    static void fromClipboard() {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        String text = mc.keyboardHandler.getClipboard();
        int[] at = find(text);
        if (at == null) at = find("координаты " + text); // скопировали только «x z»
        if (at == null) say(mc, "В скопированном тексте нет координат");
        else set(mc, at[0], at[1], at[2]);
    }

    static void off() {
        clear();
        var mc = Minecraft.getInstance();
        if (mc.player != null) say(mc, "GPS выключен");
    }

    private static int num(String s) { return Integer.parseInt(s); }

    private static void say(Minecraft mc, String text) {
        mc.player.displayClientMessage(Component.literal(text), true);
    }

    private static void clear() {
        Config.INSTANCE.marks.removeIf(m -> m.name().equals("GPS"));
        Config.save();
    }

    private static void set(Minecraft mc, int x, int y, int z) {
        set(mc, x, y, z, EventHud.dim(mc));
    }

    static void set(Minecraft mc, int x, int y, int z, String dim) {
        clear();
        Config.INSTANCE.marks.add(new Config.Mark("GPS", x, y, z, dim));
        Config.save();
        say(mc, "GPS: " + x + " " + y + " " + z + "  (Shift+V — убрать)");
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        Config c = Config.INSTANCE;
        if (p == null || mc.level == null || mc.options.hideGui || !c.gpsArrow) return;
        for (Config.Mark m : c.marks) {
            if (!m.name().equals("GPS") || !m.dim().equals(EventHud.dim(mc))) continue;
            double dx = m.x() + 0.5 - p.getX(), dz = m.z() + 0.5 - p.getZ();
            double far = Math.sqrt(dx * dx + dz * dz);
            float angle = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - p.getYRot());
            int cx = g.guiWidth() / 2, cy = 80;
            Style.begin(g, "gpsarrow", cx, cy);
            g.pose().pushMatrix();
            g.pose().translate(cx, cy);
            g.pose().rotate((float) Math.toRadians(angle));
            for (int i = 0; i < 14; i++) g.fill(-i / 2 - 2, -12 + i, i / 2 + 2, -11 + i, 0xB0000000);
            for (int i = 0; i < 12; i++) g.fill(-i / 2 - 1, -11 + i, i / 2 + 1, -10 + i, UI.accent());
            g.pose().popMatrix();
            String text = far < 4 ? "Ты на месте" : (int) far + " м  (высота " + (m.y() - p.getBlockY()) + ")";
            g.drawCenteredString(mc.font, text, cx, cy + 10, 0xFFFFFFFF);
            Style.end(g);
        }
    }
}
