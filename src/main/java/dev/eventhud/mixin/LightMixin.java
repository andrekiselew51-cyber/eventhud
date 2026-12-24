package dev.eventhud.mixin;

import dev.eventhud.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(LightTexture.class)
public class LightMixin {
    @Redirect(method = "updateLightTexture",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
    private Object gamma(OptionInstance<?> option) {
        if (option == Minecraft.getInstance().options.gamma()) return Double.valueOf(Config.INSTANCE.brightness);
        return option.get();
    }
}
