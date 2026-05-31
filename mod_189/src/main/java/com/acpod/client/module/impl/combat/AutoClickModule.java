package com.acpod.client.module.impl.combat;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class AutoClickModule extends Module {

    public final NumberSetting minCps = addSetting(new NumberSetting("Min CPS", 10.0, 5.0, 20.0, 1.0));
    public final NumberSetting maxCps = addSetting(new NumberSetting("Max CPS", 14.0, 5.0, 20.0, 1.0));

    public AutoClickModule() {
        super("AutoClick", Category.COMBAT, Keyboard.KEY_NONE, "Clicks automaticos ao segurar LMB");
    }
}
