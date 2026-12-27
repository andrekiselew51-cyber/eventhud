package dev.eventhud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import java.util.ArrayList;
import java.util.Comparator;

/** Вид как в читах, без преимущества: список включённого, кольцо у цели под прицелом, крестик при ударе. */
class CheatHud {
    private static long hitAt;

    static void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "cheatlook"), (g, delta) -> draw(g));
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof LivingEntity) hitAt = System.currentTimeMillis();
            return InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!Config.INSTANCE.targetRing || mc.level == null || mc.player == null || mc.isPaused()) return;
            // только тот, на кого ты сам навёл прицел вблизи
            if (!(mc.crosshairPickEntity instanceof LivingEntity target) || target.isInvisible()) return;
            double turn = mc.player.tickCount * 0.45;
            double y = target.getY() + target.getBbHeight() * (0.5 + 0.45 * Math.sin(mc.player.tickCount * 0.15));
            double r = target.getBbWidth() * 0.8;
            for (int i = 0; i < 2; i++) {
                double a = turn + i * Math.PI;
                mc.level.addParticle(ParticleTypes.WAX_OFF,
                        target.getX() + Math.cos(a) * r, y, target.getZ() + Math.sin(a) * r, 0, 0, 0);
            }
        });
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        Config c = Config.INSTANCE;
        if (mc.player == null || mc.options.hideGui) return;
        long age = System.currentTimeMillis() - hitAt;
        if (c.hitMarker && age < 250) {
            int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
            int color = (int) (255 - age) << 24 | 0xFFFFFF;
            for (int i = 3; i < 7; i++)
                for (int sx = -1; sx <= 1; sx += 2)
                    for (int sy = -1; sy <= 1; sy += 2)
                        g.fill(cx + sx * i, cy + sy * i, cx + sx * i + 1, cy + sy * i + 1, color);
        }
        if (c.moduleList && mc.screen == null) list(g, mc, c);
    }

    private static final ArrayList<String> on = new ArrayList<>();

    // в правом нижнем углу, самые длинные сверху
    private static void list(GuiGraphics g, Minecraft mc, Config c) {
        on.clear();
        add(c.turboSaved != null, "Турбо FPS");
        add(c.noSky, "Без неба");
        add(c.noRain, "Без дождя");
        add(c.noFire, "Без огня");
        add(c.noHurtCam, "Без тряски");
        add(c.arrows, "Стрелки локатора");
        add(c.seenArrows, "Стрелки к видимым");
        add(c.targetInfo, "Кто под прицелом");
        add(c.targetRing, "Кольцо цели");
        add(c.hitMarker, "Крестик удара");
        add(c.bindsOffhand, "Бинды");
        add(c.shiftSweep, "Быстрый сундук");
        add(c.wings, "Крылья");
        add(c.halo, "Нимб");
        add(c.trail, "След");
        on.sort(Comparator.comparingInt((String s) -> mc.font.width(s)).reversed());
        int y = g.guiHeight() - 4 - on.size() * 11;
        for (int i = 0; i < on.size(); i++, y += 11) {
            int wide = mc.font.width(on.get(i));
            int color = UI.mix(UI.accent(), UI.shift(UI.accent()),
                    (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 600.0 + i * 0.5)));
            g.fill(g.guiWidth() - wide - 8, y, g.guiWidth() - 2, y + 11, 0x90101016);
            g.fill(g.guiWidth() - 2, y, g.guiWidth(), y + 11, color);
            g.drawString(mc.font, on.get(i), g.guiWidth() - wide - 5, y + 2, color);
        }
    }

    private static void add(boolean enabled, String name) {
        if (enabled) on.add(name);
    }
}
