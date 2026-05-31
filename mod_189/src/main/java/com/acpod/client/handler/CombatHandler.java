package com.acpod.client.handler;

import com.acpod.client.module.ModuleManager;
import com.acpod.client.module.impl.combat.AutoClickModule;
import com.acpod.client.module.impl.combat.ReachModule;
import com.acpod.client.module.impl.combat.VelocityModule;
import com.acpod.client.util.CpsTracker;
import com.acpod.client.util.ReachUtil;
import com.acpod.client.util.TimerUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import org.lwjgl.input.Mouse;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Random;

public class CombatHandler {

    private static final int MOUSE1 = 0;

    private final Random random = new Random();
    private final TimerUtil clickTimer = new TimerUtil();
    private Field leftClickCounterField;
    private Method clickMouseMethod;
    private boolean mouse1Down;

    public static int getCps() {
        return CpsTracker.getLeftCps();
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onManualClickCps(MouseEvent event) {
        if (event.button != MOUSE1 || !event.buttonstate || event.isCanceled() || !MinecraftHelper.inGame()) {
            return;
        }
        AutoClickModule ac = (AutoClickModule) ModuleManager.getByName("AutoClick");
        if (ac != null && ac.enabled) {
            return;
        }
        CpsTracker.recordLeftClick();
    }

    @SubscribeEvent
    public void onMouseButton(MouseEvent event) {
        if (event.button == MOUSE1) {
            mouse1Down = event.buttonstate;
        }
    }

    @SubscribeEvent
    public void onMouseInput(InputEvent.MouseInputEvent event) {
        if (Mouse.getEventButton() == MOUSE1) {
            mouse1Down = Mouse.getEventButtonState();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onMouseAttack(MouseEvent event) {
        if (event.button != MOUSE1) {
            return;
        }

        AutoClickModule ac = (AutoClickModule) ModuleManager.getByName("AutoClick");
        if (ac != null && ac.enabled && MinecraftHelper.inGame()) {
            event.setCanceled(true);
            return;
        }

        if (!event.buttonstate || !MinecraftHelper.inGame()) {
            return;
        }

        ReachModule reach = (ReachModule) ModuleManager.getByName("Reach");
        if (reach == null || !reach.enabled) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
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
        CpsTracker.recordLeftClick();
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !MinecraftHelper.inGame()) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();

        ReachModule reach = (ReachModule) ModuleManager.getByName("Reach");
        if (reach != null && reach.enabled) {
            applyBlockReach(reach.blockReach.getFloat());
        }

        AutoClickModule ac = (AutoClickModule) ModuleManager.getByName("AutoClick");
        if (ac != null && ac.enabled && isMouse1Held()) {
            handleAutoClick(ac, mc);
        }
    }

    private boolean isMouse1Held() {
        return mouse1Down || Mouse.isButtonDown(MOUSE1);
    }

    private void handleAutoClick(AutoClickModule ac, Minecraft mc) {
        if (mc.thePlayer == null || mc.playerController == null) {
            return;
        }
        if (ac.holdOnly.get() && !isMouse1Held()) {
            return;
        }

        int min = ac.minCps.getInt();
        int max = ac.maxCps.getInt();
        if (min > max) {
            int t = min;
            min = max;
            max = t;
        }

        int cps = min;
        if (max > min) {
            cps = min + random.nextInt(max - min + 1);
        }
        long delay = Math.max(1L, 1000L / cps);
        if (!clickTimer.passed(delay)) {
            return;
        }
        clickTimer.reset();

        CpsTracker.recordLeftClick();
        performLeftClick(mc, ac);
    }

    private void performLeftClick(Minecraft mc, AutoClickModule ac) {
        resetLeftClickCounter(mc);

        Entity target = resolveAttackTarget(mc, ac);
        if (target != null) {
            mc.playerController.attackEntity(mc.thePlayer, target);
            mc.thePlayer.swingItem();
            return;
        }

        MovingObjectPosition mop = mc.objectMouseOver;
        if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK && ac.breakBlocks.get()) {
            BlockPos pos = mop.getBlockPos();
            if (!mc.theWorld.isAirBlock(pos) && !mc.thePlayer.isUsingItem()) {
                if (mc.playerController.onPlayerDamageBlock(pos, mop.sideHit)
                        || mc.playerController.clickBlock(pos, mop.sideHit)) {
                    mc.thePlayer.swingItem();
                    return;
                }
            }
        }

        if (ac.emptySwing.get()) {
            try {
                if (clickMouseMethod == null) {
                    clickMouseMethod = Minecraft.class.getDeclaredMethod("clickMouse");
                    clickMouseMethod.setAccessible(true);
                }
                clickMouseMethod.invoke(mc);
            } catch (Exception ignored) {
                mc.thePlayer.swingItem();
            }
        }
    }

    private Entity resolveAttackTarget(Minecraft mc, AutoClickModule ac) {
        double reach = ac.reach.get();
        ReachModule reachModule = (ReachModule) ModuleManager.getByName("Reach");
        if (reachModule != null && reachModule.enabled && reachModule.reach.get() > reach) {
            reach = reachModule.reach.get();
        }

        boolean playersOnly = ac.playersOnly.get();
        if (reachModule != null && reachModule.enabled && reachModule.playersOnly.get()) {
            playersOnly = true;
        }

        if (ac.prioritizeEntity.get()) {
            Entity ray = ReachUtil.getPointedEntity(mc);
            if (isValidTarget(ray, mc, reach, playersOnly)) {
                return ray;
            }

            Entity inReach = ReachUtil.getEntityInReach(mc.thePlayer, reach, playersOnly);
            if (isValidTarget(inReach, mc, reach, playersOnly)) {
                return inReach;
            }
            return null;
        }

        Entity ray = ReachUtil.getPointedEntity(mc);
        if (isValidTarget(ray, mc, reach, playersOnly)) {
            return ray;
        }
        return null;
    }

    private boolean isValidTarget(Entity entity, Minecraft mc, double reach, boolean playersOnly) {
        if (entity == null || entity.isDead || entity == mc.thePlayer) {
            return false;
        }
        if (playersOnly && !(entity instanceof net.minecraft.entity.player.EntityPlayer)) {
            return false;
        }
        return mc.thePlayer.getDistanceToEntity(entity) <= reach + 0.1D;
    }

    private void resetLeftClickCounter(Minecraft mc) {
        try {
            if (leftClickCounterField == null) {
                leftClickCounterField = Minecraft.class.getDeclaredField("leftClickCounter");
                leftClickCounterField.setAccessible(true);
            }
            leftClickCounterField.setInt(mc, 0);
        } catch (Exception ignored) {
        }
        try {
            Field field = Minecraft.class.getDeclaredField("field_71467_r");
            field.setAccessible(true);
            field.setInt(mc, 0);
        } catch (Exception ignored) {
        }
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        VelocityModule vel = (VelocityModule) ModuleManager.getByName("Velocity");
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
