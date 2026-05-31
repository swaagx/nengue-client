package com.acpod.client.module.impl.combat;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.ModeSetting;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class VelocityModule extends Module {

    public final NumberSetting horizontal = addSetting(new NumberSetting("Horizontal %", 0.0, 0.0, 100.0, 5.0));
    public final NumberSetting vertical = addSetting(new NumberSetting("Vertical %", 0.0, 0.0, 100.0, 5.0));
    public final NumberSetting chance = addSetting(new NumberSetting("Chance %", 100.0, 0.0, 100.0, 5.0));
    public final NumberSetting delayTicks = addSetting(new NumberSetting("Delay ticks", 0.0, 0.0, 10.0, 1.0));
    public final BooleanSetting onlyPlayers = addSetting(new BooleanSetting("So players", false));
    public final ModeSetting mode = addSetting(new ModeSetting("Modo", "Normal", "Normal", "Jump"));

    public VelocityModule() {
        super("Velocity", "AntiKB", Category.COMBAT, Keyboard.KEY_NONE, "Anti KB totalmente configuravel");
    }
}
