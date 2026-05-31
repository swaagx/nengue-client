package com.acpod.client.handler;

import com.acpod.client.module.ModuleManager;
import com.acpod.client.module.impl.combat.*;
import com.acpod.client.module.impl.movement.AutoSprintModule;
import com.acpod.client.module.impl.movement.BridgeAssistModule;
import com.acpod.client.module.impl.player.FastPlaceModule;
import com.acpod.client.util.ReachUtil;
import com.acpod.client.util.TimerUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Mouse;

import java.lang.reflect.Field;
import java.util.Random;

public class CombatHandler {

    private final Random random = new Random();
    private final TimerUtil clickTimer = new TimerUtil();
    private int hitCount;
    private int wTapTicks;

    private ReachModule reach() {
        return (ReachModule) ModuleManager.getByName("Reach");
    }

    private VelocityModule velocity() {
        return (VelocityModule) ModuleManager.getByName("Velocity");
    }

    private AutoClickModule autoClick() {
        return (AutoClickModule) ModuleManager.getByName("AutoClick");
    }

    private WTapModule wTap() {
        return (WTapModule) ModuleManager.getByName("WTap");
    }

    private BlockHitModule blockHit() {
        return (BlockHitModule) ModuleManager.getByName("BlockHit");
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !MinecraftHelper.inGame()) {
            return;
        }

        ReachModule reach = reach();
        if (reach != null && reach.enabled) {
            applyBlockReach(reach.reach.getFloat());
        }

        AutoClickModule ac = autoClick();
        if (ac != null && ac.enabled && Mouse.isButtonDown(0)) {
            handleAutoClick(ac);
        }

        FastPlaceModule fastPlace = (FastPlaceModule) ModuleManager.getByName("FastPlace");
        if (fastPlace != null && fastPlace.enabled) {
            try {
                Field field = Minecraft.class.getDeclaredField("rightClickDelayTimer");
                field.setAccessible(true);
                field.setInt(Minecraft.getMinecraft(), fastPlace.delay.getInt());
            } catch (Exception ignored) {
            }
        }

        if (wTapTicks > 0) {
            wTapTicks--;
            if (wTapTicks == 0) {
                KeyBinding.setKeyBindState(Minecraft.getMinecraft().gameSettings.keyBindForward.getKeyCode(), true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onMouseAttack(MouseEvent event) {
        if (event.button != 0 || !event.buttonstate) {
            return;
        }

        ReachModule reach = reach();
        if (reach == null || !reach.enabled) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.playerController == null) {
            return;
        }

        MovingObjectPosition mop = mc.objectMouseOver;
        if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY) {
            Entity current = mop.entityHit;
            if (current != null && mc.thePlayer.getDistanceToEntity(current) <= 3.0F) {
                return;
            }
        }

        Entity target = ReachUtil.getEntityInReach(mc.thePlayer, reach.reach.get());
        if (target == null || mc.thePlayer.getDistanceToEntity(target) <= 3.0F) {
            return;
        }

        mc.playerController.attackEntity(mc.thePlayer, target);
        mc.thePlayer.swingItem();
        onHit();
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onKnockBack(LivingKnockBackEvent event) {
        VelocityModule vel = velocity();
        if (vel == null || !vel.enabled) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || event.entity != mc.thePlayer) {
            return;
        }

        if (random.nextInt(100) >= vel.chance.getInt()) {
            return;
        }

        if (vel.horizontal.get() <= 0.0 && vel.vertical.get() <= 0.0) {
            event.setCanceled(true);
            return;
        }

        if (vel.horizontal.get() >= 100.0 && vel.vertical.get() >= 100.0) {
            return;
        }

        float mult = vel.horizontal.getFloat() / 100.0F;
        event.setStrength(event.getStrength() * mult);
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        VelocityModule vel = velocity();
        if (vel == null || !vel.enabled) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || event.entity != mc.thePlayer) {
            return;
        }

        if (mc.thePlayer.hurtTime <= 0) {
            return;
        }

        if (random.nextInt(100) >= vel.chance.getInt()) {
            return;
        }

        double hMult = vel.horizontal.get() / 100.0D;
        double vMult = vel.vertical.get() / 100.0D;

        if (hMult <= 0.0D) {
            mc.thePlayer.motionX = 0.0D;
            mc.thePlayer.motionZ = 0.0D;
        } else if (hMult < 1.0D) {
            mc.thePlayer.motionX *= hMult;
            mc.thePlayer.motionZ *= hMult;
        }

        if (vMult <= 0.0D) {
            if (mc.thePlayer.motionY > 0.0D) {
                mc.thePlayer.motionY = 0.0D;
            }
        } else if (vMult < 1.0D) {
            mc.thePlayer.motionY *= vMult;
        }
    }

    private void handleAutoClick(AutoClickModule ac) {
        int min = ac.minCps.getInt();
        int max = ac.maxCps.getInt();
        if (min > max) {
            int tmp = min;
            min = max;
            max = tmp;
        }

        long delay = (long) (1000.0 / (min + random.nextInt(Math.max(1, max - min + 1))));
        if (!clickTimer.passed(delay)) {
            return;
        }

        clickTimer.reset();
        Minecraft mc = Minecraft.getMinecraft();
        MovingObjectPosition mop = mc.objectMouseOver;
        if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY) {
            mc.playerController.attackEntity(mc.thePlayer, mop.entityHit);
            mc.thePlayer.swingItem();
            onHit();
            return;
        }

        ReachModule reach = reach();
        if (reach != null && reach.enabled) {
            Entity target = ReachUtil.getEntityInReach(mc.thePlayer, reach.reach.get());
            if (target != null) {
                mc.playerController.attackEntity(mc.thePlayer, target);
                mc.thePlayer.swingItem();
                onHit();
            }
        }
    }

    private void onHit() {
        hitCount++;

        WTapModule wTap = wTap();
        if (wTap != null && wTap.enabled && hitCount > 1 && hitCount % 2 == 0) {
            KeyBinding.setKeyBindState(Minecraft.getMinecraft().gameSettings.keyBindForward.getKeyCode(), false);
            wTapTicks = Math.max(1, wTap.delay.getInt() / 50);
        }

        BlockHitModule blockHit = blockHit();
        if (blockHit != null && blockHit.enabled && hitCount % blockHit.every.getInt() == 0) {
            Minecraft.getMinecraft().rightClickMouse();
        }
    }

    private void applyBlockReach(float reach) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.playerController == null) {
            return;
        }
        try {
            Field reachField = PlayerControllerMP.class.getDeclaredField("blockReachDistance");
            reachField.setAccessible(true);
            reachField.setFloat(mc.playerController, reach);
        } catch (Exception ignored) {
        }
    }
}
