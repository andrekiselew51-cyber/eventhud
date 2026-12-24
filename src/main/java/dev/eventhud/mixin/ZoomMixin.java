package dev.eventhud.mixin;

import dev.eventhud.EventHud;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class ZoomMixin {
    @org.spongepowered.asm.mixin.Unique private float eventhud$zoom = 1;
    @org.spongepowered.asm.mixin.Unique private long eventhud$last;

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void zoom(Camera camera, float delta, boolean world, CallbackInfoReturnable<Float> cir) {
        if (!world) return;
        var c = dev.eventhud.Config.INSTANCE;
        float goal = EventHud.ZOOM != null && EventHud.ZOOM.isDown() ? (float) c.zoomPower : 1;
        long now = System.nanoTime();
        float step = c.smoothZoom ? Math.min(1f, (now - eventhud$last) / 1e9f * 12) : 1;
        eventhud$last = now;
        eventhud$zoom += (goal - eventhud$zoom) * step;
        cir.setReturnValue(cir.getReturnValue() / eventhud$zoom);
    }
}
