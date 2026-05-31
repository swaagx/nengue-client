package com.acpod.client.handler;

import com.acpod.client.module.Module;
import com.acpod.client.module.ModuleManager;

public class ClientHandler {

    public void onTick() {
        if (MinecraftHelper.inGame()) {
            for (Module module : ModuleManager.getModules()) {
                if (module.enabled) {
                    module.onUpdate();
                }
            }
        }
    }
}
