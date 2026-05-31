package com.acpod.client.module.impl.render;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.ModeSetting;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class HudModule extends Module {

    public final BooleanSetting showOverlay = addSetting(new BooleanSetting("Mostrar overlay", true));
    public final BooleanSetting watermark = addSetting(new BooleanSetting("Marca", true));
    public final BooleanSetting modules = addSetting(new BooleanSetting("Ativos", true));
    public final BooleanSetting cpsLeft = addSetting(new BooleanSetting("CPS esquerdo", true));
    public final BooleanSetting cpsRight = addSetting(new BooleanSetting("CPS direito", false));
    public final BooleanSetting coords = addSetting(new BooleanSetting("Coords", false));
    public final NumberSetting posX = addSetting(new NumberSetting("Pos X", 4.0, 0.0, 500.0, 1.0));
    public final NumberSetting posY = addSetting(new NumberSetting("Pos Y", 4.0, 0.0, 500.0, 1.0));
    public final NumberSetting scale = addSetting(new NumberSetting("Escala", 1.0, 0.6, 2.0, 0.05));
    public final NumberSetting cpsWindow = addSetting(new NumberSetting("Janela CPS ms", 1000.0, 250.0, 3000.0, 50.0));
    public final NumberSetting bgAlpha = addSetting(new NumberSetting("Opacidade", 0.75, 0.2, 1.0, 0.05));
    public final ModeSetting cpsFormat = addSetting(new ModeSetting("Formato CPS", "Numero", "Numero", "Label"));

    public HudModule() {
        super("HUD", "Overlay", Category.RENDER, Keyboard.KEY_NONE, "Overlay camuflado configuravel");
        enabled = true;
    }
}
