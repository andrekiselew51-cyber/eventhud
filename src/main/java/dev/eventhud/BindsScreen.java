package dev.eventhud;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;

/** Страница «Бинды»: все клавиши мода. Нажми на строку, потом на нужную кнопку (Esc — отмена, Delete — убрать). */
public class BindsScreen extends Shell {
    private final List<KeyMapping> keys = new ArrayList<>();
    private KeyMapping waiting;
    private int scroll, shown = 1;

    BindsScreen(Screen parent) { super("Бинды", 10); }

    @Override
    void build() {
        keys.clear();
        for (KeyMapping k : minecraft.options.keyMappings) if (k.getCategory() == EventHud.CAT) keys.add(k);
    }

    @Override
    void content(GuiGraphics g, int mx, int my) {
        int x = left + 8, w = wide - 16, rowH = line() + 6, listTop = top + 52;
        int max = Math.max(1, (tall - (listTop - top) - 38) / rowH);
        shown = max;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, keys.size() - max)));
        panel(g, x, listTop - 2, w, max * rowH + 4);
        for (int i = 0; i < max && scroll + i < keys.size(); i++) {
            KeyMapping k = keys.get(scroll + i);
            int ry = listTop + i * rowH;
            String name = Component.translatable(k.getName()).getString();
            boolean wait = k == waiting;
            String key = wait ? "нажми кнопку…" : k.getTranslatedKeyMessage().getString();
            txt(g, name, x + 8, ry + 4, 0xFFFFFFFF, w - 150);
            btn(g, mx, my, x + w - 130, ry + 1, 124, rowH - 2, key, wait, () -> waiting = k);
        }
        txt(g, "Нажми на кнопку справа, потом на клавишу. Esc — отмена, Delete — убрать бинд.", x + 3, top + tall - 22, 0xFF9A9AAE, w - 6);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (waiting != null) {
            int code = event.key();
            if (code == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) { waiting = null; return true; }
            waiting.setKey(code == org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE
                    ? InputConstants.UNKNOWN : InputConstants.Type.KEYSYM.getOrCreate(code));
            KeyMapping.resetMapping();
            minecraft.options.save();
            waiting = null;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, Math.min(Math.max(0, keys.size() - shown), scroll - (int) Math.signum(sy)));
        return true;
    }
}
