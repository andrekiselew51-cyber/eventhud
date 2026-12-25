package dev.eventhud.mixin;

import dev.eventhud.Handy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class TotemMixin {
    @Inject(method = "handleEntityEvent", at = @At("TAIL"), require = 0)
    private void eventhud$totem(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        var mc = Minecraft.getInstance();
        if (packet.getEventId() == 35 && mc.level != null && packet.getEntity(mc.level) == mc.player) Handy.totem();
    }
}
