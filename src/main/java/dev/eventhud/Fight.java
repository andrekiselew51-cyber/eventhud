package dev.eventhud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** PvP: урон цифрами, отсчёт щита, панель у прицела и итоги боя. Только показывает, за игрока не играет. */
public class Fight {
    private record Pop(String text, long born, int shift) {}
    private static final List<Pop> pops = new ArrayList<>();
    private static float lastHealth = -1, taken;
    private static int hits, combo, best, shift;
    private static long lastEvent, summaryUntil;
    private static String summary = "";

    static void register() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, result) -> {
            if (level.isClientSide() && entity instanceof LivingEntity) {
                hits++;
                best = Math.max(best, ++combo);
                lastEvent = System.currentTimeMillis();
            }
            return InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.level == null) {
                lastHealth = -1;
                reset();
                return;
            }
            long now = System.currentTimeMillis();
            float health = p.getHealth() + p.getAbsorptionAmount();
            // только настоящий удар, а не кончившееся «поглощение»
            if (lastHealth >= 0 && p.hurtTime > 0 && lastHealth - health > 0.05f) {
                float lost = lastHealth - health;
                taken += lost;
                combo = 0;
                lastEvent = now;
                shift = (shift + 1) % 3;
                pops.add(new Pop("−" + hearts(lost) + " ❤", now, shift));
            }
            lastHealth = health;
            pops.removeIf(pop -> now - pop.born() > 1200);
            if (lastEvent != 0 && (now - lastEvent > 8000 || p.isDeadOrDying())) {
                if (hits >= 3 || taken >= 8) {
                    summary = "Итоги боя: ударов " + hits + " · лучшее комбо " + best + " · урона получено " + hearts(taken) + " ❤";
                    summaryUntil = now + 8000;
                }
                reset();
            }
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "fight"), (g, delta) -> draw(g));
    }

    private static void reset() {
        hits = combo = best = 0;
        taken = 0;
        lastEvent = 0;
    }

    // одно сердце — это 2 единицы здоровья
    private static String hearts(float health) {
        return String.format(Locale.ROOT, "%.1f", health / 2);
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.options.hideGui) return;
        Config c = Config.INSTANCE;
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        long now = System.currentTimeMillis();
        if (c.damageNumbers)
            for (Pop pop : pops) {
                long age = now - pop.born();
                int alpha = (int) Math.max(30, 255 * (1 - age / 1200f));
                g.drawString(mc.font, pop.text(), cx - 40 - pop.shift() * 8, cy - 6 - (int) (age / 60), alpha << 24 | 0xFF5555);
            }
        if (c.shieldTimer) {
            ItemStack shield = p.getOffhandItem().is(Items.SHIELD) ? p.getOffhandItem() : p.getMainHandItem();
            float left = shield.is(Items.SHIELD) ? p.getCooldowns().getCooldownPercent(shield, 0) : 0;
            if (left > 0) { // топор отключает щит на 5 секунд
                g.drawCenteredString(mc.font, String.format(Locale.ROOT, "Щит сломан: %.1f с", left * 5), cx, cy + 22, 0xFFFF7755);
                g.fill(cx - 40, cy + 33, cx + 40, cy + 35, 0x80000000);
                g.fill(cx - 40, cy + 33, cx - 40 + (int) (80 * left), cy + 35, 0xFFFF7755);
            }
        }
        if (c.crosshairPanel) {
            int totems = 0, apples = 0;
            var inv = p.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (s.is(Items.TOTEM_OF_UNDYING)) totems += s.getCount();
                else if (s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE)) apples += s.getCount();
            }
            int x = cx + 14, y = cy - 14;
            g.drawString(mc.font, "❤ " + hearts(p.getHealth() + p.getAbsorptionAmount()), x, y, 0xFFFF6666);
            if (totems > 0) {
                g.renderItem(new ItemStack(Items.TOTEM_OF_UNDYING), x - 2, y + 8);
                g.drawString(mc.font, String.valueOf(totems), x + 15, y + 12, 0xFFFFFFFF);
            }
            if (apples > 0) {
                g.renderItem(new ItemStack(Items.GOLDEN_APPLE), x - 2, y + 24);
                g.drawString(mc.font, String.valueOf(apples), x + 15, y + 28, 0xFFFFDD55);
            }
        }
        if (c.fightSummary && now < summaryUntil)
            g.drawCenteredString(mc.font, summary, cx, g.guiHeight() / 4, 0xFFFFFFFF);
    }
}
