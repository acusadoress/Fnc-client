package com.fnc.client.setting;

public class ModeSetting extends Setting {
    public final String[] modes;
    private final int def;
    public int index;

    public ModeSetting(String id, String name, int def, String... modes) {
        super(id, name);
        this.modes = modes;
        this.def = def;
        this.index = def;
    }

    public String get() {
        return modes[index];
    }

    public int getIndex() {
        return index;
    }

    public void cycle(int dir) {
        index = (index + dir + modes.length) % modes.length;
    }

    @Override
    public String save() {
        return String.valueOf(index);
    }

    @Override
    public void load(String v) {
        try {
            int i = Integer.parseInt(v);
            if (i >= 0 && i < modes.length) index = i;
        } catch (Exception ignored) {
        }
    }

    @Override
    public void reset() {
        index = def;
    }
}
