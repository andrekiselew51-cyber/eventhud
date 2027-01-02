package dev.eventhud;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

public class EventHud implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("eventhud", "main"));
        CAT = cat;
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(new KeyMapping("Меню Nori Visuals",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, cat));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.consumeClick()) if (mc.player != null) mc.setScreen(MenuScreen.open());
        });
        KeyMapping zoom = KeyBindingHelper.registerKeyBinding(new KeyMapping("Зум",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, cat));
        ZOOM = zoom;
        Cosmetics.register();
        // прячем обычный прицел, когда включён свой
        HudElementRegistry.replaceElement(net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CROSSHAIR,
                original -> (g, delta) -> { if (!Config.INSTANCE.crosshair) original.render(g, delta); });
        More.register();
        Plus.register();
        WingsLayer.register();
        GearLayer.register();
        Helpers.register();
        Info.register();
        Tools.register(cat);
        Gps.register(cat);
        Events.register();
        Care.register();
        Handy.register();
        Extra.register(cat);
        Pocket.register(cat);
        Fight.register();
        Drone.register();
        Binds.register(cat);
        Looks.register();
        CheatHud.register();
        CardHud.register();
        SpookyTime.register();
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "marks"), (g, delta) -> draw(g, delta));
    }

    public static KeyMapping ZOOM;
    static KeyMapping.Category CAT;

    static String dim(Minecraft mc) { return mc.player.level().dimension().identifier().toString(); }

    private static void draw(GuiGraphics g, net.minecraft.client.DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        var p = mc.player;
        Extras.draw(g, mc);
        Hud.draw(g, mc, delta);
        Coords.draw(g, mc);
    }
}
