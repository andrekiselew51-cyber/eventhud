package dev.eventhud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;

/** Пресеты производительности и заботливые напоминания. */
public class Care {
    private static long lastBreak = System.currentTimeMillis();
    private static boolean warned, dead;
    private static int ticks, total;
    private static long countedAt;
    private static net.minecraft.world.item.Item countedItem;

    /** 0 — слабый ПК, 1 — баланс, 2 — красота. Меняет обычные настройки игры. */
    static void preset(Minecraft mc, int level) {
        var o = mc.options;
        o.renderDistance().set(new int[]{6, 10, 16}[level]);
        o.simulationDistance().set(new int[]{5, 8, 12}[level]);
        o.entityDistanceScaling().set(new double[]{0.5, 0.75, 1.0}[level]);
        o.particles().set(level == 0 ? ParticleStatus.MINIMAL : level == 1 ? ParticleStatus.DECREASED : ParticleStatus.ALL);
        o.entityShadows().set(level == 2);
        o.cloudStatus().set(level == 0 ? CloudStatus.OFF : level == 1 ? CloudStatus.FAST : CloudStatus.FANCY);
        o.biomeBlendRadius().set(level);
        o.save();
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || mc.level == null) return;
            Config c = Config.INSTANCE;
            long now = System.currentTimeMillis();
            if (++ticks >= 20) {
                ticks = 0;
                c.playSeconds++;
                if (c.playSeconds % 60 == 0) Config.save();
            }
            boolean down = mc.player.isDeadOrDying();
            if (down && !dead) {
                c.deaths++;
                var at = mc.player.blockPosition();
                Events.died(new int[]{at.getX(), at.getY(), at.getZ()}, EventHud.dim(mc));
                Config.save();
            }
            dead = down;
            if (c.breakReminder && now - lastBreak > 3_600_000) {
                lastBreak = now;
                mc.player.displayClientMessage(Component.literal("§eПрошёл ещё час игры. Разомнитесь и попейте воды."), false);
            }
            long time = mc.level.getDayTime() % 24000;
            boolean evening = time > 12000 && time < 13000 && EventHud.dim(mc).endsWith("overworld");
            if (c.nightWarn && evening && !warned)
                mc.player.displayClientMessage(Component.literal("Скоро ночь, пора в укрытие"), true);
            warned = evening;
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "care"), (g, delta) -> {
            var mc = Minecraft.getInstance();
            var p = mc.player;
            if (p == null || mc.options.hideGui || !Config.INSTANCE.stackTotal) return;
            var held = p.getMainHandItem();
            if (held.isEmpty() || !held.isStackable()) return;
            if (held.getItem() != countedItem || System.currentTimeMillis() - countedAt >= 250) {
                countedItem = held.getItem();
                countedAt = System.currentTimeMillis();
                total = 0;
                var inv = p.getInventory();
                for (int i = 0; i < inv.getContainerSize(); i++)
                    if (inv.getItem(i).is(held.getItem())) total += inv.getItem(i).getCount();
            }
            g.drawString(mc.font, "Всего: " + total, g.guiWidth() / 2 + 96, g.guiHeight() - 20, UI.accent());
        });
    }
}
