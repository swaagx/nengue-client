package com.acpod.client.module.impl.combat;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class WTapModule extends Module {

    public final NumberSetting delay = addSetting(new NumberSetting("Delay ms", 60.0, 30.0, 150.0, 5.0));

    public WTapModule() {
        super("WTap", Category.COMBAT, Keyboard.KEY_NONE, "Sprint reset = mais KB no inimigo");
    }
}
