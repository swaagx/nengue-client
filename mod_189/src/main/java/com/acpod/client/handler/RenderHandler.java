package com.acpod.client.handler;

import com.acpod.client.module.Module;
import com.acpod.client.module.ModuleManager;
import com.acpod.client.module.impl.render.HudModule;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class RenderHandler {

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Text event) {
        HudModule hud = (HudModule) ModuleManager.getByName("HUD");
        if (hud == null || !hud.enabled) {
            return;
        }

        List<Module> enabled = new ArrayList<Module>();
        for (Module module : ModuleManager.getModules()) {
            if (module.enabled && !(module instanceof HudModule)) {
                enabled.add(module);
            }
        }

        Collections.sort(enabled, new Comparator<Module>() {
            @Override
            public int compare(Module a, Module b) {
                return Integer.compare(
                        Module.mc.fontRendererObj.getStringWidth(b.name),
                        Module.mc.fontRendererObj.getStringWidth(a.name)
                );
            }
        });

        ScaledResolution sr = new ScaledResolution(Module.mc);
        int x = sr.getScaledWidth() - 4;
        int y = 4;
        for (Module module : enabled) {
            String text = module.name;
            int width = Module.mc.fontRendererObj.getStringWidth(text);
            Module.mc.fontRendererObj.drawStringWithShadow(text, x - width, y, 0xFF55FF55);
            y += 10;
        }

        String brand = "AC POD Ghost 1.8.9";
        Module.mc.fontRendererObj.drawStringWithShadow(brand, 4, 4, 0xFFFF5555);
    }
}
