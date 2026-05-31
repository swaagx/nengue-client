package com.acpod.client.module.impl.combat;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class ReachModule extends Module {

    public final NumberSetting reach = addSetting(new NumberSetting("Reach", 3.0, 3.0, 6.0, 0.1));
    public final NumberSetting blockReach = addSetting(new NumberSetting("Bloco reach", 4.5, 4.5, 6.0, 0.1));
    public final BooleanSetting playersOnly = addSetting(new BooleanSetting("So players", false));
    public final BooleanSetting throughWalls = addSetting(new BooleanSetting("Atraves parede", false));

    public ReachModule() {
        super("Reach", "Range", Category.COMBAT, Keyboard.KEY_NONE, "Alcance configuravel");
    }
}
