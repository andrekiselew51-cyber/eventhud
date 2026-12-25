package dev.eventhud.mixin;

import dev.eventhud.Config;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** В турбо-режиме не рисуем далёкие сундуки, таблички, флаги, головы и горшки. */
@Mixin(BlockEntityRenderDispatcher.class)
public class BlockEntityMixin {
    @Shadow private Vec3 cameraPos;

    @Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true, require = 0)
    private void eventhud$far(BlockEntity be, float delta, ModelFeatureRenderer.CrumblingOverlay crumbling,
                              CallbackInfoReturnable<BlockEntityRenderState> cir) {
        if (Config.INSTANCE.turboSaved == null || cameraPos == null || crumbling != null) return;
        double limit;
        if (be instanceof SignBlockEntity || be instanceof BannerBlockEntity
                || be instanceof SkullBlockEntity || be instanceof DecoratedPotBlockEntity) limit = 32;
        else if (be instanceof ChestBlockEntity || be instanceof EnderChestBlockEntity) limit = 48;
        else return;
        if (be.getBlockPos().distToCenterSqr(cameraPos) > limit * limit) cir.setReturnValue(null);
    }
}
