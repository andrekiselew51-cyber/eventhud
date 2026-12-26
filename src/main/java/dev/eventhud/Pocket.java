package dev.eventhud;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Шалкер, замок слота, копирование координат, подбор предметов, таймер динамита, статистика сессии. */
public class Pocket {
    private static Map<String, Integer> before;
    private static final Map<String, Integer> gained = new LinkedHashMap<>();
    private static final Map<String, Long> until = new LinkedHashMap<>();
    private static double walked, lastX, lastZ;
    private static long started;

    public static boolean locked(int slot) {
        return slot >= 0 && slot < 9 && (Config.INSTANCE.lockedSlots & (1 << slot)) != 0;
    }

    public static void warn() {
        var p = Minecraft.getInstance().player;
        if (p != null) p.displayClientMessage(Component.literal("Слот под замком (K, чтобы снять)"), true);
    }

    /** Та же настройка «Ведущая рука», что и в самой игре, только в одну кнопку. */
    static void otherHand() {
        var mc = Minecraft.getInstance();
        var arm = mc.options.mainHand().get().getOpposite();
        mc.options.mainHand().set(arm);
        mc.options.broadcastOptions();
        mc.options.save();
        if (mc.player != null) mc.player.displayClientMessage(Component.literal(
                arm == net.minecraft.world.entity.HumanoidArm.LEFT ? "Теперь левая рука" : "Теперь правая рука"), true);
    }

    private static boolean named(net.minecraft.world.item.ItemStack stack, String part) {
        return !stack.isEmpty() && stack.getHoverName().getString().toLowerCase(java.util.Locale.ROOT).contains(part);
    }

