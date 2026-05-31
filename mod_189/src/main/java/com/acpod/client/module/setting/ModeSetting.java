package com.acpod.client.module.setting;

public class ModeSetting extends Setting<String> {

    public final String[] modes;

    public ModeSetting(String name, String defaultValue, String... modes) {
        super(name, defaultValue);
        this.modes = modes.length > 0 ? modes : new String[]{defaultValue};
        if (!isValid(defaultValue)) {
            value = this.modes[0];
        }
    }

    public void cycle(int direction) {
        int index = indexOf(value);
        if (direction >= 0) {
            index = (index + 1) % modes.length;
        } else {
            index = (index - 1 + modes.length) % modes.length;
        }
        value = modes[index];
    }

    public boolean is(String mode) {
        return value.equalsIgnoreCase(mode);
    }

    private int indexOf(String mode) {
        for (int i = 0; i < modes.length; i++) {
            if (modes[i].equalsIgnoreCase(mode)) {
                return i;
            }
        }
        return 0;
    }

    private boolean isValid(String mode) {
        for (String m : modes) {
            if (m.equalsIgnoreCase(mode)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void set(String value) {
        if (isValid(value)) {
            super.set(value);
        }
    }
}
