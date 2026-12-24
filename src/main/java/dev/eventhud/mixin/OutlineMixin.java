package dev.eventhud.mixin;

import dev.eventhud.Config;
import dev.eventhud.Outline;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(LevelRenderer.class)
public class OutlineMixin {
    @ModifyVariable(method = "renderHitOutline", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int eventhud$color(int color) { return Outline.color(color); }

    @ModifyVariable(method = "renderHitOutline", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float eventhud$width(float width) { return width * (float) Config.INSTANCE.outlineWidth; }
}
