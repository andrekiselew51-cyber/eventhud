package dev.eventhud.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eventhud.Config;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public class HandMixin {
    // убирает покачивание рук при повороте камеры
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"))
    private void still(float frame, PoseStack pose, SubmitNodeCollector nodes,
                       net.minecraft.client.player.LocalPlayer p, int light, CallbackInfo ci) {
        if (!Config.INSTANCE.staticHands) return;
        p.xBob = p.xBobO = p.getViewXRot(frame);
        p.yBob = p.yBobO = p.getViewYRot(frame);
    }

    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void move(AbstractClientPlayer player, float frame, float pitch, InteractionHand hand, float attack,
                      ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector nodes, int light, CallbackInfo ci) {
        Config c = Config.INSTANCE;
        boolean right = (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
        pose.pushPose();
        if (right) pose.translate(c.rightX, c.rightY, c.rightZ);
        else pose.translate(c.leftX, c.leftY, c.leftZ);
        if (c.handSize != 1) {
            // руки (и предмет в них) меньше: масштаб вокруг точки, где рука держит предмет
            double hx = right ? 0.56 : -0.56;
            float k = (float) c.handSize;
            pose.translate(hx, -0.52, -0.72);
            pose.scale(k, k, k);
            pose.translate(-hx, 0.52, 0.72);
        }
        if (stack.is(net.minecraft.tags.ItemTags.SWORDS) && c.swordSize != 1) {
            // масштаб вокруг точки, где меч находится в руке
            double px = right ? 0.56 : -0.56;
            float s = (float) c.swordSize;
            pose.translate(px, -0.52, -0.72);
            pose.scale(s, s, s);
            pose.translate(-px, 0.52, 0.72);
        }
        if (stack.is(net.minecraft.tags.ItemTags.SWORDS))
            dev.eventhud.Swords.apply(pose, right, c.noSwing ? 0 : player.getAttackAnim(frame)
                    * (hand == player.swingingArm ? 1 : 0), player.tickCount + frame);
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void restore(AbstractClientPlayer player, float frame, float pitch, InteractionHand hand, float attack,
                         ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector nodes, int light, CallbackInfo ci) {
        pose.popPose();
    }

    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private ItemStack eventhud$skin(ItemStack stack) { return dev.eventhud.Skins.sword(stack); }

    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private float swing(float attack) {
        // свой стиль заменяет обычный взмах меча
        var me = net.minecraft.client.Minecraft.getInstance().player;
        boolean custom = Config.INSTANCE.swingStyle != 0 && me != null
                && me.getMainHandItem().is(net.minecraft.tags.ItemTags.SWORDS);
        return Config.INSTANCE.noSwing || custom ? 0 : attack;
    }

    @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private float equip(float height) { return Config.INSTANCE.noEquip ? 0 : height; }
}
