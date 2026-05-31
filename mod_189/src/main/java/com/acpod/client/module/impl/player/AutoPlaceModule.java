package com.acpod.client.module.impl.player;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.ModeSetting;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class AutoPlaceModule extends Module {

    public final NumberSetting minDelay = addSetting(new NumberSetting("Min delay ms", 70.0, 0.0, 400.0, 5.0));
    public final NumberSetting maxDelay = addSetting(new NumberSetting("Max delay ms", 120.0, 0.0, 500.0, 5.0));
    public final NumberSetting chance = addSetting(new NumberSetting("Chance %", 95.0, 50.0, 100.0, 1.0));
    public final NumberSetting minPitch = addSetting(new NumberSetting("Pitch min", 50.0, 0.0, 90.0, 1.0));
    public final NumberSetting maxPitch = addSetting(new NumberSetting("Pitch max", 90.0, 0.0, 90.0, 1.0));
    public final NumberSetting edgeMargin = addSetting(new NumberSetting("Margem borda", 0.08, 0.0, 0.35, 0.01));
    public final BooleanSetting onlyBlocks = addSetting(new BooleanSetting("So blocos", true));
    public final BooleanSetting onlyEdge = addSetting(new BooleanSetting("So na borda", true));
    public final BooleanSetting autoTarget = addSetting(new BooleanSetting("Alvo auto", true));
    public final BooleanSetting requireAim = addSetting(new BooleanSetting("Usar mira", false));
    public final BooleanSetting withRmb = addSetting(new BooleanSetting("Com RMB", true));
    public final BooleanSetting moveOnly = addSetting(new BooleanSetting("So em movimento", false));
    public final ModeSetting swing = addSetting(new ModeSetting("Swing", "Normal", "Normal", "Nenhum"));

    public AutoPlaceModule() {
        super("AutoPlace", "BlockAssist", Category.PLAYER, Keyboard.KEY_NONE, "Coloca bloco na ponte/borda");
    }
}
