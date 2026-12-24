package dev.eventhud.mixin;

import dev.eventhud.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class SwingMixin {
    @Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true)
    private void speed(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this == Minecraft.getInstance().player)
            cir.setReturnValue(Math.max(1, (int) Math.round(cir.getReturnValue() / Config.INSTANCE.swingSpeed)));
    }
}
