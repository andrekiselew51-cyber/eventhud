package dev.eventhud.mixin;

import dev.eventhud.Skins;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.SkyRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public class SkyMixin {
    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void eventhud$sky(ClientLevel level, float delta, Camera camera, SkyRenderState state, CallbackInfo ci) {
        if (dev.eventhud.Config.INSTANCE.noSky) { // небо, солнце и звёзды не рисуются совсем
            state.skybox = net.minecraft.world.level.dimension.DimensionType.Skybox.NONE;
            return;
        }
        if (Skins.skyIndex() == 0) return;
        state.skyColor = Skins.skyTop(state.skyColor);
        state.starBrightness = Skins.stars(state.starBrightness);
        state.sunriseAndSunsetColor = 0;
    }
}
