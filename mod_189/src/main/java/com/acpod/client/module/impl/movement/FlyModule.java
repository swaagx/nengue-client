package com.acpod.client.module.impl.movement;

import com.acpod.client.module.Category;
import com.acpod.client.module.Module;
import com.acpod.client.module.setting.BooleanSetting;
import com.acpod.client.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;

public class FlyModule extends Module {

    public final NumberSetting horizontal = addSetting(new NumberSetting("Horizontal", 1.0, 0.2, 5.0, 0.1));
    public final NumberSetting vertical = addSetting(new NumberSetting("Vertical", 0.6, 0.1, 3.0, 0.1));
    public final BooleanSetting antiKick = addSetting(new BooleanSetting("Anti kick", true));
    public final BooleanSetting glide = addSetting(new BooleanSetting("Planar parado", false));

    public FlyModule() {
        super("Fly", "Elevate", Category.MOVEMENT, Keyboard.KEY_NONE, "Voo configuravel");
    }

    @Override
    public void onDisable() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer != null) {
            mc.thePlayer.capabilities.allowFlying = false;
            mc.thePlayer.capabilities.isFlying = false;
        }
    }
}
