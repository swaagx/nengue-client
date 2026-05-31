package com.acpod.client.module.impl.combat;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class AutoClickModule extends Module {

    public final NumberSetting minCps = addSetting(new NumberSetting("Min CPS", 10.0, 1.0, 25.0, 1.0));
    public final NumberSetting maxCps = addSetting(new NumberSetting("Max CPS", 14.0, 1.0, 25.0, 1.0));
    public final NumberSetting reach = addSetting(new NumberSetting("Alcance", 3.0, 3.0, 6.0, 0.1));
    public final BooleanSetting playersOnly = addSetting(new BooleanSetting("So players", false));
    public final BooleanSetting prioritizeEntity = addSetting(new BooleanSetting("Priorizar entity", true));
    public final BooleanSetting breakBlocks = addSetting(new BooleanSetting("Quebrar blocos", false));
    public final BooleanSetting emptySwing = addSetting(new BooleanSetting("Swing no ar", true));
    public final BooleanSetting holdOnly = addSetting(new BooleanSetting("So segurando LMB", true));

    public AutoClickModule() {
        super("AutoClick", "Clicks", Category.COMBAT, Keyboard.KEY_NONE, "Clicks automaticos configuraveis");
    }
}
