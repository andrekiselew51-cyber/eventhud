package dev.eventhud.mixin;

import dev.eventhud.Config;
import dev.eventhud.EventHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Пока зажат зум, колёсико меняет его силу, а не слот. */
@Mixin(MouseHandler.class)
public class ScrollMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true, require = 0)
    private void eventhud$zoom(long window, double sx, double sy, CallbackInfo ci) {
        Config c = Config.INSTANCE;
        if (!c.wheelZoom || sy == 0 || Minecraft.getInstance().screen != null
                || EventHud.ZOOM == null || !EventHud.ZOOM.isDown()) return;
        c.zoomPower = Math.max(1.5, Math.min(30, c.zoomPower * (sy > 0 ? 1.15 : 1 / 1.15)));
        ci.cancel();
    }
}
