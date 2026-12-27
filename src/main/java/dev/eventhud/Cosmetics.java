package dev.eventhud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;

public class Cosmetics {
    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.level == null || mc.isPaused() || p.isInvisible()) return;
            Config c = Config.INSTANCE;
            if (c.halo && p.tickCount % 4 == 0) {
                double a = p.tickCount * 0.3;
                mc.level.addParticle(ParticleTypes.WAX_ON, p.getX() + Math.cos(a) * 0.4,
                        p.getY() + 2.2, p.getZ() + Math.sin(a) * 0.4, 0, 0, 0);
            }
            if (c.trail && p.tickCount % 2 == 0 && p.getDeltaMovement().horizontalDistanceSqr() > 0.005)
                mc.level.addParticle(ParticleTypes.END_ROD, p.getX(), p.getY() + 0.1, p.getZ(), 0, 0, 0);
        });
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && Config.INSTANCE.swordFx && player.getItemInHand(hand).is(ItemTags.SWORDS))
                for (int i = 0; i < 12; i++)
                    level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, entity.getX(), entity.getY() + 1, entity.getZ(),
                            (Math.random() - 0.5) * 0.3, Math.random() * 0.2, (Math.random() - 0.5) * 0.3);
            return InteractionResult.PASS;
        });
    }
}
