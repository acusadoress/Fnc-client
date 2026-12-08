package com.fnc.client.setting;

import org.lwjgl.input.Keyboard;

/** Tecla configuravel (0 = nenhuma). */
public class KeySetting extends Setting {
    private final int def;
    public int key;
    private boolean wasDown;

    public KeySetting(String id, String name, int def) {
        super(id, name);
        this.def = def;
        this.key = def;
    }

    public String display() {
        if (key <= 0) return "NENHUMA";
        String n = Keyboard.getKeyName(key);
        return n == null ? ("#" + key) : n;
    }

    public boolean isDown() {
        try {
            return key > 0 && Keyboard.isKeyDown(key);
        } catch (Exception e) {
            return false;
        }
    }

    /** true apenas no tick em que a tecla foi apertada. */
    public boolean pressedThisTick() {
        boolean down = isDown();
        boolean pressed = down && !wasDown;
        wasDown = down;
        return pressed;
    }

    @Override
    public String save() {
        return String.valueOf(key);
    }

    @Override
    public void load(String v) {
        try {
            key = Integer.parseInt(v);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void reset() {
        key = def;
    }
}
