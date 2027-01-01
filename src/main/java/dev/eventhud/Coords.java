package dev.eventhud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import java.util.ArrayList;

/** Карточка координат: XYZ, направление, биом, Незер и метки. */
public class Coords {
    private static final String[] DIRS = {"Юг  +Z", "Юго-запад  -X +Z", "Запад  -X", "Северо-запад  -X -Z",
            "Север  -Z", "Северо-восток  +X -Z", "Восток  +X", "Юго-восток  +X +Z"};

    static void draw(GuiGraphics g, Minecraft mc) {
        Config c = Config.INSTANCE;
        if (!c.gps || c.streamer || c.cardHud) return;
        var p = mc.player;
        var font = mc.font;
        String dim = EventHud.dim(mc);
        var info = new ArrayList<String>();
        if (c.gpsDir) info.add(DIRS[Math.floorMod(Math.round(p.getYRot() / 45f), 8)]);
        if (c.gpsBiome) mc.level.getBiome(p.blockPosition()).unwrapKey().ifPresent(key -> {
            var id = key.identifier();
            info.add(Component.translatable("biome." + id.getNamespace() + "." + id.getPath()).getString());
        });
        if (c.netherCoords) {
            if (dim.endsWith("overworld")) info.add("Незер: " + Math.floorDiv(p.getBlockX(), 8) + " " + Math.floorDiv(p.getBlockZ(), 8));
            else if (dim.endsWith("the_nether")) info.add("Мир: " + p.getBlockX() * 8 + " " + p.getBlockZ() * 8);
        }
        var marks = new ArrayList<String>();
        for (Config.Mark m : c.marks) {
            if (!c.gpsMarks) break;
            if (!m.dim().equals(dim)) continue;
            double dx = m.x() + 0.5 - p.getX(), dz = m.z() + 0.5 - p.getZ();
            float angle = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - p.getYRot());
            String arrow = Math.abs(angle) < 25 ? "↑" : Math.abs(angle) > 155 ? "↓" : angle > 0 ? "→" : "←";
            marks.add(arrow + " " + m.name() + "  " + (int) Math.sqrt(dx * dx + dz * dz) + " м  ("
                    + m.x() + " " + m.y() + " " + m.z() + ")");
        }
        String[] axis = {"X", "Y", "Z"};
        int[] value = {p.getBlockX(), p.getBlockY(), p.getBlockZ()};
        int[] color = {0xFFFF6B6B, 0xFF6BFF8A, 0xFF6BB8FF};
        int row = 0;
        for (int i = 0; i < 3 && c.gpsXyz; i++) row += font.width(axis[i] + " " + value[i]) + 15;
        int wide = row;
        for (String t : info) wide = Math.max(wide, font.width(t));
        for (String t : marks) wide = Math.max(wide, font.width(t));

        g.pose().pushMatrix();
        g.pose().translate(c.marksX, c.marksY + (c.watermark ? 22 : 0)); // под полоской Nori Visuals
        Style.begin(g, "gps", 3, 3);
        int head = c.gpsXyz ? 19 : 0;
        UI.panel(g, 3, 3, wide + 14, head + 5 + (info.size() + marks.size()) * 11);
        int x = 9;
        for (int i = 0; i < 3 && c.gpsXyz; i++) {
            int chip = font.width(axis[i] + " " + value[i]) + 11;
            UI.round(g, x - 2, 6, chip, 14, 0x48000000 | (color[i] & 0xFFFFFF));
            g.drawString(font, axis[i], x + 3, 9, color[i]);
            g.drawString(font, "" + value[i], x + 3 + font.width(axis[i] + " "), 9, 0xFFFFFFFF);
            x += chip + 4;
        }
        int y = 6 + head;
        for (int i = 0; i < info.size(); i++, y += 11)
            g.drawString(font, info.get(i), 9, y, i == 0 ? UI.accent() : 0xFFC8C8D8);
        for (String t : marks) {
            g.drawString(font, t, 9, y, 0xFFFFFF55);
            y += 11;
        }
        Style.end(g);
        g.pose().popMatrix();
    }
}
