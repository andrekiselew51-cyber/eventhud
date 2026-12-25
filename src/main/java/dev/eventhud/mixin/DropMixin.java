package dev.eventhud.mixin;

import dev.eventhud.Pocket;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Замок: из закрытого слота нельзя выбросить кнопкой Q. */
@Mixin(LocalPlayer.class)
public class DropMixin {
    @Inject(method = "drop", at = @At("HEAD"), cancellable = true, require = 0)
    private void eventhud$lock(boolean all, CallbackInfoReturnable<Boolean> cir) {
        if (Pocket.locked(((LocalPlayer) (Object) this).getInventory().getSelectedSlot())) {
            Pocket.warn();
            cir.setReturnValue(false);
        }
    }
}
