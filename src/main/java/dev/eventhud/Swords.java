package dev.eventhud;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

/** Анимации меча от первого лица. */
public class Swords {
    static final String[] NAMES = {"обычная", "1.7 блок-удар", "плавный взмах", "срез", "толчок",
            "вниз", "вертушка", "маятник", "обратный", "размах", "влево и прямо"};

    /**
     * progress идёт от 0 до 1 за один взмах. Все движения начинаются и кончаются в покое:
     * hit — быстрый удар и мягкий возврат, turn — поворот вбок в начале удара.
     */
    public static void apply(PoseStack pose, boolean right, float progress, float age) {
        Config c = Config.INSTANCE;
        float side = right ? 1 : -1;
        float power = (float) c.swingPower;
        float hit = (float) Math.sin(Math.sqrt(progress) * Math.PI) * power;
        float turn = (float) Math.sin(progress * progress * Math.PI) * power;
        float wave = (float) Math.sin(progress * Math.PI) * power;
        float round = progress * progress * (3 - 2 * progress); // разгон и торможение
        pose.translate(side * 0.56f, -0.52f, -0.72f);
        if (c.swordFloat) {
            pose.translate(0, (float) Math.sin(age * 0.1f) * 0.025f, 0);
            pose.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(age * 0.07f) * 3));
        }
        int style = Math.floorMod(c.swingStyle, NAMES.length);
        if (style == 10) { // меч всё время повёрнут влево, удар идёт прямо вперёд
            float open = 1 - Math.min(1, hit); // 1 — покой, 0 — пик удара
            // поза в покое подобрана по видео: клинок лежит наискосок, остриё влево к прицелу
            pose.translate(side * (0.09f - hit * 0.24f), 0.06f + hit * 0.06f, -0.13f - hit * 0.3f);
            pose.mulPose(Axis.XP.rotationDegrees(-102 + hit * 25));
            pose.mulPose(Axis.YP.rotationDegrees(side * 17 * open));
            pose.mulPose(Axis.ZP.rotationDegrees(side * 34 * open));
        }
        if (progress > 0) switch (style) {
            case 1 -> { // как в 1.7: меч встаёт в блок и рубит
                float hold = Math.min(1, (float) Math.sin(progress * Math.PI) * 2.5f);
                pose.translate(side * -0.14f * hold, 0.08f * hold, 0.14f * hold);
                slash(pose, side, hit * 0.7f, turn);
                pose.mulPose(Axis.XP.rotationDegrees(-102 * hold));
                pose.mulPose(Axis.YP.rotationDegrees(side * 13 * hold));
                pose.mulPose(Axis.ZP.rotationDegrees(side * 78 * hold));
            }
            case 2 -> {
                pose.translate(-side * hit * 0.12f, hit * 0.06f, -hit * 0.1f);
                slash(pose, side, hit, turn);
            }
            case 3 -> { // наискосок через экран
                pose.translate(-side * hit * 0.35f, hit * 0.12f, -hit * 0.2f);
                pose.mulPose(Axis.YP.rotationDegrees(side * hit * 35));
                pose.mulPose(Axis.ZP.rotationDegrees(side * hit * 65));
                pose.mulPose(Axis.XP.rotationDegrees(-hit * 55));
            }
            case 4 -> {
                pose.translate(-side * hit * 0.18f, hit * 0.1f, -hit * 0.5f);
                pose.mulPose(Axis.XP.rotationDegrees(-hit * 35));
                pose.mulPose(Axis.ZP.rotationDegrees(side * hit * 15));
            }
            case 5 -> {
                pose.translate(0, turn * 0.1f - hit * 0.12f, -hit * 0.2f);
                pose.mulPose(Axis.XP.rotationDegrees(-hit * 95));
            }
            case 6 -> {
                pose.translate(0, wave * 0.08f, -wave * 0.15f);
                pose.mulPose(Axis.YP.rotationDegrees(side * round * 360));
            }
            case 7 -> {
                pose.translate(-side * wave * 0.2f, -wave * 0.05f, 0);
                pose.mulPose(Axis.ZP.rotationDegrees(side * (float) Math.sin(progress * Math.PI * 2) * 45 * power));
                pose.mulPose(Axis.XP.rotationDegrees(-wave * 40));
            }
            case 8 -> {
                pose.translate(side * hit * 0.08f, hit * 0.15f, -hit * 0.15f);
                pose.mulPose(Axis.YP.rotationDegrees(-side * hit * 45));
                pose.mulPose(Axis.ZP.rotationDegrees(-side * hit * 50));
                pose.mulPose(Axis.XP.rotationDegrees(-hit * 30));
            }
            case 9 -> { // широкий горизонтальный удар
                pose.translate(-side * hit * 0.45f, hit * 0.1f, -hit * 0.25f);
                pose.mulPose(Axis.YP.rotationDegrees(side * hit * 80));
                pose.mulPose(Axis.XP.rotationDegrees(-hit * 75));
            }
            default -> {}
        }
        pose.translate(-side * 0.56f, 0.52f, 0.72f);
    }

    /** Основа обычного взмаха: кисть поворачивается, клинок идёт вниз и возвращается. */
    private static void slash(PoseStack pose, float side, float hit, float turn) {
        pose.mulPose(Axis.YP.rotationDegrees(side * (45 - turn * 20)));
        pose.mulPose(Axis.ZP.rotationDegrees(side * hit * -20));
        pose.mulPose(Axis.XP.rotationDegrees(hit * -80));
        pose.mulPose(Axis.YP.rotationDegrees(side * -45));
    }
}
