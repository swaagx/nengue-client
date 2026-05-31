package com.acpod.client.module.impl.player;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class FastPlaceModule extends Module {

    public final NumberSetting delay = addSetting(new NumberSetting("Delay ticks", 0.0, 0.0, 4.0, 1.0));
    public final BooleanSetting blocksOnly = addSetting(new BooleanSetting("So blocos", true));
    public final BooleanSetting whileMoving = addSetting(new BooleanSetting("Em movimento", true));

    public FastPlaceModule() {
        super("FastPlace", "QuickPlace", Category.PLAYER, Keyboard.KEY_NONE, "Delay de colocacao configuravel");
    }
}
