package dev.eventhud;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;

/** Вкладка «Бинды»: все клавиши мода в одном месте. Нажми на строку, потом на нужную кнопку (Esc — отмена, Delete — убрать). */
public class BindsScreen extends Screen {
    private final Screen parent;
    private final List<KeyMapping> keys = new ArrayList<>();
    private KeyMapping waiting;
    private int scroll;

    BindsScreen(Screen parent) {
        super(Component.literal("Бинды Nori Visuals"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        keys.clear();
        for (KeyMapping k : minecraft.options.keyMappings) if (k.getCategory() == EventHud.CAT) keys.add(k);
        int x = width / 2 - 150, max = Math.max(1, (height - 80) / 22);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, keys.size() - max)));
        for (int i = 0; i < max && scroll + i < keys.size(); i++) {
            KeyMapping k = keys.get(scroll + i);
            String name = Component.translatable(k.getName()).getString();
            String key = k == waiting ? "§e> нажми кнопку <" : k.getTranslatedKeyMessage().getString();
            addRenderableWidget(Button.builder(Component.literal(name + ":  " + key), b -> { waiting = k; rebuildWidgets(); })
                    .bounds(x, 34 + i * 22, 300, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Назад"), b -> onClose())
                .bounds(width / 2 - 50, height - 28, 100, 20).build());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (waiting != null) {
            int code = event.key();
            if (code == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) { waiting = null; rebuildWidgets(); return true; }
            waiting.setKey(code == org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE
                    ? InputConstants.UNKNOWN : InputConstants.Type.KEYSYM.getOrCreate(code));
            KeyMapping.resetMapping();
            minecraft.options.save();
            waiting = null;
            rebuildWidgets();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll -= (int) Math.signum(dy);
        rebuildWidgets();
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 12, UI.accent());
        g.drawCenteredString(font, "Нажми на строку, потом на кнопку. Esc — отмена, Delete — убрать бинд.",
                width / 2, height - 44, 0xFF9A9AAE);
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
