package dev.eventhud.mixin;

import dev.eventhud.Config;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** В турбо-режиме убираем декоративные частицы: дым, листья, капли, споры. */
@Mixin(ParticleEngine.class)
public class ParticleMixin {
    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true, require = 0)
    private void eventhud$skip(ParticleOptions options, double x, double y, double z,
                               double dx, double dy, double dz, CallbackInfoReturnable<Particle> cir) {
        if (Config.INSTANCE.turboSaved == null) return;
        var type = options.getType();
        if (type == ParticleTypes.SMOKE || type == ParticleTypes.LARGE_SMOKE || type == ParticleTypes.ASH
                || type == ParticleTypes.WHITE_ASH || type == ParticleTypes.RAIN || type == ParticleTypes.UNDERWATER
                || type == ParticleTypes.DRIPPING_WATER || type == ParticleTypes.FALLING_WATER
                || type == ParticleTypes.DRIPPING_LAVA || type == ParticleTypes.FALLING_LAVA
                || type == ParticleTypes.MYCELIUM || type == ParticleTypes.CHERRY_LEAVES
                || type == ParticleTypes.PALE_OAK_LEAVES || type == ParticleTypes.TINTED_LEAVES
                || type == ParticleTypes.PORTAL || type == ParticleTypes.REVERSE_PORTAL
                || type == ParticleTypes.ENCHANT || type == ParticleTypes.SNOWFLAKE
                || type == ParticleTypes.CRIMSON_SPORE || type == ParticleTypes.WARPED_SPORE
                || type == ParticleTypes.SPORE_BLOSSOM_AIR || type == ParticleTypes.FALLING_SPORE_BLOSSOM
                || type == ParticleTypes.EXPLOSION || type == ParticleTypes.EXPLOSION_EMITTER
                || type == ParticleTypes.FIREWORK
                || type == ParticleTypes.FIREFLY || type == ParticleTypes.CAMPFIRE_COSY_SMOKE)
            cir.setReturnValue(null);
    }
}
