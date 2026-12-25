package dev.eventhud.mixin;

import dev.eventhud.Pocket;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Замок действует и на Q внутри инвентаря. */
@Mixin(AbstractContainerScreen.class)
public class SlotMixin {
    @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true, require = 0)
    private void eventhud$lock(Slot slot, int id, int button, ClickType type, CallbackInfo ci) {
        if (type == ClickType.THROW && slot != null && slot.container instanceof Inventory
                && Pocket.locked(slot.getContainerSlot())) {
            Pocket.warn();
            ci.cancel();
        }
    }
}
