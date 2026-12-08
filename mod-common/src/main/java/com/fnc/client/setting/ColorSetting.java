package com.fnc.client.setting;

/** Cor escolhida por clique (paleta). Clique esquerdo avanca, direito volta. */
public class ColorSetting extends Setting {
    public static final int[] PALETTE = {
            0xFFFFFFFF, 0xFFAAAAAA, 0xFF555555, 0xFF000000,
            0xFFFF5555, 0xFFFFAA00, 0xFFFFFF55, 0xFF55FF55,
            0xFF00AA00, 0xFF55FFFF, 0xFF00AAAA, 0xFF5555FF,
            0xFFAA00AA, 0xFFFF55FF, 0xFFFF88CC, 0xFF8B4513};
    private final int def;
    public int value;

    public ColorSetting(String id, String name, int def) {
        super(id, name);
        this.def = def;
        this.value = def;
    }

    public int get() {
        return value;
    }

    public void cycle(int dir) {
        int idx = 0;
        for (int i = 0; i < PALETTE.length; i++) if (PALETTE[i] == value) idx = i;
        idx = (idx + dir + PALETTE.length) % PALETTE.length;
        value = PALETTE[idx];
    }

    @Override
    public String save() {
        return Integer.toHexString(value);
    }

    @Override
    public void load(String v) {
        try {
            value = (int) Long.parseLong(v, 16);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void reset() {
        value = def;
    }
}
