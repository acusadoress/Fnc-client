package com.fnc.client.setting;

public class TextSetting extends Setting {
    private final String def;
    public final int maxLength;
    public String value;

    public TextSetting(String id, String name, String def, int maxLength) {
        super(id, name);
        this.def = def;
        this.maxLength = maxLength;
        this.value = def;
    }

    public String get() {
        return value;
    }

    @Override
    public String save() {
        return value;
    }

    @Override
    public void load(String v) {
        if (v != null) value = v.length() > maxLength ? v.substring(0, maxLength) : v;
    }

    @Override
    public void reset() {
        value = def;
    }
}
