package dev.eventhud;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Бинды: кнопка берёт нужную вещь из панели быстрого доступа — в левую руку или выбирает её слот.
 * Мод ничего не использует сам и не лезет в инвентарь.
 */
class Binds {
    private record Bind(String name, Predicate<ItemStack> fits, KeyMapping key) {}

    static void register(KeyMapping.Category cat) {
        Bind[] binds = {
                bind(cat, "тотем", GLFW.GLFW_KEY_Z, s -> s.is(Items.TOTEM_OF_UNDYING)),
                bind(cat, "сфера", GLFW.GLFW_KEY_Y, s -> named(s, "сфер")),
                bind(cat, "трапка", GLFW.GLFW_KEY_U, s -> named(s, "трапк")),
                bind(cat, "чарка", GLFW.GLFW_KEY_I, s -> s.is(Items.ENCHANTED_GOLDEN_APPLE)),
                bind(cat, "золотое яблоко", GLFW.GLFW_KEY_O, s -> s.is(Items.GOLDEN_APPLE)),
        };
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null) return;
            for (Bind b : binds) while (b.key().consumeClick()) {
                var inventory = p.getInventory();
                int now = inventory.getSelectedSlot();
                int found = -1;
                // начинаем со следующего слота: повторное нажатие переберёт одинаковые вещи
                for (int i = 1; i <= 9 && found < 0; i++) {
                    ItemStack stack = inventory.getItem((now + i) % 9);
                    if (!stack.isEmpty() && b.fits().test(stack)) found = (now + i) % 9;
                }
                if (Config.INSTANCE.bindsOffhand && !p.isSpectator()) toOffhand(mc, b, found);
                else if (found >= 0) inventory.setSelectedSlot(found);
                else p.displayClientMessage(Component.literal("На панели нет: " + b.name()), true);
            }
        });
    }

    private static long swapped;

    /** То же, что выбрать слот, нажать F и вернуться назад: вещь в левой руке, оружие остаётся в правой. */
    private static void toOffhand(Minecraft mc, Bind b, int slot) {
        var p = mc.player;
        ItemStack held = p.getOffhandItem();
        if (!held.isEmpty() && b.fits().test(held)) {
            p.displayClientMessage(Component.literal("Уже в левой руке: " + b.name()), true);
            return;
        }
        if (slot < 0) {
            p.displayClientMessage(Component.literal("На панели нет: " + b.name()), true);
            return;
        }
        // ждём ответ сервера, иначе второе нажатие поменяет руки обратно
        if (System.currentTimeMillis() - swapped < 300) return;
        swapped = System.currentTimeMillis();
        int before = p.getInventory().getSelectedSlot();
        p.connection.send(new ServerboundSetCarriedItemPacket(slot));
        p.connection.send(new ServerboundPlayerActionPacket(
                ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
        p.connection.send(new ServerboundSetCarriedItemPacket(before));
    }

    private static Bind bind(KeyMapping.Category cat, String name, int code, Predicate<ItemStack> fits) {
        var key = KeyBindingHelper.registerKeyBinding(new KeyMapping("Взять: " + name,
                InputConstants.Type.KEYSYM, code, cat));
        return new Bind(name, fits, key);
    }

    /** Особые вещи серверов узнаём по названию. */
    private static boolean named(ItemStack stack, String part) {
        return stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(part);
    }
}
