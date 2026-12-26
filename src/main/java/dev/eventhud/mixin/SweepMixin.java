package dev.eventhud.mixin;

import dev.eventhud.Config;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Зажал Shift и левую кнопку, провёл по вещам — каждая перекладывается, как при Shift+клике. */
@Mixin(AbstractContainerScreen.class)
public abstract class SweepMixin {
    @Shadow protected Slot hoveredSlot;
    @Shadow @Final protected AbstractContainerMenu menu;
    @Shadow protected abstract void slotClicked(Slot slot, int id, int button, ClickType type);
    @Unique private Slot eventhud$last;

    @Inject(method = "mouseClicked", at = @At("HEAD"), require = 0)
    private void eventhud$start(MouseButtonEvent event, boolean twice, CallbackInfoReturnable<Boolean> cir) {
        eventhud$last = hoveredSlot; // эту вещь переложит сама игра
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), require = 0)
    private void eventhud$sweep(MouseButtonEvent event, double dx, double dy, CallbackInfoReturnable<Boolean> cir) {
        Slot slot = hoveredSlot;
        if (!Config.INSTANCE.shiftSweep || event.button() != 0 || !event.hasShiftDown()
                || slot == null || slot == eventhud$last || !slot.hasItem() || !menu.getCarried().isEmpty()) return;
        eventhud$last = slot;
        slotClicked(slot, slot.index, 0, ClickType.QUICK_MOVE);
    }
}
