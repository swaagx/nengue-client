package com.acpod.client.module.impl.render;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class WallhackModule extends Module {

    public final NumberSetting range = addSetting(new NumberSetting("Alcance", 64.0, 8.0, 128.0, 4.0));
    public final NumberSetting lineAlpha = addSetting(new NumberSetting("Linha alpha", 0.9, 0.1, 1.0, 0.05));
    public final NumberSetting fillAlpha = addSetting(new NumberSetting("Fill alpha", 0.12, 0.0, 0.5, 0.02));
    public final BooleanSetting fill = addSetting(new BooleanSetting("Preencher", true));
    public final BooleanSetting outline = addSetting(new BooleanSetting("Contorno", true));

    public WallhackModule() {
        super("Wallhack", "Entities", Category.RENDER, Keyboard.KEY_NONE, "ESP de players configuravel");
    }
}
