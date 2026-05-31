package com.acpod.client.module.impl.render;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import org.lwjgl.input.Keyboard;

public class FullBrightModule extends Module {

    private float oldGamma;

    public FullBrightModule() {
        super("FullBright", Category.RENDER, Keyboard.KEY_NONE, "Visao noturna");
    }

    @Override
    public void onEnable() {
        if (mc.gameSettings != null) {
            oldGamma = mc.gameSettings.gammaSetting;
            mc.gameSettings.gammaSetting = 100.0F;
        }
    }

    @Override
    public void onDisable() {
        if (mc.gameSettings != null) {
            mc.gameSettings.gammaSetting = oldGamma;
        }
    }
}
