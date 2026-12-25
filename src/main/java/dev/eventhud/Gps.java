package dev.eventhud;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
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
    private static final Pattern XYZ = Pattern.compile("(-?\\d{1,7})[ ,;/]+(-?\\d{1,4})[ ,;/]+(-?\\d{1,7})");
    private static final Pattern XZ = Pattern.compile("(?i)[xх][:= ]+(-?\\d{1,7}).{0,12}?z[:= ]+(-?\\d{1,7})");
    private static int[] event; // x, y, z из последнего сообщения об ивенте

    static void register(KeyMapping.Category cat) {
        KeyMapping aim = KeyBindingHelper.registerKeyBinding(new KeyMapping("GPS: метка куда смотрю",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, cat));
        KeyMapping go = KeyBindingHelper.registerKeyBinding(new KeyMapping("GPS: к ивенту из чата",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, cat));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.level == null) return;
            while (aim.consumeClick()) {
                if (p.isShiftKeyDown()) {
                    clear();
                    say(mc, "GPS выключен");
                    continue;
                }
                var hit = p.pick(512, 1f, false);
                if (hit.getType() == HitResult.Type.MISS) say(mc, "Слишком далеко или смотришь в небо");
                else {
                    var at = hit.getLocation();
                    set(mc, Mth.floor(at.x), Mth.floor(at.y), Mth.floor(at.z));
                }
            }
            while (go.consumeClick()) {
                if (event == null) say(mc, "В чате ещё не было координат ивента");
                else set(mc, event[0], event[1], event[2]);
            }
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "gps"), (g, delta) -> draw(g));
    }

    /** Ищет координаты в сообщении сервера об ивенте. */
    static int[] read(String text) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        String clean = text.replaceAll("§.", "");
        var full = XYZ.matcher(clean);
        var flat = XZ.matcher(clean);
        if (full.find()) event = new int[]{num(full.group(1)), num(full.group(2)), num(full.group(3))};
        else if (flat.find()) event = new int[]{num(flat.group(1)), mc.player.getBlockY(), num(flat.group(2))};
        else return null;
        say(mc, "Ивент: " + event[0] + " " + event[1] + " " + event[2] + " — нажми H");
        return event;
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
