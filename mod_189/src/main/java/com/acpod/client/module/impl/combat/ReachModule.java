package com.acpod.client.module.impl.combat;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class ReachModule extends Module {

    public final NumberSetting reach = addSetting(new NumberSetting("Reach", 3.0, 3.0, 6.0, 0.1));

    public ReachModule() {
        super("Reach", Category.COMBAT, Keyboard.KEY_NONE, "Bate mais longe (3-6 blocos)");
    }
}
