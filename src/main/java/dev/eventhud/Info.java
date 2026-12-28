package dev.eventhud;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Items;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

/** Дополнительные сведения на экране и скрытие лишних элементов. */
public class Info {
    private static final ArrayList<String> LINES = new ArrayList<>();

    static void register() {
        hide(VanillaHudElements.SCOREBOARD, () -> Config.INSTANCE.hideScoreboard);
        hide(VanillaHudElements.BOSS_BAR, () -> Config.INSTANCE.hideBossBar);
        hide(VanillaHudElements.STATUS_EFFECTS, () -> Config.INSTANCE.hideEffectIcons);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "info"), (g, delta) -> draw(g));
    }

    private static void hide(Identifier element, java.util.function.BooleanSupplier hidden) {
        HudElementRegistry.replaceElement(element,
                original -> (g, delta) -> { if (!hidden.getAsBoolean()) original.render(g, delta); });
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.level == null || mc.options.hideGui) return;
        Config c = Config.INSTANCE;
        int w = g.guiWidth(), h = g.guiHeight();

        // кто под прицелом: имя, здоровье, броня
        if (c.targetInfo && mc.crosshairPickEntity instanceof LivingEntity t && !t.isInvisible()) {
            String name = t.getDisplayName().getString();
            String stats = String.format("%.1f / %.0f хп, броня %d", t.getHealth(), t.getMaxHealth(), t.getArmorValue());
            int wide = Math.max(mc.font.width(name), mc.font.width(stats)) + 12;
            int x = w / 2 + 16, y = h / 2 - 14;
            Style.begin(g, "target", x, h / 2f);
            UI.panel(g, x, y, wide, 28);
            g.drawString(mc.font, name, x + 6, y + 4, 0xFFFFFFFF);
            g.drawString(mc.font, stats, x + 6, y + 15, UI.accent());
            float part = Math.max(0, Math.min(1, t.getHealth() / t.getMaxHealth()));
            g.fill(x + 3, y + 26, x + 3 + (int) ((wide - 6) * part), y + 27, 0xFFFF5555);
            Style.end(g);
        }

        var lines = LINES;
        lines.clear();
        if (c.gameTime) {
            long time = (mc.level.getDayTime() + 6000) % 24000;
            lines.add(String.format("Время мира %02d:%02d", time / 1000, time % 1000 * 60 / 1000));
        }
        if (c.weather) lines.add("Погода: " + (mc.level.isThundering() ? "гроза" : mc.level.isRaining() ? "дождь" : "ясно"));
        if (c.date) lines.add(LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
        if (c.xp) lines.add("Опыт: " + p.experienceLevel + " ур. " + Math.round(p.experienceProgress * 100) + "%");
        if (c.online && mc.getConnection() != null) lines.add("Игроков: " + mc.getConnection().getOnlinePlayers().size());
        if (c.height) lines.add("Высота: " + p.getBlockY());
        if (c.fall && !p.onGround() && p.fallDistance > 3) lines.add("Падение: " + (int) p.fallDistance + " м");
        if (c.elytra) {
            var chest = p.getItemBySlot(EquipmentSlot.CHEST);
            if (chest.is(Items.ELYTRA)) lines.add("Элитры: " + (chest.getMaxDamage() - chest.getDamageValue()));
        }
        Style.begin(g, "info", w - 6, h / 2f - 40);
        int y = h / 2 - 40;
        for (String t : lines) {
            g.drawString(mc.font, t, w - mc.font.width(t) - 6, y, UI.accent());
            y += 11;
        }
        Style.end(g);

        if (c.air && p.getAirSupply() < p.getMaxAirSupply())
            g.drawCenteredString(mc.font, "Воздух: " + Math.max(0, p.getAirSupply() / 20) + " с", w / 2, h / 2 + 80, 0xFF6BB8FF);
        if (c.bowPower && p.isUsingItem() && p.getUseItem().is(Items.BOW))
            g.drawCenteredString(mc.font, "Лук: " + Math.round(BowItem.getPowerForTime(p.getTicksUsingItem()) * 100) + "%",
                    w / 2, h / 2 + 20, UI.accent());

        // что лежит в рюкзаке, не открывая инвентарь
        if (c.inventory) {
            int x = w / 2 - 82, top = 60;
            Style.begin(g, "inventory", w / 2f, top);
            UI.panel(g, x, top, 164, 56);
            var inv = p.getInventory();
            for (int i = 0; i < 27; i++) {
                var stack = inv.getItem(9 + i);
                int sx = x + 2 + (i % 9) * 18, sy = top + 2 + (i / 9) * 18;
                g.renderItem(stack, sx, sy);
                g.renderItemDecorations(mc.font, stack, sx, sy);
            }
            Style.end(g);
        }
    }
}
