package com.acpod.client.module.impl.movement;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class SpeedModule extends Module {

    public final NumberSetting multiplier = addSetting(new NumberSetting("Multiplicador", 1.6, 1.0, 3.0, 0.1));
    public final NumberSetting jumpBoost = addSetting(new NumberSetting("Jump boost", 0.0, 0.0, 0.5, 0.05));

    public SpeedModule() {
        super("Speed", Category.MOVEMENT, Keyboard.KEY_NONE, "Anda mais rapido no chao");
    }
}
