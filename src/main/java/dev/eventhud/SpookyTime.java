package dev.eventhud;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** SpookyTime: цена за штуку и дешёвые лоты на /ah, таймеры после особых предметов. Сам мод ничего не покупает. */
class SpookyTime {
    private static final Pattern NUMBER = Pattern.compile("\\d[\\d ,.\\u00a0']*");
    static final String[] ITEMS = {"Трапка", "Пласт", "Явная пыль", "Дезориентация"};
    private static final Pattern[] MATCH = {Pattern.compile("трапк"), Pattern.compile("пласт(?!ин)"),
            Pattern.compile("явная пыль"), Pattern.compile("дезориент")};
    private static final long[] used = new long[4];

    /** Цена лота из описания вещи или -1. */
    static long price(ItemStack stack) {
        var lore = stack.get(DataComponents.LORE);
        if (lore == null) return -1;
        for (Component line : lore.lines()) {
            String t = line.getString().replaceAll("§.", "").toLowerCase(Locale.ROOT);
            if (!(t.contains("цен") || t.contains("ценa") || t.contains("price")) || t.contains("за шт") || t.contains("за 1"))
                continue;
            var m = NUMBER.matcher(t);
            if (!m.find()) continue;
            String digits = m.group().replaceAll("\\D", "");
            if (!digits.isEmpty() && digits.length() < 16) return Long.parseLong(digits);
        }
        return -1;
    }

    private static String money(double v) {
        return "$" + String.format(Locale.US, v < 10 ? "%,.2f" : "%,.0f", v);
    }

    static void register() {
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (!Config.INSTANCE.unitPrice || stack.getCount() < 2) return;
            long price = price(stack);
            if (price > 0) lines.add(Component.literal("§aЗа штуку: " + money(price / (double) stack.getCount())));
        });
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof ContainerScreen chest)) return;
            String title = screen.getTitle().getString().toLowerCase(Locale.ROOT);
            if (!(title.contains("аукцион") || title.contains("поиск") || title.contains("auction"))) return;
            var cheap = new ArrayList<Slot>();
            long[] scanned = {0};
            ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> {
                if (!Config.INSTANCE.cheapGreen) return;
                if (System.currentTimeMillis() - scanned[0] > 250) {
                    scanned[0] = System.currentTimeMillis();
                    find(chest, cheap);
                }
                var at = (dev.eventhud.mixin.ContainerPosAccessor) chest;
                for (Slot slot : cheap) {
                    int x = at.eventhud$left() + slot.x, y = at.eventhud$top() + slot.y;
                    g.fill(x, y, x + 16, y + 16, 0x5000FF40);
                    g.fill(x - 1, y - 1, x + 17, y, 0xFF33FF55);
                    g.fill(x - 1, y + 16, x + 17, y + 17, 0xFF33FF55);
                    g.fill(x - 1, y, x, y + 16, 0xFF33FF55);
                    g.fill(x + 16, y, x + 17, y + 16, 0xFF33FF55);
                }
            });
        });
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (level.isClientSide()) used(player.getItemInHand(hand));
            return InteractionResult.PASS;
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level.isClientSide()) used(player.getItemInHand(hand));
            return InteractionResult.PASS;
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "spooky"), (g, delta) -> draw(g));
    }

    // дешёвый лот: такая же вещь, а за штуку заметно меньше середины по странице
    private static void find(ContainerScreen chest, List<Slot> out) {
        out.clear();
        var groups = new HashMap<String, List<Slot>>();
        for (Slot slot : chest.getMenu().slots) {
            ItemStack s = slot.getItem();
            if (slot.container == Minecraft.getInstance().player.getInventory() || s.isEmpty() || price(s) <= 0) continue;
            groups.computeIfAbsent(s.getItem() + s.getHoverName().getString(), k -> new ArrayList<>()).add(slot);
        }
        double limit = 1 - Config.INSTANCE.cheapPercent / 100.0;
        for (var list : groups.values()) {
            if (list.size() < 3) continue;
            double[] unit = list.stream().mapToDouble(SpookyTime::unit).sorted().toArray();
            double middle = unit[unit.length / 2];
            for (Slot slot : list) if (unit(slot) <= middle * limit) out.add(slot);
        }
    }

    private static double unit(Slot slot) { return price(slot.getItem()) / (double) slot.getItem().getCount(); }

    private static void used(ItemStack stack) {
        if (!Config.INSTANCE.itemTimers || stack.isEmpty()) return;
        String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
        for (int i = 0; i < MATCH.length; i++)
            if (MATCH[i].matcher(name).find() && System.currentTimeMillis() - used[i] > 1000)
                used[i] = System.currentTimeMillis();
    }

    static int seconds(int i) {
        Config c = Config.INSTANCE;
        return new int[]{c.trapSeconds, c.layerSeconds, c.dustSeconds, c.disorientSeconds}[i];
    }

    // отсчёт, если время задано в меню; иначе сколько прошло после применения
    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!Config.INSTANCE.itemTimers || mc.player == null || mc.options.hideGui) return;
        int y = g.guiHeight() / 2 + 58;
        for (int i = 0; i < ITEMS.length; i++) {
            if (used[i] == 0) continue;
            long passed = (System.currentTimeMillis() - used[i]) / 1000;
            int total = seconds(i);
            if (passed > (total > 0 ? total + 3 : 60)) continue;
            String text = ITEMS[i] + (total <= 0 ? ": прошло " + passed + " с"
                    : passed >= total ? ": готово" : ": " + (total - passed) + " с");
            g.drawCenteredString(mc.font, text, g.guiWidth() / 2, y,
                    total > 0 && passed >= total ? 0xFF55FF55 : 0xFFFFD060);
            y += 11;
        }
    }
}
