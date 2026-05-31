package com.acpod.client.handler;

import com.acpod.client.module.ModuleManager;
import com.acpod.client.module.impl.movement.FlyModule;
import com.acpod.client.module.impl.movement.JesusModule;
import com.acpod.client.module.impl.movement.NoFallModule;
import com.acpod.client.module.impl.movement.SafeWalkModule;
import com.acpod.client.module.impl.movement.SpeedModule;
import com.acpod.client.util.SafeWalkUtil;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

public class MovementHandler {

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null || mc.currentScreen != null) {
            return;
        }

        EntityPlayerSP player = mc.thePlayer;

        NoFallModule noFall = (NoFallModule) ModuleManager.getByName("NoFall");
        if (noFall != null && noFall.enabled && noFall.spoofGround.get()
                && (noFall.mode.is("Completo") || noFall.mode.is("Pacotes"))) {
            applyNoFallPackets(mc, player);
        }

        SpeedModule speed = (SpeedModule) ModuleManager.getByName("Speed");
        if (speed != null && speed.enabled) {
            applySpeed(mc, speed);
        }

        FlyModule fly = (FlyModule) ModuleManager.getByName("Fly");
        if (fly != null && fly.enabled) {
            applyFly(player, fly);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || event.entity != mc.thePlayer) {
            return;
        }

        EntityPlayer player = mc.thePlayer;

        NoFallModule noFall = (NoFallModule) ModuleManager.getByName("NoFall");
        if (noFall != null && noFall.enabled && noFall.resetDistance.get()
                && (noFall.mode.is("Completo") || noFall.mode.is("Distancia"))) {
            player.fallDistance = 0.0F;
        }

        JesusModule jesus = (JesusModule) ModuleManager.getByName("Jesus");
        if (jesus != null && jesus.enabled) {
            applyJesus(player, jesus);
        }

        if (mc.thePlayer instanceof EntityPlayerSP) {
            SafeWalkModule safeWalk = (SafeWalkModule) ModuleManager.getByName("SafeWalk");
            if (safeWalk != null && safeWalk.enabled) {
                applySafeWalk((EntityPlayerSP) mc.thePlayer, safeWalk);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onFall(LivingFallEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || event.entity != mc.thePlayer) {
            return;
        }

        NoFallModule noFall = (NoFallModule) ModuleManager.getByName("NoFall");
        if (noFall != null && noFall.enabled && noFall.cancelDamage.get()
                && (noFall.mode.is("Completo") || noFall.mode.is("Distancia"))) {
            event.setCanceled(true);
            event.distance = 0.0F;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onHurt(LivingHurtEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || event.entity != mc.thePlayer) {
            return;
        }

        NoFallModule noFall = (NoFallModule) ModuleManager.getByName("NoFall");
        if (noFall != null && noFall.enabled && noFall.cancelDamage.get()
                && (noFall.mode.is("Completo") || noFall.mode.is("Distancia"))
                && event.source == DamageSource.fall) {
            event.setCanceled(true);
        }
    }

    private void applySafeWalk(EntityPlayerSP player, SafeWalkModule safeWalk) {
        if (safeWalk.ignoreJump.get() && Keyboard.isKeyDown(Keyboard.KEY_SPACE)) {
            return;
        }
        if (player.motionY > 0.05D) {
            return;
        }
        if (safeWalk.ignoreSneak.get() && player.isSneaking()) {
            return;
        }
        if (!player.onGround) {
            return;
        }

        if (!SafeWalkUtil.wouldStepOff(player, safeWalk.edge.get(), safeWalk.mode.get(), safeWalk.minSupport.getInt())) {
            return;
        }

        double[] move = SafeWalkUtil.getMoveVector(player);
        double moveX = move[0];
        double moveZ = move[1];

        if (safeWalk.action.is("Parar")) {
            player.motionX = 0.0D;
            player.motionZ = 0.0D;
            player.movementInput.moveForward = 0.0F;
            player.movementInput.moveStrafe = 0.0F;
            return;
        }

        if (moveX > 0.001D) {
            player.motionX = Math.min(player.motionX, 0.0D);
        } else if (moveX < -0.001D) {
            player.motionX = Math.max(player.motionX, 0.0D);
        }
        if (moveZ > 0.001D) {
            player.motionZ = Math.min(player.motionZ, 0.0D);
        } else if (moveZ < -0.001D) {
            player.motionZ = Math.max(player.motionZ, 0.0D);
        }
    }

    private void applyNoFallPackets(Minecraft mc, EntityPlayerSP player) {
        player.fallDistance = 0.0F;
        if (mc.getNetHandler() == null) {
            return;
        }
        if (!player.onGround && player.motionY <= 0.0D) {
            mc.getNetHandler().addToSendQueue(new C03PacketPlayer(true));
            mc.getNetHandler().addToSendQueue(new C03PacketPlayer.C04PacketPlayerPosition(
                    player.posX, player.posY, player.posZ, true));
        }
    }

    private void applyJesus(EntityPlayer player, JesusModule jesus) {
        if (!jesus.ignoreSneak.get() && Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            return;
        }

        if (player.isInWater() && jesus.water.get()) {
            applyLiquidWalk(player, jesus);
            return;
        }
        if (player.isInLava() && jesus.lava.get()) {
            applyLiquidWalk(player, jesus);
            return;
        }

        BlockPos surface = new BlockPos(player.posX, player.posY - 0.2D, player.posZ);
        Material material = player.worldObj.getBlockState(surface).getBlock().getMaterial();
        if (material == Material.water && jesus.water.get()) {
            player.motionY = Math.max(player.motionY, 0.0D);
            player.fallDistance = 0.0F;
            player.onGround = true;
        } else if (material == Material.lava && jesus.lava.get()) {
            player.motionY = Math.max(player.motionY, 0.0D);
            player.fallDistance = 0.0F;
            player.onGround = true;
        }
    }

    private void applyLiquidWalk(EntityPlayer player, JesusModule jesus) {
        if (player.motionY < 0.0D) {
            player.motionY = 0.0D;
        }
        player.motionY += jesus.speed.get();
        player.fallDistance = 0.0F;
        player.onGround = true;
    }

    private void applyFly(EntityPlayer player, FlyModule fly) {
        player.capabilities.allowFlying = true;
        player.capabilities.isFlying = true;
        player.capabilities.setFlySpeed(fly.horizontal.getFloat() * 0.05F);
        player.fallDistance = 0.0F;

        if (fly.glide.get()) {
            player.motionY = 0.0D;
        } else {
            player.motionY = 0.0D;
            if (Keyboard.isKeyDown(Keyboard.KEY_SPACE)) {
                player.motionY = fly.vertical.get();
            } else if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
                player.motionY = -fly.vertical.get();
            }
        }
    }

    private void applySpeed(Minecraft mc, SpeedModule speed) {
        if (speed.groundOnly.get() && !mc.thePlayer.onGround) {
            return;
        }

        float forward = mc.thePlayer.movementInput.moveForward;
        float strafe = mc.thePlayer.movementInput.moveStrafe;
        if (forward == 0.0F && strafe == 0.0F) {
            return;
        }

        float mult = speed.multiplier.getFloat();
        double yaw = Math.toRadians(mc.thePlayer.rotationYaw);
        double f = forward;
        double s = strafe;

        if (speed.strafeFix.get() && f != 0.0D) {
            if (s > 0.0D) {
                yaw -= Math.toRadians(f > 0.0D ? 45.0D : -45.0D);
            } else if (s < 0.0D) {
                yaw += Math.toRadians(f > 0.0D ? 45.0D : -45.0D);
            }
            s = 0.0D;
            f = f > 0.0D ? 1.0D : -1.0D;
        }

        double base = 0.2873D * mult;
        mc.thePlayer.motionX = f * base * -Math.sin(yaw) + s * base * Math.cos(yaw);
        mc.thePlayer.motionZ = f * base * Math.cos(yaw) + s * base * Math.sin(yaw);

        if (speed.jumpBoost.get() > 0.0D && mc.thePlayer.onGround && mc.gameSettings.keyBindJump.isKeyDown()) {
            mc.thePlayer.motionY = speed.jumpBoost.get();
        }
    }
}
