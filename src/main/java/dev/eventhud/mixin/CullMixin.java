package dev.eventhud.mixin;

import dev.eventhud.Config;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** В турбо-режиме не рисуем далёкую мелочь. Игроков и мобов не трогаем. */
@Mixin(EntityRenderDispatcher.class)
public class CullMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true, require = 0)
    private void eventhud$cull(Entity entity, Frustum frustum, double x, double y, double z,
                               CallbackInfoReturnable<Boolean> cir) {
        if (Config.INSTANCE.turboSaved == null) return;
        // далёкий скот и ручные животные без имени: сильно помогает возле ферм
        if (entity instanceof net.minecraft.world.entity.animal.Animal && !entity.hasCustomName() && !entity.isVehicle()
                && entity.distanceToSqr(x, y, z) > 48 * 48) cir.setReturnValue(false);
        // мелкая живность и картины: вблизи видно, вдалеке не рисуем
        var type = entity.getType();
        if ((type == EntityType.BAT || type == EntityType.COD || type == EntityType.SALMON || type == EntityType.TROPICAL_FISH
                || type == EntityType.SQUID || type == EntityType.GLOW_SQUID || type == EntityType.PAINTING)
                && !entity.hasCustomName() && entity.distanceToSqr(x, y, z) > 32 * 32) cir.setReturnValue(false);
        if (!(entity instanceof ItemEntity || entity instanceof ExperienceOrb
                || entity instanceof ArmorStand || entity instanceof ItemFrame)) return;
        if (entity.distanceToSqr(x, y, z) > 24 * 24) cir.setReturnValue(false);
    }
}
