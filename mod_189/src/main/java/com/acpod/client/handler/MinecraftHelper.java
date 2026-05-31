package com.acpod.client.handler;

import net.minecraft.client.Minecraft;

public final class MinecraftHelper {

    private MinecraftHelper() {
    }

    public static boolean inGame() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.thePlayer != null && mc.theWorld != null && mc.currentScreen == null;
    }
}
