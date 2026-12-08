package com.fnc.client.module.impl;

import com.fnc.client.module.Category;
import com.fnc.client.module.HudModule;
import com.fnc.client.module.ModuleManager;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/** Toggle Sprint: aperte a tecla de correr uma vez para ficar correndo sempre. Mostra o estado na tela. */
public class ToggleSprint extends HudModule {
    private boolean toggled;

    public ToggleSprint() {
        super("togglesprint", "Toggle Sprint", "Aperte Ctrl uma vez para correr sempre", Category.PVP, true);
    }

    public boolean isToggled() {
        return toggled;
    }

    /** Chamado em todo tick (fase START e END) para manter a tecla pressionada. */
    public void apply() {
        if (!isEnabled() || mc.thePlayer == null) return;
        KeyBinding sprint = mc.gameSettings.keyBindSprint;
        while (sprint.isPressed()) {
            toggled = !toggled;
            if (!toggled) release(sprint);
        }
        if (toggled && mc.currentScreen == null) {
            KeyBinding.setKeyBindState(sprint.getKeyCode(), true);
        }
    }

    @Override
    protected void onDisable() {
        if (toggled) {
            toggled = false;
            release(mc.gameSettings.keyBindSprint);
        }
    }

    static void release(KeyBinding kb) {
        KeyBinding.setKeyBindState(kb.getKeyCode(), isPhysicallyDown(kb.getKeyCode()));
    }

    static boolean isPhysicallyDown(int code) {
        try {
            if (code == 0) return false;
            if (code < 0) return Mouse.isButtonDown(code + 100);
            return Keyboard.isKeyDown(code);
        } catch (Exception e) {
            return false;
        }
    }

    private String status(boolean preview) {
        ToggleSneak sneak = ModuleManager.toggleSneak;
        if (sneak != null && sneak.isEnabled() && sneak.isToggled()) return "[Agachado (Toggle)]";
        if (toggled) return "[Correndo (Toggle)]";
        if (mc.thePlayer != null && mc.thePlayer.isSprinting()) return "[Correndo (Segurando)]";
        return preview ? "[Correndo (Toggle)]" : null;
    }

    @Override
    public int getWidth(boolean preview) {
        String s = status(preview);
        return s == null ? 0 : textBoxWidth(s);
    }

    @Override
    public int getHeight(boolean preview) {
        return textBoxHeight();
    }

    @Override
    public void render(boolean preview) {
        String s = status(preview);
        if (s != null) drawTextBox(s);
    }

    @Override
    public int defaultX(int w, int h) {
        return 4;
    }

    @Override
    public int defaultY(int w, int h) {
        return 4 + 6 * 18;
    }
}
