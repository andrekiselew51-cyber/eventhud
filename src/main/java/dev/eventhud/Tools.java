package dev.eventhud;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.particles.DustParticleOptions;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayDeque;

public class Tools {
    private static final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private static final ArrayDeque<Long> uses = new ArrayDeque<>();
    private static boolean wasUse, wasSneak, sneaking;
    private static boolean wasAttack, running, forced;
    private static long started, saved;

    static int cps() {
        long now = System.currentTimeMillis();
        while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();
        return clicks.size();
    }

    static int rcps() {
        long now = System.currentTimeMillis();
        while (!uses.isEmpty() && now - uses.peek() > 1000) uses.poll();
        return uses.size();
    }

    // секундомер, а если заданы минуты, то обратный отсчёт
    static String time() {
        long ms = saved + (running ? System.currentTimeMillis() - started : 0);
        int limit = Config.INSTANCE.timerMinutes;
        if (limit > 0) ms = Math.max(0, limit * 60000L - ms);
        return String.format("%02d:%02d", ms / 60000, ms / 1000 % 60);
    }

    static void register(KeyMapping.Category cat) {
        KeyMapping start = KeyBindingHelper.registerKeyBinding(new KeyMapping("Таймер: старт/пауза",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, cat));
        KeyMapping reset = KeyBindingHelper.registerKeyBinding(new KeyMapping("Таймер: сброс",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, cat));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (start.consumeClick()) {
                long now = System.currentTimeMillis();
                if (running) saved += now - started; else started = now;
                running = !running;
            }
            while (reset.consumeClick()) { running = false; saved = 0; }
            var p = mc.player;
            if (p == null || mc.level == null) return;
            Config c = Config.INSTANCE;

            boolean attack = mc.options.keyAttack.isDown();
            if (attack && !wasAttack) clicks.add(System.currentTimeMillis());
            wasAttack = attack;
            boolean use = mc.options.keyUse.isDown();
            if (use && !wasUse) uses.add(System.currentTimeMillis());
            wasUse = use;

            if (c.autoSprint && mc.options.keyUp.isDown()) { mc.options.keySprint.setDown(true); forced = true; }
            else if (forced) { mc.options.keySprint.setDown(false); forced = false; }

            // нажал Shift один раз — сидишь, нажал ещё раз — встал
            if (c.toggleSneak && mc.screen == null) {
                var key = mc.options.keyShift;
                boolean pressed = com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow(),
                        KeyBindingHelper.getBoundKeyOf(key).getValue());
                if (pressed && !wasSneak) sneaking = !sneaking;
                wasSneak = pressed;
                key.setDown(sneaking);
            } else if (sneaking) { sneaking = false; mc.options.keyShift.setDown(false); }

            if (mc.isPaused() || p.isInvisible()) return;
            var dust = new DustParticleOptions(Config.COLORS[c.color] & 0xFFFFFF, 0.8f);
            double yaw = Math.toRadians(p.yBodyRot);
            double fx = -Math.sin(yaw), fz = Math.cos(yaw);
            if (c.swordTrail && p.swinging && p.getMainHandItem().is(net.minecraft.tags.ItemTags.SWORDS)) {
                var look = p.getLookAngle();
                for (int i = -3; i <= 3; i++)
                    mc.level.addParticle(dust, p.getX() + look.x * 1.5 + fz * i * 0.2, p.getEyeY() + look.y * 1.5 - 0.3,
                            p.getZ() + look.z * 1.5 - fx * i * 0.2, 0, 0, 0);
            }
        });
    }
}
