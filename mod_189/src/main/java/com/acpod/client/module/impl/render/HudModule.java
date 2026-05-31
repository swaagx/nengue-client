package com.acpod.client.module.impl.render;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import org.lwjgl.input.Keyboard;

public class HudModule extends Module {

    public HudModule() {
        super("HUD", Category.RENDER, Keyboard.KEY_NONE, "Mostra modulos ativos na tela");
        enabled = true;
    }
}
