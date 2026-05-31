package com.acpod.client.module.impl.render;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class XrayModule extends Module {

    public final NumberSetting range = addSetting(new NumberSetting("Alcance", 48.0, 8.0, 96.0, 4.0));
    public final NumberSetting maxBlocks = addSetting(new NumberSetting("Max blocos", 800.0, 100.0, 2000.0, 50.0));
    public final BooleanSetting diamonds = addSetting(new BooleanSetting("Diamante", true));
    public final BooleanSetting gold = addSetting(new BooleanSetting("Ouro", true));
    public final BooleanSetting iron = addSetting(new BooleanSetting("Ferro", true));
    public final BooleanSetting coal = addSetting(new BooleanSetting("Carvao", false));

    public XrayModule() {
        super("Xray", "Minerals", Category.RENDER, Keyboard.KEY_NONE, "Minerios configuravel");
    }

    @Override
    public void onEnable() {
        net.minecraft.client.Minecraft.getMinecraft().renderGlobal.loadRenderers();
    }

    @Override
    public void onDisable() {
        net.minecraft.client.Minecraft.getMinecraft().renderGlobal.loadRenderers();
    }
}
