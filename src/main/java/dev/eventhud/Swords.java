package dev.eventhud;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

/** Анимации меча от первого лица. */
public class Swords {
    static final String[] NAMES = {"обычная", "вертушка", "рубящий", "укол", "волна", "сальто",
            "молот", "веер", "сбоку", "дрель", "бумеранг", "кувырок", "колокол", "молния"};

    /** progress идёт от 0 до 1 за один взмах. */
    public static void apply(PoseStack pose, boolean right, float progress, float age) {
        Config c = Config.INSTANCE;
        float side = right ? 1 : -1;
        float wave = (float) (Math.sin(progress * Math.PI) * c.swingPower);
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
            case 6 -> {
                pose.translate(0, wave * 0.35f * (progress < 0.5f ? 1 : -0.6f), -wave * 0.2f);
                pose.mulPose(Axis.XP.rotationDegrees(-wave * 120));
            }
            case 7 -> {
                pose.mulPose(Axis.ZP.rotationDegrees(side * (float) Math.sin(progress * Math.PI * 2) * 80));
                pose.mulPose(Axis.YP.rotationDegrees(side * wave * 40));
            }
            case 8 -> {
                pose.translate(-side * wave * 0.5f, 0, -wave * 0.15f);
                pose.mulPose(Axis.YP.rotationDegrees(side * wave * 100));
            }
            case 9 -> {
                pose.translate(0, wave * 0.1f, -wave * 0.45f);
                pose.mulPose(Axis.XP.rotationDegrees(-wave * 75));
                pose.mulPose(Axis.YP.rotationDegrees(progress * 720));
            }
            case 10 -> {
                pose.translate(-side * wave * 0.35f, wave * 0.15f, -wave * 0.9f);
                pose.mulPose(Axis.ZP.rotationDegrees(side * progress * 720));
            }
            case 11 -> {
                pose.mulPose(Axis.XP.rotationDegrees(progress * 360));
                pose.mulPose(Axis.ZP.rotationDegrees(side * progress * 360));
            }
            case 12 -> pose.mulPose(Axis.ZP.rotationDegrees(
                    (float) Math.sin(progress * Math.PI * 4) * (1 - progress) * 70));
            case 13 -> {
                float zig = (float) Math.sin(progress * Math.PI * 6);
                pose.translate(side * zig * wave * 0.12f, wave * 0.1f, -wave * 0.3f);
                pose.mulPose(Axis.XP.rotationDegrees(-wave * 50));
            }
            default -> {}
        }
        pose.translate(-side * 0.56f, 0.52f, 0.72f);
    }
}
