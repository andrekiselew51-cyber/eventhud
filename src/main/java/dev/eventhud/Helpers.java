package dev.eventhud;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/** Маленькие подсказки у прицела и хотбара. */
public class Helpers {
    static void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "helpers"), (g, delta) -> draw(g));
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || mc.level == null || mc.options.hideGui) return;
        Config c = Config.INSTANCE;
        int w = g.guiWidth(), h = g.guiHeight();
        boolean survival = !p.isCreative() && !p.isSpectator();

        if (c.attackBar) {
            float power = p.getAttackStrengthScale(0);
            if (power < 1) {
                g.fill(w / 2 - 12, h / 2 + 12, w / 2 + 12, h / 2 + 15, 0x90000000);
                g.fill(w / 2 - 12, h / 2 + 12, w / 2 - 12 + (int) (24 * power), h / 2 + 15, UI.accent());
            }
        }
        if (c.saturation && survival)
            g.drawString(mc.font, String.format("Сытость %.1f", p.getFoodData().getSaturationLevel()),
                    w / 2 + 96, h - 32, 0xFFFFD24A);
        if (c.hungerWarn && survival && p.getFoodData().getFoodLevel() <= 6)
            g.drawCenteredString(mc.font, "Пора поесть", w / 2, h / 2 + 56, 0xFFFFAA00);

        if (c.totemWarn && survival && !p.getOffhandItem().is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING))
            g.drawCenteredString(mc.font, "Нет тотема в руке", w / 2, h / 2 + 92, 0xFFFF5555);
        if (c.fullWarn && survival && inventoryFull(p))
            g.drawCenteredString(mc.font, "Инвентарь полон", w / 2, h / 2 + 104, 0xFFFFAA00);

        var held = p.getMainHandItem();
        if (held.isEmpty()) return;
        if (c.itemCooldown) {
            float left = p.getCooldowns().getCooldownPercent(held, 0);
            if (left > 0)
                g.drawCenteredString(mc.font, "Перезарядка " + Math.round(left * 100) + "%", w / 2, h / 2 + 68, 0xFFFF7777);
        }
        if (c.heldItem) {
            String text = held.getHoverName().getString() + " x" + held.getCount();
            if (held.isDamageableItem()) text += "  (" + (held.getMaxDamage() - held.getDamageValue()) + ")";
            g.drawString(mc.font, text, w / 2 - 91, h - 62, UI.accent());
        }
    }

    // без Stream — проще и не собирает лямбды с коробками на каждом кадре
    private static boolean inventoryFull(net.minecraft.world.entity.player.Player p) {
        for (var s : p.getInventory().getNonEquipmentItems())
            if (s.isEmpty()) return false;
        return true;
    }
}
