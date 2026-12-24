package dev.eventhud;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

/** Анимации меча от первого лица. */
public class Swords {
    static final String[] NAMES = {"обычная", "вертушка", "рубящий", "укол", "волна", "сальто"};

    /** progress идёт от 0 до 1 за один взмах. */
    public static void apply(PoseStack pose, boolean right, float progress, float age) {
        Config c = Config.INSTANCE;
        float side = right ? 1 : -1;
        float wave = (float) Math.sin(progress * Math.PI);
        pose.translate(side * 0.56f, -0.52f, -0.72f);
        if (c.swordFloat) {
            pose.translate(0, (float) Math.sin(age * 0.1f) * 0.025f, 0);
            pose.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(age * 0.07f) * 3));
        }
        if (progress > 0) switch (c.swingStyle) {
            case 1 -> pose.mulPose(Axis.YP.rotationDegrees(side * progress * 360));
            case 2 -> {
                pose.mulPose(Axis.XP.rotationDegrees(-wave * 95));
                pose.mulPose(Axis.ZP.rotationDegrees(side * wave * 20));
            }
            case 3 -> {
                pose.translate(-side * wave * 0.25f, wave * 0.08f, -wave * 0.6f);
                pose.mulPose(Axis.XP.rotationDegrees(-wave * 60));
            }
            case 4 -> {
                pose.translate(-side * wave * 0.4f, (float) Math.sin(progress * Math.PI * 2) * 0.12f, 0);
                pose.mulPose(Axis.ZP.rotationDegrees(side * wave * 70));
            }
            case 5 -> pose.mulPose(Axis.XP.rotationDegrees(-progress * 360));
            default -> {}
        }
        pose.translate(-side * 0.56f, 0.52f, 0.72f);
    }
}
