package dev.eventhud.mixin;

import dev.eventhud.Config;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(GameRenderer.class)
public class HurtMixin {
    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void eventhud$noHurt(CallbackInfo ci) { if (Config.INSTANCE.noHurtCam) ci.cancel(); }
}
