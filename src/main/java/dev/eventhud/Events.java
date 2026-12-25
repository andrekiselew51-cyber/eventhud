package dev.eventhud;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Ивенты: сигнал, надпись, таймер, история. А ещё подписи меток, заметки и время в чате. */
public class Events {
    /** at = null, если в сообщении не было координат. */
    record Entry(String time, String text, int[] at, String dim) {}

    static final List<Entry> history = new ArrayList<>();
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final Pattern AFTER = Pattern.compile("(?i)через\\s+(\\d{1,3})\\s*(сек|мин|час)");
    private static String title = "";
    private static long shownAt, startsAt, soundAt;

    static void register() {
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> overlay || !blocked(message.getString()));
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
            if (overlay) return message;
            String low = message.getString().toLowerCase(java.util.Locale.ROOT);
            for (String name : Config.INSTANCE.friends.toLowerCase(java.util.Locale.ROOT).split("[, ]+"))
                if (!name.isBlank() && low.contains(name))
                    return Component.literal("§a★ ").append(message.copy().withStyle(net.minecraft.ChatFormatting.GREEN));
            return message;
        });
        // только сообщения сервера; обычный чат игроков не меняется
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) ->
                overlay || !Config.INSTANCE.chatTime ? message
                        : Component.literal("§7[" + LocalTime.now().format(TIME) + "]§r ").append(message));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "events"), (g, delta) -> draw(g));
    }

    private static boolean blocked(String text) {
        String low = text.toLowerCase(java.util.Locale.ROOT);
        for (String word : Config.INSTANCE.chatFilter.toLowerCase(java.util.Locale.ROOT).split(","))
            if (!word.isBlank() && low.contains(word.trim())) return true;
        return false;
    }

    static void died(int[] at, String dim) {
        history.add(0, new Entry(LocalTime.now().format(TIME),
                "Смерть: " + at[0] + " " + at[1] + " " + at[2], at, dim));
        while (history.size() > 20) history.remove(history.size() - 1);
    }

    static void add(String message) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Config c = Config.INSTANCE;
        String text = message.replaceAll("§.", "");
        history.add(0, new Entry(LocalTime.now().format(TIME), text, Gps.read(text), EventHud.dim(mc)));
        while (history.size() > 20) history.remove(history.size() - 1);

        long now = System.currentTimeMillis();
        title = text;
        shownAt = now;
        var after = AFTER.matcher(text);
        if (after.find()) {
            String unit = after.group(2).toLowerCase();
            long step = unit.equals("час") ? 3_600_000 : unit.equals("мин") ? 60_000 : 1000;
            startsAt = now + Integer.parseInt(after.group(1)) * step;
        }
        if (c.eventSound && now - soundAt > 3000) {
            soundAt = now;
            mc.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1f, 1.6f);
        }
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.level == null || mc.options.hideGui) return;
        Config c = Config.INSTANCE;
        int w = g.guiWidth(), h = g.guiHeight();
        long now = System.currentTimeMillis();

        if (c.eventTitle && now - shownAt < 5000) {
            g.pose().pushMatrix();
            g.pose().translate(w / 2f, h / 4f);
            g.pose().scale(1.6f, 1.6f);
            String shown = mc.font.plainSubstrByWidth(title, (int) (w / 1.7f));
            g.drawCenteredString(mc.font, shown, 0, 0, UI.accent());
            g.pose().popMatrix();
        }
        if (c.eventTimer && startsAt > now) {
            long left = (startsAt - now) / 1000;
            g.drawCenteredString(mc.font, String.format("До ивента %02d:%02d", left / 60, left % 60),
                    w / 2, h / 4 + 18, 0xFFFFFF55);
        }
        if (c.labels) labels(g, mc);
        if (c.showNotes) {
            int y = h / 2 + 24;
            for (String note : c.notes) {
                if (note.isBlank()) continue;
                g.drawString(mc.font, "• " + note, 4, y, 0xFFFFFFAA);
                y += 11;
            }
        }
    }

    // название и расстояние прямо над точкой в мире
    private static void labels(GuiGraphics g, Minecraft mc) {
        var camera = mc.gameRenderer.getMainCamera();
        Vec3 eye = camera.position();
        var look = mc.player.getViewVector(1f);
        for (Config.Mark m : Config.INSTANCE.marks) {
            if (!m.dim().equals(EventHud.dim(mc))) continue;
            Vec3 at = new Vec3(m.x() + 0.5, m.y() + 1.5, m.z() + 0.5);
            Vec3 to = at.subtract(eye);
            if (to.normalize().dot(look) < 0.3) continue; // сзади и сбоку не рисуем
            Vec3 screen = mc.gameRenderer.projectPointToScreen(at);
            int x = (int) ((screen.x + 1) / 2 * g.guiWidth());
            int y = (int) ((1 - screen.y) / 2 * g.guiHeight());
            String text = m.name() + "  " + (int) to.length() + " м";
            int half = mc.font.width(text) / 2 + 4;
            UI.round(g, x - half, y - 6, half * 2, 13, UI.BG);
            g.drawCenteredString(mc.font, text, x, y - 3, UI.accent());
        }
    }
}
