package com.acpod.client.module.impl.movement;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class SpeedModule extends Module {

    public final NumberSetting multiplier = addSetting(new NumberSetting("Multiplicador", 1.6, 1.0, 4.0, 0.1));
    public final NumberSetting jumpBoost = addSetting(new NumberSetting("Jump boost", 0.0, 0.0, 0.8, 0.05));
    public final BooleanSetting groundOnly = addSetting(new BooleanSetting("So no chao", true));
    public final BooleanSetting strafeFix = addSetting(new BooleanSetting("Fix strafe", true));

    public SpeedModule() {
        super("Speed", "Boost", Category.MOVEMENT, Keyboard.KEY_NONE, "Velocidade configuravel");
    }
}
