package com.acpod.client.module.impl.combat;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class BlockHitModule extends Module {

    public final NumberSetting every = addSetting(new NumberSetting("Every N hits", 3.0, 1.0, 10.0, 1.0));

    public BlockHitModule() {
        super("BlockHit", Category.COMBAT, Keyboard.KEY_NONE, "RMB entre hits (1.8 PvP)");
    }
}
