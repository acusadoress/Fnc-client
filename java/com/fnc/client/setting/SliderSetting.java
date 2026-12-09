package com.fnc.client.setting;

import java.util.Locale;

public class SliderSetting extends Setting {
    public final double min, max, step;
    private final double def;
    private final String suffix;
    public double value;

    public SliderSetting(String id, String name, double def, double min, double max, double step, String suffix) {
        super(id, name);
        this.def = def;
        this.min = min;
        this.max = max;
        this.step = step;
        this.suffix = suffix == null ? "" : suffix;
        this.value = def;
    }

    public double get() {
        return value;
    }

    public float getFloat() {
        return (float) value;
    }

    public int getInt() {
        return (int) Math.round(value);
    }

    public void set(double v) {
        if (step > 0) v = Math.round(v / step) * step;
        value = Math.max(min, Math.min(max, v));
    }

    /** 0..1 */
    public double fraction() {
        return max == min ? 0 : (value - min) / (max - min);
    }

    public String display() {
        if (step >= 1) return String.valueOf((long) Math.round(value)) + suffix;
        return String.format(Locale.ROOT, step >= 0.1 ? "%.1f" : "%.2f", value) + suffix;
    }

    @Override
    public String save() {
        return String.valueOf(value);
    }

    @Override
    public void load(String v) {
        try {
            set(Double.parseDouble(v));
        } catch (Exception ignored) {
        }
    }

    @Override
    public void reset() {
        value = def;
    }
}
