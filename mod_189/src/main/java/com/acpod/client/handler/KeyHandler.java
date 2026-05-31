package com.acpod.client.handler;

import com.acpod.client.gui.ClickGuiScreen;
import com.acpod.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;

public class KeyHandler {

    public static final int MENU_KEY = Keyboard.KEY_RSHIFT;

    public void onKey(int key) {
        if (key == MENU_KEY) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.currentScreen == null) {
                mc.displayGuiScreen(new ClickGuiScreen());
            } else if (mc.currentScreen instanceof ClickGuiScreen) {
                mc.displayGuiScreen(null);
            }
            return;
        }
        ModuleManager.onKey(key);
    }
}
