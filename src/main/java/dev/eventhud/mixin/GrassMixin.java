package dev.eventhud.mixin;

import dev.eventhud.Config;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Не рисуем траву и мелкие цветы. Сами блоки остаются на месте. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public class GrassMixin {
    @Inject(method = "getRenderShape", at = @At("HEAD"), cancellable = true, require = 0)
    private void eventhud$grass(CallbackInfoReturnable<RenderShape> cir) {
        if (!Config.INSTANCE.noGrass) return;
        BlockState state = (BlockState) (Object) this;
        if (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN)
                || state.is(Blocks.LARGE_FERN) || state.is(Blocks.DEAD_BUSH) || state.is(BlockTags.SMALL_FLOWERS))
            cir.setReturnValue(RenderShape.INVISIBLE);
    }
}