    /**
     * Кнопка берёт в руку вещь из панели быстрого доступа — то же, что нажать её цифру.
     * В инвентаре ничего не переставляет и сам вещь не использует.
     */
    private static void quick(KeyMapping.Category cat, String title, int code, String missing,
                              java.util.function.Predicate<net.minecraft.world.item.ItemStack> wanted) {
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(title, InputConstants.Type.KEYSYM, code, cat));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) {
                var p = mc.player;
                if (p == null) continue;
                var inv = p.getInventory();
                boolean found = false;
                // начиная со следующего слота: повторное нажатие берёт следующую такую вещь
                for (int i = 1; i <= 9 && !found; i++) {
                    int slot = (inv.getSelectedSlot() + i) % 9;
                    if (wanted.test(inv.getItem(slot))) {
                        inv.setSelectedSlot(slot);
                        found = true;
                    }
                }
                if (!found) p.displayClientMessage(Component.literal(missing + " нет в панели быстрого доступа"), true);
            }
        });
    }

    static void register(KeyMapping.Category cat) {
        KeyMapping lock = KeyBindingHelper.registerKeyBinding(new KeyMapping("Замок на слот",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, cat));
        KeyMapping copy = KeyBindingHelper.registerKeyBinding(new KeyMapping("Скопировать координаты",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, cat));
        KeyMapping hand = KeyBindingHelper.registerKeyBinding(new KeyMapping("Сменить ведущую руку",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, cat));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (hand.consumeClick()) if (mc.player != null) otherHand();
        });
        quick(cat, "Достать: тотем", GLFW.GLFW_KEY_Z, "Тотема", st -> st.is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
        quick(cat, "Достать: сферу", GLFW.GLFW_KEY_Y, "Сферы", st -> named(st, "сфер"));
        quick(cat, "Достать: трапку", GLFW.GLFW_KEY_U, "Трапки", st -> named(st, "трапк"));
        quick(cat, "Достать: зачарованное яблоко", GLFW.GLFW_KEY_I, "Зачарованного яблока",
                st -> st.is(net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE));
        quick(cat, "Достать: золотое яблоко", GLFW.GLFW_KEY_O, "Золотого яблока",
                st -> st.is(net.minecraft.world.item.Items.GOLDEN_APPLE));
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> shulker(stack, lines));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.level == null) {
                before = null;
                started = 0;
                return;
            }
            Config c = Config.INSTANCE;
            while (lock.consumeClick()) {
                int slot = p.getInventory().getSelectedSlot();
                c.lockedSlots ^= 1 << slot;
                Config.save();
                p.displayClientMessage(Component.literal("Слот " + (slot + 1)
                        + (locked(slot) ? ": замок поставлен" : ": замок снят")), true);
            }
            while (copy.consumeClick()) {
                mc.keyboardHandler.setClipboard(p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ());
                p.displayClientMessage(Component.literal("Координаты скопированы"), true);
            }
            if (started == 0) {
                started = System.currentTimeMillis();
                walked = 0;
                lastX = p.getX();
                lastZ = p.getZ();
            }
            double step = Math.hypot(p.getX() - lastX, p.getZ() - lastZ);
            if (step < 10) walked += step; // телепорты не считаем
            lastX = p.getX();
            lastZ = p.getZ();
            if (!c.pickups) { before = null; gained.clear(); until.clear(); }
            else if (p.tickCount % 5 == 0) pickups(mc, c); // четыре раза в секунду достаточно
            if (c.tntTimer && p.tickCount % 2 == 0)
                for (var e : mc.level.entitiesForRendering())
                    if (e instanceof PrimedTnt tnt) {
                        tnt.setCustomName(Component.literal(String.format(Locale.ROOT, "%.1f с", tnt.getFuse() / 20f)));
                        tnt.setCustomNameVisible(true);
                    }
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "pocket"), (g, delta) -> draw(g));
    }

    // сравниваем инвентарь с прошлым тиком; пока открыт какой-то экран, не считаем
    private static void pickups(Minecraft mc, Config c) {
        Map<String, Integer> now = new LinkedHashMap<>();
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) add(now, inv.getItem(i));
        if (c.pickups && before != null && mc.screen == null)
            now.forEach((name, count) -> {
                int more = count - before.getOrDefault(name, 0);
                if (more > 0) {
                    gained.merge(name, more, Integer::sum);
                    until.put(name, System.currentTimeMillis() + 3000);
                }
            });
        before = now;
        long time = System.currentTimeMillis();
        until.entrySet().removeIf(e -> {
            if (e.getValue() > time) return false;
            gained.remove(e.getKey());
            return true;
        });
    }

    private static void add(Map<String, Integer> to, ItemStack s) {
        if (!s.isEmpty()) to.merge(s.getHoverName().getString(), s.getCount(), Integer::sum);
    }

    private static void shulker(ItemStack stack, List<Component> lines) {
        if (!Config.INSTANCE.shulkerView) return;
        var box = stack.get(DataComponents.CONTAINER);
        if (box == null) return;
        Map<String, Integer> all = new LinkedHashMap<>();
        for (ItemStack s : box.nonEmptyItems()) add(all, s);
        if (all.isEmpty()) return;
        lines.add(Component.literal("Всего внутри:").withStyle(ChatFormatting.AQUA));
        var sorted = new ArrayList<>(all.entrySet());
        sorted.sort((a, b) -> b.getValue() - a.getValue());
        for (int i = 0; i < Math.min(12, sorted.size()); i++)
            lines.add(Component.literal(" " + sorted.get(i).getValue() + " × " + sorted.get(i).getKey())
                    .withStyle(ChatFormatting.GRAY));
        if (sorted.size() > 12)
            lines.add(Component.literal(" …и ещё видов: " + (sorted.size() - 12)).withStyle(ChatFormatting.DARK_GRAY));
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        Config c = Config.INSTANCE;
        for (int i = 0; i < 9; i++)
            if (locked(i)) {
                int x = g.guiWidth() / 2 - 91 + i * 20 + 2, y = g.guiHeight() - 21;
                g.fill(x, y + 2, x + 6, y + 7, 0xFFFFCC33);
                g.fill(x + 1, y, x + 5, y + 1, 0xFFFFCC33);
                g.fill(x + 1, y, x + 2, y + 2, 0xFFFFCC33);
                g.fill(x + 4, y, x + 5, y + 2, 0xFFFFCC33);
            }
        int y = g.guiHeight() - 60;
        for (var e : gained.entrySet()) {
            String text = "+" + e.getValue() + " " + e.getKey();
            g.drawString(mc.font, text, g.guiWidth() - mc.font.width(text) - 6, y, 0xFF9CFF9C);
            y -= 11;
            if (y < g.guiHeight() / 2) break;
        }
        if (c.sessionInfo && started != 0) {
            long min = (System.currentTimeMillis() - started) / 60000;
            String text = "Сессия " + min / 60 + " ч " + min % 60 + " мин · пройдено " + (long) walked + " бл.";
            g.drawString(mc.font, text, g.guiWidth() - mc.font.width(text) - 6, g.guiHeight() - 46 + 36 - 10, 0xFFFFFFFF);
        }
    }
}
