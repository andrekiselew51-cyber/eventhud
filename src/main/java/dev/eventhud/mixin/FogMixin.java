package dev.eventhud.mixin;

import dev.eventhud.Skins;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class FogMixin {
    // цвет горизонта под выбранное небо; в воде и лаве не трогаем
    @Inject(method = "computeFogColor", at = @At("RETURN"))
    private void eventhud$fog(Camera camera, float delta, ClientLevel level, int distance, float dark,
                              CallbackInfoReturnable<Vector4f> cir) {
        if (Skins.skyIndex() == 0 || camera.getFluidInCamera() != FogType.NONE) return;
        int col = Skins.skyHorizon();
        Vector4f v = cir.getReturnValue();
        v.set((col >> 16 & 255) / 255f, (col >> 8 & 255) / 255f, (col & 255) / 255f, v.w);
    }
}
