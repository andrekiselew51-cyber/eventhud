package dev.eventhud.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface ContainerPosAccessor {
    @Accessor("leftPos") int eventhud$left();
    @Accessor("topPos") int eventhud$top();
}
