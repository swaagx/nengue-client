package com.acpod.client.module.impl.movement;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class JesusModule extends Module {

    public final NumberSetting speed = addSetting(new NumberSetting("Velocidade", 0.08, 0.02, 0.35, 0.01));
    public final BooleanSetting water = addSetting(new BooleanSetting("Agua", true));
    public final BooleanSetting lava = addSetting(new BooleanSetting("Lava", false));
    public final BooleanSetting ignoreSneak = addSetting(new BooleanSetting("Ignorar sneak", false));

    public JesusModule() {
        super("Jesus", "Aqua", Category.MOVEMENT, Keyboard.KEY_NONE, "Liquidos configuravel");
    }
}
