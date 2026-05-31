package com.acpod.client.handler;

import com.acpod.client.module.ModuleManager;
import com.acpod.client.module.impl.movement.AutoSprintModule;
import com.acpod.client.module.impl.movement.BridgeAssistModule;
import com.acpod.client.module.impl.movement.SpeedModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

public class MovementHandler {

    private boolean bridgeSneak;
    private long bridgeStart;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !MinecraftHelper.inGame()) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();

        AutoSprintModule sprint = (AutoSprintModule) ModuleManager.getByName("AutoSprint");
        if (sprint != null && sprint.enabled) {
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), true);
        }

        SpeedModule speed = (SpeedModule) ModuleManager.getByName("Speed");
        if (speed != null && speed.enabled) {
            applySpeed(mc, speed);
        }

        BridgeAssistModule bridge = (BridgeAssistModule) ModuleManager.getByName("BridgeAssist");
        if (bridge == null || !bridge.enabled) {
            if (bridgeSneak) {
                KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), false);
                bridgeSneak = false;
            }
            return;
        }

        boolean movingBack = Keyboard.isKeyDown(mc.gameSettings.keyBindBack.getKeyCode());
        boolean strafe = Keyboard.isKeyDown(mc.gameSettings.keyBindLeft.getKeyCode())
                || Keyboard.isKeyDown(mc.gameSettings.keyBindRight.getKeyCode());

        if (movingBack || strafe) {
            if (bridgeStart == 0) {
                bridgeStart = System.currentTimeMillis();
            }
            if (!bridgeSneak && System.currentTimeMillis() - bridgeStart > 120) {
                KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), true);
                bridgeSneak = true;
            }
        } else {
            bridgeStart = 0;
            if (bridgeSneak) {
                KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), false);
                bridgeSneak = false;
            }
        }
    }

    private void applySpeed(Minecraft mc, SpeedModule speed) {
        if (mc.thePlayer == null) {
            return;
        }

        boolean moving = mc.thePlayer.movementInput.moveForward != 0.0F
                || mc.thePlayer.movementInput.moveStrafe != 0.0F;
        if (!moving) {
            return;
        }

        if (!mc.thePlayer.onGround) {
            return;
        }

        float mult = speed.multiplier.getFloat();
        double yaw = Math.toRadians(mc.thePlayer.rotationYaw);
        double forward = mc.thePlayer.movementInput.moveForward;
        double strafe = mc.thePlayer.movementInput.moveStrafe;

        if (forward != 0.0D) {
            if (strafe > 0.0D) {
                yaw -= (forward > 0.0D ? 45.0D : -45.0D);
            } else if (strafe < 0.0D) {
                yaw += (forward > 0.0D ? 45.0D : -45.0D);
            }
            strafe = 0.0D;
            forward = forward > 0.0D ? 1.0D : -1.0D;
        }

        double base = 0.2873D * mult;
        mc.thePlayer.motionX = forward * base * -Math.sin(yaw) + strafe * base * Math.cos(yaw);
        mc.thePlayer.motionZ = forward * base * Math.cos(yaw) + strafe * base * Math.sin(yaw);

        if (mc.thePlayer.isJumping && speed.jumpBoost.get() > 0.0D) {
            mc.thePlayer.motionY += speed.jumpBoost.get();
        }
    }
}
