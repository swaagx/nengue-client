package com.acpod.client.module.setting;

public class NumberSetting extends Setting<Double> {

    public final double min;
    public final double max;
    public final double increment;

    public NumberSetting(String name, double defaultValue, double min, double max, double increment) {
        super(name, defaultValue);
        this.min = min;
        this.max = max;
        this.increment = increment;
        clamp();
    }

    public float getFloat() {
        return value.floatValue();
    }

    public int getInt() {
        return value.intValue();
    }

    public void add(double amount) {
        set(value + amount);
    }

    @Override
    public void set(Double value) {
        super.set(value);
        clamp();
    }

    private void clamp() {
        if (value < min) {
            value = min;
        }
        if (value > max) {
            value = max;
        }
    }
}
