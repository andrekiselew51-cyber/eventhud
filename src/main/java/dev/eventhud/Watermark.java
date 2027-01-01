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
        if (!Config.INSTANCE.watermark || Config.INSTANCE.cardHud || mc.player == null || mc.options.hideGui) return;
        var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
        String text = mc.getFps() + " FPS  |  " + (info == null ? 0 : info.getLatency()) + " мс";
        int accent = UI.accent();
        Glass.pane(g, 3, 3, mc.font.width(text) + 90, 19, 8, 0x8016213A);
        Glass.logo(g, mc.font, 7, 6, accent);
        g.drawString(mc.font, text, 86, 9, 0xFFD4E8F6);
    }
}
