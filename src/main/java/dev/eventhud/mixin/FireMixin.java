package dev.eventhud.mixin;

import dev.eventhud.Config;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(ScreenEffectRenderer.class)
public class FireMixin {
    @Inject(method = "renderFire", at = @At("HEAD"), cancellable = true, require = 0)
    private static void eventhud$noFire(CallbackInfo ci) { if (Config.INSTANCE.noFire) ci.cancel(); }
}
