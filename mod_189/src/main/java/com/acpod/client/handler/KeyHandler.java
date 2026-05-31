package com.acpod.client.handler;

import com.acpod.client.gui.ClickGuiScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;

public class KeyHandler {

    public static final int MENU_KEY = Keyboard.KEY_INSERT;
    public static final int MENU_KEY_ALT = Keyboard.KEY_F8;

    public static KeyBinding menuKey;
    public static KeyBinding menuKeyAlt;

    private static final boolean[] RAW_KEYS = new boolean[256];

    public static void registerKeyBindings() {
        menuKey = new KeyBinding("Abrir painel", MENU_KEY, "NovaOverlay");
        menuKeyAlt = new KeyBinding("Abrir painel (alt)", MENU_KEY_ALT, "NovaOverlay");
        ClientRegistry.registerKeyBinding(menuKey);
        ClientRegistry.registerKeyBinding(menuKeyAlt);
    }

    public boolean consumeMenuPress() {
        if (menuKey != null && menuKey.isPressed()) {
            return true;
        }
        if (menuKeyAlt != null && menuKeyAlt.isPressed()) {
            return true;
        }
        return consumeRawKey(MENU_KEY) || consumeRawKey(MENU_KEY_ALT);
    }

    public void openMenu() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) {
            return;
        }
        if (mc.currentScreen instanceof ClickGuiScreen) {
            mc.displayGuiScreen(null);
            return;
        }
        if (mc.currentScreen instanceof GuiChat) {
            return;
        }
        mc.displayGuiScreen(new ClickGuiScreen());
    }

    public void onKey(int key) {
        if (key == MENU_KEY || key == MENU_KEY_ALT) {
            openMenu();
            return;
        }
        com.acpod.client.module.ModuleManager.onKey(key);
    }

    private boolean consumeRawKey(int key) {
        if (key < 0 || key >= RAW_KEYS.length) {
            return false;
        }
        boolean down;
        try {
            down = Keyboard.isKeyDown(key);
        } catch (Exception ignored) {
            return false;
        }
        boolean pressed = down && !RAW_KEYS[key];
        RAW_KEYS[key] = down;
        return pressed;
    }
}
