package com.fnc.client.setting;

public class BoolSetting extends Setting {
    private final boolean def;
    public boolean value;

    public BoolSetting(String id, String name, boolean def) {
        super(id, name);
        this.def = def;
        this.value = def;
    }

    public boolean get() {
        return value;
    }

    public void toggle() {
        value = !value;
    }

    @Override
    public String save() {
        return String.valueOf(value);
    }

    @Override
    public void load(String v) {
        if ("true".equals(v)) value = true;
        else if ("false".equals(v)) value = false;
    }

    @Override
    public void reset() {
        value = def;
    }
}
