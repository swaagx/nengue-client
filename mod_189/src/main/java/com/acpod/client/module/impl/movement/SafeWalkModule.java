package com.acpod.client.module.impl.movement;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.ModeSetting;
import com.acpod.client.module.setting.NumberSetting;
import org.lwjgl.input.Keyboard;

public class SafeWalkModule extends Module {

    public final NumberSetting edge = addSetting(new NumberSetting("Margem", 0.05, 0.0, 0.35, 0.01));
    public final ModeSetting mode = addSetting(new ModeSetting("Modo", "Quina", "Quina", "Completo"));
    public final ModeSetting action = addSetting(new ModeSetting("Acao", "Parar", "Parar", "Clip"));
    public final NumberSetting minSupport = addSetting(new NumberSetting("Suporte min", 1.0, 1.0, 4.0, 1.0));
    public final BooleanSetting ignoreJump = addSetting(new BooleanSetting("Ignorar pulo", true));
    public final BooleanSetting ignoreSneak = addSetting(new BooleanSetting("Ignorar sneak", false));

    public SafeWalkModule() {
        super("SafeWalk", "EdgeGuard", Category.MOVEMENT, Keyboard.KEY_NONE, "Impede cair na borda");
    }
}
