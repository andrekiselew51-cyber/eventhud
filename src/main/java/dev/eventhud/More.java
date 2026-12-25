package dev.eventhud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;

public class More {
    static final ArrayDeque<String> events = new ArrayDeque<>();
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static boolean dead;

    static void register() {
        // журнал: только то, что сервер сам пишет в чат
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String t = message.getString();
            String low = t.toLowerCase();
            if (overlay || !(low.contains("ивент") || low.contains("аирдроп") || low.contains("event"))) return;
            Events.add(t);
            events.addFirst(LocalTime.now().format(TIME) + " " + t);
            while (events.size() > 5) events.removeLast();
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.level == null) return;
            Config c = Config.INSTANCE;
            if (p.isDeadOrDying() && !dead && c.deathMark) {
                c.marks.removeIf(m -> m.name().equals("Смерть"));
                c.marks.add(new Config.Mark("Смерть", p.getBlockX(), p.getBlockY(), p.getBlockZ(), EventHud.dim(mc)));
                Config.save();
            }
            dead = p.isDeadOrDying();
            if (c.beacon && !mc.isPaused() && p.tickCount % 10 == 0)
                for (Config.Mark m : c.marks) {
                    if (!m.dim().equals(EventHud.dim(mc))) continue;
                    for (int i = 0; i < 20; i++)
                        mc.level.addParticle(ParticleTypes.END_ROD, m.x() + 0.5, m.y() + i, m.z() + 0.5, 0, 0.02, 0);
                }
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "more"), (g, delta) -> draw(g));
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        Config c = Config.INSTANCE;
        int color = Config.COLORS[c.color];
        if (c.clock) {
            Style.begin(g, "clock", g.guiWidth() / 2f, 3);
            color = Style.color(color);
            String t = LocalTime.now().format(TIME) + "  День " + mc.level.getDayTime() / 24000;
            int top = c.compass ? 25 : 3, wide = mc.font.width(t) + 12;
            UI.round(g, g.guiWidth() / 2 - wide / 2, top, wide, 14, UI.BG);
            g.drawCenteredString(mc.font, t, g.guiWidth() / 2, top + 3, color);
            Style.end(g);
        }
        if (c.effects) {
            Style.begin(g, "effects", 2, g.guiHeight() / 2f - 30);
            color = Style.color(Config.COLORS[c.color]);
            int y = g.guiHeight() / 2 - 30;
            for (var e : mc.player.getActiveEffects()) {
                String time = e.isInfiniteDuration() ? "∞" : e.getDuration() / 20 + " с";
                String text = e.getEffect().value().getDisplayName().getString() + " " + time;
                UI.panel(g, 2, y - 3, mc.font.width(text) + 10, 13);
                g.drawString(mc.font, text, 7, y, color);
                y += 15;
            }
            Style.end(g);
        }
        if (c.armorWarn)
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND}) {
                var s = mc.player.getItemBySlot(slot);
                if (s.isDamageableItem() && s.getMaxDamage() - s.getDamageValue() < s.getMaxDamage() / 10) {
                    g.drawCenteredString(mc.font, "Ломается: " + s.getHoverName().getString(),
                            g.guiWidth() / 2, g.guiHeight() / 2 + 20, 0xFFFF5555);
                    break;
                }
            }
    }
}
