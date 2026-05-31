package com.acpod.client.module.impl.movement;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import org.lwjgl.input.Keyboard;

public class BridgeAssistModule extends Module {

    public BridgeAssistModule() {
        super("BridgeAssist", Category.MOVEMENT, Keyboard.KEY_NONE, "Sneak ao bridgear");
    }
}
