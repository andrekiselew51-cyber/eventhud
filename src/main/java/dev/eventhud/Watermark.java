package dev.eventhud;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/** Полоска сверху слева: значок «T», название, FPS и пинг. */
class Watermark {
    static void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "watermark"), (g, delta) -> draw(g));
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!Config.INSTANCE.watermark || mc.player == null || mc.options.hideGui) return;
        var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
        String text = "TopVisual  |  " + mc.getFps() + " FPS  |  " + (info == null ? 0 : info.getLatency()) + " мс";
        int accent = UI.accent();
        UI.round(g, 3, 3, mc.font.width(text) + 26, 15, UI.BG);
        UI.round(g, 5, 5, 11, 11, accent);
        g.drawString(mc.font, "§lT", 8, 7, 0xFF101018, false);
        g.drawString(mc.font, text, 21, 7, 0xFFFFFFFF);
    }
}
