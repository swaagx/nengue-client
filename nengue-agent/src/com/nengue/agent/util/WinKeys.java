package com.nengue.agent.util;

import com.sun.jna.Native;
import com.sun.jna.win32.StdCallLibrary;
import com.sun.jna.win32.W32APIOptions;

public final class WinKeys {

    public static final int VK_F6 = 0x75;
    public static final int VK_RSHIFT = 0xA1;
    public static final int VK_INSERT = 0x2D;
    public static final int VK_SPACE = 0x20;
    public static final int VK_SHIFT = 0x10;
    public static final int VK_LBUTTON = 0x01;

    private static User32 user32;
    private static boolean ready;

    private WinKeys() {
    }

    public static void init() {
        if (user32 != null) {
            return;
        }
        try {
            System.setProperty("jna.tmpdir", System.getProperty("java.io.tmpdir"));
            user32 = Native.load("user32", User32.class, W32APIOptions.DEFAULT_OPTIONS);
            ready = true;
        } catch (Throwable ignored) {
        }
    }

    public static boolean isDown(int vk) {
        if (!ready) {
            return false;
        }
        try {
            return (user32.GetAsyncKeyState(vk) & 0x8000) != 0;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isMenuKeyDown() {
        return isDown(VK_F6) || isDown(VK_INSERT);
    }

    private interface User32 extends StdCallLibrary {
        short GetAsyncKeyState(int vKey);
    }
}
