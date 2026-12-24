package dev.eventhud.mixin;

import dev.eventhud.Config;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Level.class)
public class RainMixin {
    @Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true, require = 0)
    private void eventhud$noRain(float delta, CallbackInfoReturnable<Float> cir) {
        if (Config.INSTANCE.noRain && ((Level) (Object) this).isClientSide()) cir.setReturnValue(0f);
    }
}
