package dev.eventhud;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Крылья с картинкой на спине своего игрока. Видно только тебе (камера F5). */
public class WingsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    static final String[] FILES = {"angel", "demon", "butterfly", "flame", "ice", "rainbow",
            "shadow", "gold", "emerald", "sakura", "galaxy", "toxic",
            "fairy", "dragonfly", "mech", "crystal", "bat", "phoenix", "moon", "stars", "lightning", "leaves", "bones", "neon"};

    static Identifier texture(int style) {
        return Identifier.fromNamespaceAndPath("eventhud",
                "textures/wings/" + FILES[Math.floorMod(style, FILES.length)] + ".png");
    }

    private WingsLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }

    @SuppressWarnings("unchecked")
    static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?>)
                helper.register(new WingsLayer((RenderLayerParent<AvatarRenderState, PlayerModel>) (Object) renderer));
        });
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        Config c = Config.INSTANCE;
        var me = Minecraft.getInstance().player;
        int[] look = Looks.of(state);
        if (state.isInvisible || look == null || look[8] != 1) return;
        boolean mine = state.id == me.getId(); // у друзей размер и взмах обычные
        float flap = (float) (0.45 + 0.25 * Math.sin(state.ageInTicks * 0.15 * (mine ? c.wingSpeed : 1)));
        float size = mine ? (float) c.wingSize : 1;
        var type = RenderTypes.entityCutoutNoCull(texture(look[9]));
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        for (int side = -1; side <= 1; side += 2) {
            int s = side;
            pose.pushPose();
            pose.translate(s * 0.08f, 0.2f - (mine ? (float) c.wingHeight : 0), look[2] % GearLayer.PACKS.length == 0 ? 0.15f : 0.43f);
            pose.mulPose(Axis.YP.rotation(-s * flap));
            pose.scale(size, size, size);
            nodes.submitCustomGeometry(pose, type, (matrix, buffer) -> {
                vertex(buffer, matrix, 0, -0.45f, 0, 0, light);
                vertex(buffer, matrix, 0, 0.75f, 0, 1, light);
                vertex(buffer, matrix, s * 1.2f, 0.75f, 1, 1, light);
                vertex(buffer, matrix, s * 1.2f, -0.45f, 1, 0, light);
            });
            pose.popPose();
        }
        pose.popPose();
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose matrix, float x, float y, float u, float v, int light) {
        buffer.addVertex(matrix, x, y, 0).setColor(0xFFFFFFFF).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(matrix, 0, 0, 1);
    }
}
