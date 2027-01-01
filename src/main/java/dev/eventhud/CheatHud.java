package dev.eventhud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import java.util.ArrayList;
import java.util.Comparator;

/** Вид как в читах, без преимущества: список включённого, кольцо у цели под прицелом. */
class CheatHud {
    static final String[] RINGS = {"кольцо", "спираль", "орбиты"};
    static final String[] CIRCLES = {"огонь души", "звёзды", "пламя"};
    private static boolean grounded = true;

    /** Круг разлетается из-под ног, когда ты сам прыгаешь. */
    private static void jump(Minecraft mc) {
        var p = mc.player;
        boolean ground = p.onGround();
        if (grounded && !ground && p.getDeltaMovement().y > 0.2 && !p.isInvisible()) {
            var type = switch (Math.floorMod(Config.INSTANCE.circleStyle, CIRCLES.length)) {
                case 1 -> ParticleTypes.END_ROD;
                case 2 -> ParticleTypes.FLAME;
                default -> ParticleTypes.SOUL_FIRE_FLAME;
            };
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12, x = Math.cos(a), z = Math.sin(a);
                mc.level.addParticle(type, p.getX() + x * 0.4, p.getY() - 0.1, p.getZ() + z * 0.4,
                        x * 0.1, 0, z * 0.1);
            }
        }
        grounded = ground;
    }

    static void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "cheatlook"), (g, delta) -> draw(g));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level == null || mc.player == null || mc.isPaused()) return;
            if (Config.INSTANCE.jumpCircles) jump(mc);
            if (!Config.INSTANCE.targetRing) return;
            // только тот, на кого ты сам навёл прицел вблизи
            if (!(mc.crosshairPickEntity instanceof LivingEntity target) || target.isInvisible()) return;
            int style = Math.floorMod(Config.INSTANCE.ringStyle, RINGS.length);
            int age = mc.player.tickCount;
            double turn = age * 0.45, r = target.getBbWidth() * 0.8, high = target.getBbHeight();
            for (int i = 0; i < (style == 2 ? 3 : 2); i++) {
                double a = turn + i * (style == 2 ? Math.PI * 2 / 3 : Math.PI);
                double y = switch (style) {
                    case 1 -> (age * 0.04 + i * 0.5) % 1.0; // спираль вверх
                    case 2 -> 0.2 + i * 0.3;                // три орбиты на разной высоте
                    default -> 0.5 + 0.45 * Math.sin(age * 0.15);
                };
                mc.level.addParticle(ParticleTypes.WAX_OFF, target.getX() + Math.cos(a) * r,
                        target.getY() + high * y, target.getZ() + Math.sin(a) * r, 0, 0, 0);
            }
        });
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        Config c = Config.INSTANCE;
        if (mc.player == null || mc.options.hideGui) return;
        if (c.moduleList && !c.cardHud && mc.screen == null) list(g, mc, c);
    }

    private static final ArrayList<String> on = new ArrayList<>();
    private static final Comparator<String> BY_WIDTH =
            Comparator.comparingInt((String s) -> Minecraft.getInstance().font.width(s)).reversed();

    static java.util.List<String> enabled(Config c) {
        on.clear();
        add(c.turboSaved != null, "Турбо FPS");
        add(c.noSky, "Без неба");
        add(c.noRain, "Без дождя");
        add(c.noFire, "Без огня");
        add(c.noHurtCam, "Без тряски");
        add(c.arrows, "Стрелки локатора");
        add(c.seenArrows, "Стрелки к видимым");
        add(c.seenModel, "Моделька видимого");
        add(c.targetInfo, "Кто под прицелом");
        add(c.targetRing, "Кольцо цели");
        add(c.jumpCircles, "Круги прыжка");
        add(c.bindsOffhand, "Бинды");
        add(c.shiftSweep, "Быстрый сундук");
        add(c.wings, "Крылья");
        add(c.halo, "Нимб");
        add(c.trail, "След");
        return on;
    }

    // в правом нижнем углу, самые длинные сверху
    private static void list(GuiGraphics g, Minecraft mc, Config c) {
        enabled(c);
        on.sort(BY_WIDTH);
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
