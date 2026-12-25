package dev.eventhud;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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

/** Маски, шапки и рюкзаки на своём персонаже. Видно только тебе (F5). */
public class GearLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    static final String[] MASKS = {"нет", "лиса", "панда", "робот", "ниндзя", "кот", "визор", "череп", "демон"};
    static final String[] MASK_ID = {null, "fox", "panda", "robot", "ninja", "cat", "visor", "skull", "oni"};
    static final String[] HATS = {"нет", "корона", "цилиндр", "кепка", "колдун", "рога", "ушки", "новогодняя"};
    static final String[] HAT_ID = {null, "crown", "tophat", "cap", "wizard", "horns", "ears", "santa"};
    static final String[] PACKS = {"нет", "кожаный", "походный", "школьный", "розовый", "чёрный", "неон", "золотой", "космос"};
    static final String[] PACK_ID = {null, "leather", "tourist", "school", "pink", "black", "neon", "gold", "galaxy"};

    static final String[] CAPES = {"нет", "алый", "звёздный", "лесной", "королевский", "неон", "закат", "радуга", "ночь"};
    static final String[] CAPE_ID = {null, "red", "stars", "forest", "royal", "neon", "sunset", "rainbow", "night"};
    static final String[] PETS = {"нет", "слизень", "призрак", "пчёлка", "котик", "робот"};
    static final String[] PET_ID = {null, "slime", "ghost", "bee", "cat", "bot"};

    static final String[] GLASSES = {"нет", "чёрные", "тёмные", "розовые", "золотые", "неон", "закат"};
    static final String[] GLASSES_ID = {null, "black", "sun", "pink", "gold", "neon", "shade"};
    static final String[] SCARVES = {"нет", "алый", "синий", "зелёный", "радуга", "леденец", "чёрный"};
    static final String[] SCARF_ID = {null, "red", "blue", "green", "rainbow", "candy", "black"};
    static final String[] TAILS = {"нет", "лиса", "кот", "волк", "дракон", "кролик"};
    static final String[] TAIL_ID = {null, "fox", "cat", "wolf", "dragon", "bunny"};

    static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath("eventhud", "textures/cosmetic/" + name + ".png");
    }

    /** Картинка «как это выглядит на персонаже» для меню. */
    static Identifier picture(String name) {
        return Identifier.fromNamespaceAndPath("eventhud", "textures/preview/" + name + ".png");
    }

    private GearLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }

    @SuppressWarnings("unchecked")
    static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?>)
                helper.register(new GearLayer((RenderLayerParent<AvatarRenderState, PlayerModel>) (Object) renderer));
        });
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        Config c = Config.INSTANCE;
        var me = Minecraft.getInstance().player;
        if (state.isInvisible || me == null || state.id != me.getId()) return;
        int mask = Math.floorMod(c.mask, MASKS.length);
        int hat = Math.floorMod(c.hat, HATS.length);
        int pack = Math.floorMod(c.backpack, PACKS.length);

        if (mask != 0 || hat != 0) {
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            if (mask != 0)
                quad(pose, nodes, "mask_" + MASK_ID[mask], light,
                        -0.29f, -0.53f, -0.3f, 0.29f, 0.05f, -0.3f);
            if (hat != 0) hat(pose, nodes, hat, light);
            pose.popPose();
        }
        int glasses = Math.floorMod(c.glasses, GLASSES.length);
        int scarf = Math.floorMod(c.scarf, SCARVES.length);
        int tail = Math.floorMod(c.tail, TAILS.length);
        if (glasses != 0) {
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            quad(pose, nodes, "glasses_" + GLASSES_ID[glasses], light, -0.29f, -0.33f, -0.31f, 0.29f, -0.15f, -0.31f);
            pose.popPose();
        }
        if (scarf != 0 || tail != 0) {
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            if (scarf != 0) {
                String n = "scarf_" + SCARF_ID[scarf];
                box(pose, nodes, n, light, -0.27f, -0.03f, -0.155f, 0.27f, 0.09f, 0.155f);
                box(pose, nodes, n, light, 0.05f, 0.09f, -0.165f, 0.17f, 0.42f, -0.135f);
            }
            if (tail != 0) tail(pose, nodes, tail, light, (float) Math.sin(state.ageInTicks * 0.12) * 0.05f);
            pose.popPose();
        }
        int cape = Math.floorMod(c.cape, CAPES.length);
        int pet = Math.floorMod(c.pet, PETS.length);
        // элитры и плащ вместе не носят
        if (cape != 0 && !me.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)
                .is(net.minecraft.world.item.Items.ELYTRA)) {
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            float swing = 0.12f + Math.min(0.35f, state.walkAnimationSpeed * 0.35f)
                    + (float) Math.sin(state.ageInTicks * 0.08) * 0.02f;
            quad(pose, nodes, "cape_" + CAPE_ID[cape], light,
                    -0.27f, 0.0f, 0.135f, 0.27f, 0.95f, 0.135f + swing);
            pose.popPose();
        }
        if (pet != 0) {
            float bob = (float) Math.sin(state.ageInTicks * 0.1) * 0.06f;
            String skin = "pet_" + PET_ID[pet];
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            cube(pose, nodes, skin + "_side", light, 0.7f, -0.3f + bob, 0, 0.13f);
            // мордочка спереди
            quad(pose, nodes, skin, light, 0.57f, -0.43f + bob, -0.132f, 0.83f, -0.17f + bob, -0.132f);
            pose.popPose();
        }
        if (pack != 0) {
            String name = "pack_" + PACK_ID[pack];
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            box(pose, nodes, name, light, -0.22f, 0.08f, 0.14f, 0.22f, 0.62f, 0.34f);
            box(pose, nodes, name, light, -0.15f, 0.36f, 0.34f, 0.15f, 0.58f, 0.41f); // карман
            box(pose, nodes, name, light, -0.19f, -0.02f, 0.16f, 0.19f, 0.08f, 0.3f); // свёрток сверху
            pose.popPose();
        }
    }

    // хвост из кубиков: чем дальше от спины, тем сильнее качается
    private void tail(PoseStack pose, SubmitNodeCollector nodes, int tail, int light, float sway) {
        String n = "tail_" + TAIL_ID[tail];
        if (tail == 5) {
            cube(pose, nodes, n, light, sway * 0.3f, 0.68f, 0.21f, 0.09f);
            return;
        }
        float thick = tail == 2 ? 0.6f : 1f;
        float[][] parts = {{0.68f, 0.18f, 0.07f}, {0.76f, 0.30f, 0.09f}, {0.80f, 0.44f, 0.11f},
                {0.78f, 0.59f, 0.115f}, {0.70f, 0.72f, 0.10f}, {0.58f, 0.81f, 0.07f}};
        for (int i = 0; i < parts.length; i++) {
            float[] p = parts[i];
            cube(pose, nodes, i == parts.length - 1 ? n + "_tip" : n, light, sway * i * 0.8f, p[0], p[1], p[2] * thick);
            if (tail == 4 && i > 0 && i < 5) // шипы дракона
                cube(pose, nodes, n + "_tip", light, sway * i, p[0] - p[2] - 0.025f, p[1], 0.025f);
        }
    }

    // голова: x и z от -0.25 до 0.25, верх на y = -0.5 (вверх это минус)
    private void hat(PoseStack pose, SubmitNodeCollector nodes, int hat, int light) {
        String n = "hat_" + HAT_ID[hat];
        switch (hat) {
            case 1 -> { // корона: только стенки, зубцы вырезаны в картинке
                float a = 0.27f, top = -0.74f, low = -0.48f;
                quad(pose, nodes, n, light, -a, top, -a, a, low, -a);
                quad(pose, nodes, n, light, -a, top, a, a, low, a);
                quad(pose, nodes, n, light, -a, top, -a, -a, low, a);
                quad(pose, nodes, n, light, a, top, -a, a, low, a);
            }
            case 2 -> {
                box(pose, nodes, n, light, -0.34f, -0.58f, -0.34f, 0.34f, -0.53f, 0.34f);
                box(pose, nodes, n, light, -0.2f, -0.95f, -0.2f, 0.2f, -0.58f, 0.2f);
            }
            case 3 -> {
                box(pose, nodes, n, light, -0.28f, -0.66f, -0.28f, 0.28f, -0.52f, 0.28f);
                box(pose, nodes, n, light, -0.2f, -0.56f, -0.46f, 0.2f, -0.53f, -0.28f);
            }
            case 4 -> {
                box(pose, nodes, n, light, -0.4f, -0.58f, -0.4f, 0.4f, -0.53f, 0.4f);
                box(pose, nodes, n, light, -0.24f, -0.78f, -0.24f, 0.24f, -0.58f, 0.24f);
                box(pose, nodes, n, light, -0.14f, -0.98f, -0.12f, 0.14f, -0.78f, 0.16f);
                box(pose, nodes, n, light, -0.06f, -1.14f, 0.02f, 0.06f, -0.98f, 0.14f);
            }
            case 5 -> {
                for (int s = -1; s <= 1; s += 2) {
                    cube(pose, nodes, n, light, s * 0.17f, -0.58f, 0, 0.07f);
                    cube(pose, nodes, n, light, s * 0.23f, -0.68f, 0, 0.05f);
                    cube(pose, nodes, n, light, s * 0.26f, -0.76f, 0, 0.03f);
                }
            }
            case 6 -> {
                quad(pose, nodes, n, light, -0.3f, -0.76f, 0, -0.06f, -0.5f, 0);
                quad(pose, nodes, n, light, 0.06f, -0.76f, 0, 0.3f, -0.5f, 0);
            }
            default -> {
                box(pose, nodes, n, light, -0.29f, -0.62f, -0.29f, 0.29f, -0.5f, 0.29f);
                box(pose, nodes, n, light, -0.2f, -0.76f, -0.18f, 0.2f, -0.62f, 0.22f);
                box(pose, nodes, n, light, -0.11f, -0.88f, 0, 0.11f, -0.76f, 0.26f);
                cube(pose, nodes, "hat_white", light, 0, -0.9f, 0.28f, 0.07f);
            }
        }
    }

    private void cube(PoseStack pose, SubmitNodeCollector nodes, String name, int light,
                      float x, float y, float z, float r) {
        box(pose, nodes, name, light, x - r, y - r, z - r, x + r, y + r, z + r);
    }

    private void box(PoseStack pose, SubmitNodeCollector nodes, String name, int light,
                     float x0, float y0, float z0, float x1, float y1, float z1) {
        quad(pose, nodes, name, light, x0, y0, z0, x1, y1, z0);
        quad(pose, nodes, name, light, x0, y0, z1, x1, y1, z1);
        quad(pose, nodes, name, light, x0, y0, z0, x0, y1, z1);
        quad(pose, nodes, name, light, x1, y0, z0, x1, y1, z1);
        flat(pose, nodes, name, light, x0, y0, z0, x1, z1);
        flat(pose, nodes, name, light, x0, y1, z0, x1, z1);
    }

    /** Стоячий прямоугольник с картинкой между двумя углами. */
    private void quad(PoseStack pose, SubmitNodeCollector nodes, String name, int light,
                      float x0, float y0, float z0, float x1, float y1, float z1) {
        nodes.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(texture(name)), (m, b) -> {
            vertex(b, m, x0, y0, z0, 0, 0, light);
            vertex(b, m, x0, y1, z0, 0, 1, light);
            vertex(b, m, x1, y1, z1, 1, 1, light);
            vertex(b, m, x1, y0, z1, 1, 0, light);
        });
    }

    /** Лежачий прямоугольник: верх или низ коробки. */
    private void flat(PoseStack pose, SubmitNodeCollector nodes, String name, int light,
                      float x0, float y, float z0, float x1, float z1) {
        nodes.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(texture(name)), (m, b) -> {
            vertex(b, m, x0, y, z0, 0, 0, light);
            vertex(b, m, x0, y, z1, 0, 1, light);
            vertex(b, m, x1, y, z1, 1, 1, light);
            vertex(b, m, x1, y, z0, 1, 0, light);
        });
    }

    private static void vertex(VertexConsumer b, PoseStack.Pose m, float x, float y, float z, float u, float v, int light) {
        b.addVertex(m, x, y, z).setColor(0xFFFFFFFF).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, 0, -1, 0);
    }
}
