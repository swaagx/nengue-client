package com.acpod.client.module.impl.combat;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class FakeLagModule extends Module {

    public final NumberSetting delay = addSetting(new NumberSetting("Delay ms", 200.0, 0.0, 2000.0, 25.0));
    public final NumberSetting burst = addSetting(new NumberSetting("Burst", 5.0, 1.0, 40.0, 1.0));
    public final BooleanSetting inbound = addSetting(new BooleanSetting("Entrada", false));
    public final BooleanSetting outbound = addSetting(new BooleanSetting("Saida", true));

    public FakeLagModule() {
        super("FakeLag", "Buffer", Category.COMBAT, Keyboard.KEY_NONE, "Lag de rede configuravel");
    }

    @Override
    public void onDisable() {
        com.acpod.client.handler.NetworkHandler.flushAll();
    }
}
