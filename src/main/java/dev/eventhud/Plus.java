package dev.eventhud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import java.util.ArrayList;

public class Plus {
    private static final long START = System.currentTimeMillis();
    private static final java.util.List<String> STAT_LINES = new ArrayList<>();
    private static long hit;
    private static int combo;
    private static double reach;
    private static double walked;
    private static int deaths;
    private static boolean dead;

    static void register() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, result) -> {
            if (level.isClientSide()) {
                long now = System.currentTimeMillis();
                if (now - hit > 3000) combo = 0;
                combo++;
                hit = now;
                reach = Math.sqrt(entity.getBoundingBox().distanceToSqr(player.getEyePosition()));
            }
            return InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.isPaused()) return;
            double step = Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
            if (p.hurtTime > 0) combo = 0;
            if (step < 8) walked += step; // телепорты не считаем
            if (p.isDeadOrDying() && !dead) deaths++;
            dead = p.isDeadOrDying();
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "plus"), (g, delta) -> draw(g));
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.level == null || mc.options.hideGui) return;
        Config c = Config.INSTANCE;
        int w = g.guiWidth(), h = g.guiHeight();

        // красные края при низком здоровье
        if (c.lowHp && p.getHealth() > 0 && p.getHealth() <= 6) {
            for (int i = 0; i < 12; i++) {
                int col = ((12 - i) * 9) << 24 | 0xFF2020;
                g.fill(i * 2, 0, i * 2 + 2, h, col);
                g.fill(w - i * 2 - 2, 0, w - i * 2, h, col);
            }
        }
        // отметка попадания
        if (c.hitMarker && System.currentTimeMillis() - hit < 200)
            for (int i = 4; i <= 7; i++)
                for (int x = -1; x <= 1; x += 2)
                    for (int y = -1; y <= 1; y += 2)
                        g.fill(w / 2 + x * i, h / 2 + y * i, w / 2 + x * i + 1, h / 2 + y * i + 1, 0xFFFFFFFF);
        // название блока под прицелом
        if (c.blockName && mc.hitResult instanceof BlockHitResult target && target.getType() == HitResult.Type.BLOCK) {
            String name = mc.level.getBlockState(target.getBlockPos()).getBlock().getName().getString();
            int wide = mc.font.width(name) + 12;
            UI.round(g, w / 2 - wide / 2, 42, wide, 14, UI.BG);
            g.drawCenteredString(mc.font, name, w / 2, 45, 0xFFFFFFFF);
        }

        if (System.currentTimeMillis() - hit < 3000) {
            if (c.combo && combo > 1) g.drawCenteredString(mc.font, "Комбо x" + combo, w / 2, h / 2 + 32, UI.accent());
            if (c.reach) g.drawCenteredString(mc.font, String.format("%.2f м", reach), w / 2, h / 2 + 43, 0xFFFFFFFF);
        }

        var lines = STAT_LINES;
        lines.clear();
        if (c.ram) {
            Runtime r = Runtime.getRuntime();
            lines.add("RAM: " + (r.totalMemory() - r.freeMemory()) / 1048576 + " / " + r.maxMemory() / 1048576 + " МБ");
        }
        if (c.light) lines.add("Свет блоков: " + mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, p.blockPosition()));
        if (c.server && !c.streamer && mc.getCurrentServer() != null) lines.add("Сервер: " + mc.getCurrentServer().ip);
        if (c.freeSlots) {
            int free = 0;
            for (var s : p.getInventory().getNonEquipmentItems()) if (s.isEmpty()) free++;
            lines.add("Свободно слотов: " + free);
        }
        if (c.session) {
            long min = (System.currentTimeMillis() - START) / 60000;
            lines.add("В игре: " + min / 60 + " ч " + min % 60 + " мин");
            lines.add("Пройдено: " + (int) walked + " м, смертей: " + deaths);
        }
        if (lines.isEmpty()) return;
        int wide = 0;
        for (String t : lines) wide = Math.max(wide, mc.font.width(t));
        // над клавишами, слева внизу
        int y = h - 112 - lines.size() * 11;
        Style.begin(g, "stats", 2, h - 112);
        UI.panel(g, 2, y, wide + 12, lines.size() * 11 + 4);
        for (String t : lines) {
            g.drawString(mc.font, t, 8, y + 3, UI.accent());
            y += 11;
        }
        Style.end(g);
    }
}
