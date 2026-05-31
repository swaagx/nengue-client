package com.acpod.client.module.impl.movement;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.ModeSetting;
import org.lwjgl.input.Keyboard;

public class NoFallModule extends Module {

    public final BooleanSetting cancelDamage = addSetting(new BooleanSetting("Cancelar dano", true));
    public final BooleanSetting resetDistance = addSetting(new BooleanSetting("Zerar distancia", true));
    public final BooleanSetting spoofGround = addSetting(new BooleanSetting("Pacote onGround", true));
    public final ModeSetting mode = addSetting(new ModeSetting("Modo", "Completo", "Completo", "Pacotes", "Distancia"));

    public NoFallModule() {
        super("NoFall", "SoftLand", Category.MOVEMENT, Keyboard.KEY_NONE, "Protecao contra queda");
    }
}
