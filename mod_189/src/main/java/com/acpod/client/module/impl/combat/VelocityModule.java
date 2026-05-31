package com.acpod.client.module.impl.combat;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class VelocityModule extends Module {

    /** Repulsao horizontal (frente/trás/lados) */
    public final NumberSetting horizontal = addSetting(new NumberSetting("Horizontal %", 0.0, 0.0, 100.0, 5.0));
    /** Repulsao vertical (pra cima/baixo) */
    public final NumberSetting vertical = addSetting(new NumberSetting("Vertical %", 0.0, 0.0, 100.0, 5.0));
    /** Chance de aplicar */
    public final NumberSetting chance = addSetting(new NumberSetting("Chance %", 100.0, 0.0, 100.0, 5.0));

    public VelocityModule() {
        super("Velocity", Category.COMBAT, Keyboard.KEY_NONE, "KB horizontal + vertical configuravel");
    }
}
