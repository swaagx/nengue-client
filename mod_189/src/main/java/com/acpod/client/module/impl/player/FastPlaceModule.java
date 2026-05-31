package com.acpod.client.module.impl.player;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class FastPlaceModule extends Module {

    public final NumberSetting delay = addSetting(new NumberSetting("Delay ticks", 0.0, 0.0, 4.0, 1.0));

    public FastPlaceModule() {
        super("FastPlace", Category.PLAYER, Keyboard.KEY_NONE, "Coloca blocos mais rapido");
    }
}
