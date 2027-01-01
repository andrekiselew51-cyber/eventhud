package dev.eventhud;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.Map;
import java.util.TreeMap;

/** Счётчик зелий, значения еды и своя анимация тотема. */
public class Handy {
    private static long popped, counted;
    private static final TreeMap<String, Integer> found = new TreeMap<>();

    static void register() {
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            var food = stack.get(DataComponents.FOOD);
            if (food != null && Config.INSTANCE.foodInfo)
                lines.add(Component.literal(String.format("§6Голод +%d, сытость +%.1f", food.nutrition(), food.saturation())));
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "handy"), (g, delta) -> draw(g));
    }

    /** Вызывается, когда у тебя сработал тотем. */
    public static void totem() {
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.level == null || !Config.INSTANCE.totemShow) return;
        popped = System.currentTimeMillis();
        for (int i = 0; i < 60; i++) {
            double a = i * Math.PI / 30;
            mc.level.addParticle(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(),
                    Math.cos(a) * 0.3, 0.02, Math.sin(a) * 0.3);
        }
        p.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 0.7f);
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.options.hideGui) return;
        Config c = Config.INSTANCE;
        int w = g.guiWidth(), h = g.guiHeight();

        long age = System.currentTimeMillis() - popped;
        if (age < 1500) { // золотая рамка расходится и гаснет
            float k = age / 1500f;
            int alpha = (int) (200 * (1 - k)) << 24;
            for (int ring = 0; ring < 3; ring++) {
                int in = ring * 10 + (int) (k * 40);
                int col = (alpha & 0xFF000000) | (ring == 1 ? 0xFFF2A0 : 0xF8C020);
                g.fill(in, in, w - in, in + 3, col);
                g.fill(in, h - in - 3, w - in, h - in, col);
                g.fill(in, in + 3, in + 3, h - in - 3, col);
                g.fill(w - in - 3, in + 3, w - in, h - in - 3, col);
            }
            int left = 0;
            var inv = p.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++)
                if (inv.getItem(i).is(Items.TOTEM_OF_UNDYING)) left += inv.getItem(i).getCount();
            g.drawCenteredString(mc.font, "Тотем сработал! Осталось: " + left, w / 2, h / 2 - 50, 0xFFFFE060);
        }

        if (!c.potions) return;
        if (System.currentTimeMillis() - counted >= 500) {
            counted = System.currentTimeMillis();
            found.clear();
            var inv = p.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) count(found, inv.getItem(i));
        }
        if (found.isEmpty()) return;
        Style.begin(g, "potions", w - 4, h / 2f + 50);
        int y = h / 2 + 50;
        for (Map.Entry<String, Integer> e : found.entrySet()) {
            String text = e.getKey() + " x" + e.getValue();
            g.drawString(mc.font, text, w - 6 - mc.font.width(text), y, UI.accent());
            y += 11;
            if (y > h - 60) break;
        }
        Style.end(g);
    }

    // зелья в инвентаре и внутри мешочков
    private static void count(Map<String, Integer> found, ItemStack stack) {
        if (stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION))
            found.merge(stack.getHoverName().getString(), stack.getCount(), Integer::sum);
        var bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null) for (ItemStack inside : bundle.items()) count(found, inside);
    }
}
