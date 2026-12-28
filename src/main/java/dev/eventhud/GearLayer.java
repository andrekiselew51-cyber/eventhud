package dev.eventhud;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Маски, шапки и рюкзаки на своём персонаже. Видно только тебе (F5). */
public class GearLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    static final String[] MASKS = {"нет", "лиса", "панда", "робот", "ниндзя", "кот", "визор", "череп", "демон",
            "тигр", "волк", "лягушка", "пингвин", "клоун", "пришелец", "тыква", "медведь", "сова", "противогаз", "мумия"};
    static final String[] MASK_ID = {null, "fox", "panda", "robot", "ninja", "cat", "visor", "skull", "oni",
            "tiger", "wolfm", "frog", "penguin", "clown", "alien", "pumpkin", "bear", "owl", "gas", "mummy"};
    static final String[] HATS = {"нет", "корона", "цилиндр", "кепка", "колдун", "рога", "ушки", "новогодняя",
            "пиратская", "ковбойская", "повар", "венок", "наушники", "пропеллер", "рыцарь", "гриб", "зайчик", "ледяная", "панамка", "бини"};
    static final String[] HAT_ID = {null, "crown", "tophat", "cap", "wizard", "horns", "ears", "santa",
            "pirate", "cowboy", "chef", "flowers", "phones", "propeller", "knight", "mushroom", "bunny", "icecrown", "panama", "beanie"};
    static final String[] PACKS = {"нет", "кожаный", "походный", "школьный", "розовый", "чёрный", "неон", "золотой", "космос"};
    static final String[] PACK_ID = {null, "leather", "tourist", "school", "pink", "black", "neon", "gold", "galaxy"};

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
        int[] look = Looks.of(state); // свой образ или образ друга
        if (state.isInvisible || look == null) return;
        int mask = Math.floorMod(look[0], MASKS.length);
        int hat = Math.floorMod(look[1], HATS.length);
        int pack = Math.floorMod(look[2], PACKS.length);

        int glasses = Math.floorMod(look[5], GLASSES.length);
        int scarf = Math.floorMod(look[6], SCARVES.length);
        int tail = Math.floorMod(look[7], TAILS.length);
        if (mask != 0 || hat != 0 || glasses != 0) {
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            if (mask != 0) draw(pose, nodes, light, "mask" + mask, () ->
                    quad("mask_" + MASK_ID[mask], -0.29f, -0.53f, -0.3f, 0.29f, 0.05f, -0.3f));
            if (hat != 0) draw(pose, nodes, light, "hat" + hat, () -> hat(hat));
            if (glasses != 0) draw(pose, nodes, light, "glasses" + glasses, () ->
                    quad("glasses_" + GLASSES_ID[glasses], -0.29f, -0.33f, -0.31f, 0.29f, -0.15f, -0.31f));
            pose.popPose();
        }
        if (scarf != 0 || tail != 0 || pack != 0) {
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            if (scarf != 0) draw(pose, nodes, light, "scarf" + scarf, () -> {
                String n = "scarf_" + SCARF_ID[scarf];
                box(n, -0.27f, -0.03f, -0.155f, 0.27f, 0.09f, 0.155f);
                box(n, 0.05f, 0.09f, -0.165f, 0.17f, 0.42f, -0.135f);
            });
            // хвост качается, но покачивание округляем до небольшого числа положений,
            // чтобы не собирать геометрию заново на каждом кадре — только при смене положения
            if (tail != 0) {
                float sway = (float) Math.sin(state.ageInTicks * 0.12) * 0.05f;
                int bucket = Math.round(sway * 200);
                draw(pose, nodes, light, "tail" + tail + "_" + bucket, () -> tail(tail, bucket / 200f));
            }
            if (pack != 0) draw(pose, nodes, light, "pack" + pack, () -> {
                String name = "pack_" + PACK_ID[pack];
                box(name, -0.22f, 0.08f, 0.14f, 0.22f, 0.62f, 0.34f);
                box(name, -0.15f, 0.36f, 0.34f, 0.15f, 0.58f, 0.41f); // карман
                box(name, -0.19f, -0.02f, 0.16f, 0.19f, 0.08f, 0.3f); // свёрток сверху
            });
            pose.popPose();
        }
    }

    /** Готовые фигуры: для каждой картинки один список вершин (x, y, z, u, v). */
    private static final Map<String, Map<RenderType, float[]>> MESHES = new HashMap<>();
    private static final Map<String, RenderType> TYPES = new HashMap<>();
    private final Map<RenderType, FloatArrayList> building = new LinkedHashMap<>();

    private void draw(PoseStack pose, SubmitNodeCollector nodes, int light, String key, Runnable build) {
        var mesh = key == null ? null : MESHES.get(key);
        if (mesh == null) {
            building.clear();
            build.run();
            var made = new LinkedHashMap<RenderType, float[]>();
            building.forEach((type, list) -> made.put(type, list.toFloatArray()));
            if (key != null) MESHES.put(key, made);
            mesh = made;
        }
        mesh.forEach((type, v) -> nodes.submitCustomGeometry(pose, type, (m, b) -> {
            for (int i = 0; i < v.length; i += 5) vertex(b, m, v[i], v[i + 1], v[i + 2], v[i + 3], v[i + 4], light);
        }));
    }

    // хвост из кубиков: чем дальше от спины, тем сильнее качается
    private void tail(int tail, float sway) {
        String n = "tail_" + TAIL_ID[tail];
        if (tail == 5) {
            cube(n, sway * 0.3f, 0.68f, 0.21f, 0.09f);
            return;
        }
        float thick = tail == 2 ? 0.6f : 1f;
        float[][] parts = {{0.68f, 0.18f, 0.07f}, {0.76f, 0.30f, 0.09f}, {0.80f, 0.44f, 0.11f},
                {0.78f, 0.59f, 0.115f}, {0.70f, 0.72f, 0.10f}, {0.58f, 0.81f, 0.07f}};
        for (int i = 0; i < parts.length; i++) {
            float[] p = parts[i];
            cube(i == parts.length - 1 ? n + "_tip" : n, sway * i * 0.8f, p[0], p[1], p[2] * thick);
            if (tail == 4 && i > 0 && i < 5) // шипы дракона
                cube(n + "_tip", sway * i, p[0] - p[2] - 0.025f, p[1], 0.025f);
        }
    }

    // голова: x и z от -0.25 до 0.25, верх на y = -0.5 (вверх это минус)
    private void hat(int hat) {
        if (hat > 7) { // новые шапки собраны из цветных коробок
            for (float[] q : HatData.BOXES[hat - 8])
                box("c_" + HatData.COLORS[(int) q[6]], q[0], q[1], q[2], q[3], q[4], q[5]);
            return;
        }
        String n = "hat_" + HAT_ID[hat];
        switch (hat) {
            case 1 -> { // корона: только стенки, зубцы вырезаны в картинке
                float a = 0.27f, top = -0.74f, low = -0.48f;
                quad(n, -a, top, -a, a, low, -a);
                quad(n, -a, top, a, a, low, a);
                quad(n, -a, top, -a, -a, low, a);
                quad(n, a, top, -a, a, low, a);
            }
            case 2 -> {
                box(n, -0.34f, -0.58f, -0.34f, 0.34f, -0.53f, 0.34f);
                box(n, -0.2f, -0.95f, -0.2f, 0.2f, -0.58f, 0.2f);
            }
            case 3 -> {
                box(n, -0.28f, -0.66f, -0.28f, 0.28f, -0.52f, 0.28f);
                box(n, -0.2f, -0.56f, -0.46f, 0.2f, -0.53f, -0.28f);
            }
            case 4 -> {
                box(n, -0.4f, -0.58f, -0.4f, 0.4f, -0.53f, 0.4f);
                box(n, -0.24f, -0.78f, -0.24f, 0.24f, -0.58f, 0.24f);
                box(n, -0.14f, -0.98f, -0.12f, 0.14f, -0.78f, 0.16f);
                box(n, -0.06f, -1.14f, 0.02f, 0.06f, -0.98f, 0.14f);
            }
            case 5 -> {
                for (int s = -1; s <= 1; s += 2) {
                    cube(n, s * 0.17f, -0.58f, 0, 0.07f);
                    cube(n, s * 0.23f, -0.68f, 0, 0.05f);
                    cube(n, s * 0.26f, -0.76f, 0, 0.03f);
                }
            }
            case 6 -> {
                quad(n, -0.3f, -0.76f, 0, -0.06f, -0.5f, 0);
                quad(n, 0.06f, -0.76f, 0, 0.3f, -0.5f, 0);
            }
            default -> {
                box(n, -0.29f, -0.62f, -0.29f, 0.29f, -0.5f, 0.29f);
                box(n, -0.2f, -0.76f, -0.18f, 0.2f, -0.62f, 0.22f);
                box(n, -0.11f, -0.88f, 0, 0.11f, -0.76f, 0.26f);
                cube("hat_white", 0, -0.9f, 0.28f, 0.07f);
            }
        }
    }

    private void cube(String name, float x, float y, float z, float r) {
        box(name, x - r, y - r, z - r, x + r, y + r, z + r);
    }

    private void box(String name, float x0, float y0, float z0, float x1, float y1, float z1) {
        quad(name, x0, y0, z0, x1, y1, z0);
        quad(name, x0, y0, z1, x1, y1, z1);
        quad(name, x0, y0, z0, x0, y1, z1);
        quad(name, x1, y0, z0, x1, y1, z1);
        flat(name, x0, y0, z0, x1, z1);
        flat(name, x0, y1, z0, x1, z1);
    }

    /** Стоячий прямоугольник с картинкой между двумя углами. */
    private void quad(String name, float x0, float y0, float z0, float x1, float y1, float z1) {
        four(name, x0, y0, z0, x0, y1, z0, x1, y1, z1, x1, y0, z1);
    }

    /** Лежачий прямоугольник: верх или низ коробки. */
    private void flat(String name, float x0, float y, float z0, float x1, float z1) {
        four(name, x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0);
    }

    private void four(String name, float ax, float ay, float az, float bx, float by, float bz,
                      float cx, float cy, float cz, float dx, float dy, float dz) {
        var type = TYPES.computeIfAbsent(name, n -> RenderTypes.entityCutoutNoCull(texture(n)));
        var list = building.computeIfAbsent(type, t -> new FloatArrayList());
        for (float f : new float[]{ax, ay, az, 0, 0, bx, by, bz, 0, 1, cx, cy, cz, 1, 1, dx, dy, dz, 1, 0})
            list.add(f);
    }

    private static void vertex(VertexConsumer b, PoseStack.Pose m, float x, float y, float z, float u, float v, int light) {
        b.addVertex(m, x, y, z).setColor(0xFFFFFFFF).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, 0, -1, 0);
    }
}
