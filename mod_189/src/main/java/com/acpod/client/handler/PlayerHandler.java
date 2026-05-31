package com.acpod.client.handler;

import com.acpod.client.module.ModuleManager;
import com.acpod.client.module.impl.player.AutoPlaceModule;
import com.acpod.client.module.impl.player.FastPlaceModule;
import com.acpod.client.util.BlockPlaceUtil;
import com.acpod.client.util.CpsTracker;
import com.acpod.client.util.SafeWalkUtil;
import com.acpod.client.util.TimerUtil;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Mouse;

import java.lang.reflect.Field;
import java.util.Random;

public class PlayerHandler {

    private static final int MOUSE2 = 1;

    private final Random random = new Random();
    private final TimerUtil placeTimer = new TimerUtil();
    private long nextPlaceDelay = 100L;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !MinecraftHelper.inGame()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        applyFastPlace(mc);
        applyAutoPlace(mc);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onRightClickCps(MouseEvent event) {
        if (event.button != MOUSE2 || !event.buttonstate || event.isCanceled() || !MinecraftHelper.inGame()) {
            return;
        }
        CpsTracker.recordRightClick();
    }

    private void applyFastPlace(Minecraft mc) {
        FastPlaceModule fastPlace = (FastPlaceModule) ModuleManager.getByName("FastPlace");
        if (fastPlace == null || !fastPlace.enabled || mc.thePlayer == null) {
            return;
        }

        if (!fastPlace.whileMoving.get()) {
            float forward = mc.thePlayer.movementInput.moveForward;
            float strafe = mc.thePlayer.movementInput.moveStrafe;
            if (forward != 0.0F || strafe != 0.0F) {
                return;
            }
        }

        ItemStack held = mc.thePlayer.getHeldItem();
        if (fastPlace.blocksOnly.get()) {
            if (held == null || !(held.getItem() instanceof ItemBlock)) {
                return;
            }
        }

        try {
            Field field = Minecraft.class.getDeclaredField("rightClickDelayTimer");
            field.setAccessible(true);
            field.setInt(mc, fastPlace.delay.getInt());
        } catch (Exception ignored) {
        }
    }

    private void applyAutoPlace(Minecraft mc) {
        AutoPlaceModule autoPlace = (AutoPlaceModule) ModuleManager.getByName("AutoPlace");
        if (autoPlace == null || !autoPlace.enabled || mc.thePlayer == null || mc.playerController == null) {
            return;
        }

        EntityPlayerSP player = mc.thePlayer;
        if (mc.currentScreen != null || !player.onGround) {
            return;
        }

        ItemStack held = player.getHeldItem();
        if (held == null || held.stackSize <= 0) {
            return;
        }
        if (autoPlace.onlyBlocks.get() && !(held.getItem() instanceof ItemBlock)) {
            return;
        }

        float pitch = player.rotationPitch;
        if (pitch < autoPlace.minPitch.getFloat() || pitch > autoPlace.maxPitch.getFloat()) {
            return;
        }

        if (autoPlace.onlyEdge.get()
                && !SafeWalkUtil.isNearEdge(player, autoPlace.edgeMargin.get())) {
            return;
        }

        if (!autoPlace.withRmb.get() && Mouse.isButtonDown(MOUSE2)) {
            return;
        }

        if (random.nextInt(100) >= autoPlace.chance.getInt()) {
            return;
        }

        if (!placeTimer.passed(nextPlaceDelay)) {
            return;
        }

        BlockPlaceUtil.PlaceTarget target = resolveTarget(mc, autoPlace);
        if (target == null) {
            return;
        }

        if (!placeBlock(mc, held, target)) {
            return;
        }

        if (!autoPlace.swing.is("Nenhum")) {
            player.swingItem();
        }
        scheduleNextPlace(autoPlace);
    }

    private BlockPlaceUtil.PlaceTarget resolveTarget(Minecraft mc, AutoPlaceModule autoPlace) {
        MovingObjectPosition mop = mc.objectMouseOver;
        if (autoPlace.requireAim.get() && mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            BlockPos pos = mop.getBlockPos();
            Block block = mc.theWorld.getBlockState(pos).getBlock();
            if (block != null && !block.getMaterial().isReplaceable()) {
                return BlockPlaceUtil.fromMouseOver(pos, mop.sideHit, mop.hitVec);
            }
        }

        if (autoPlace.autoTarget.get()) {
            return BlockPlaceUtil.findBridgeTarget(
                    mc.thePlayer,
                    autoPlace.edgeMargin.get(),
                    autoPlace.moveOnly.get());
        }
        return null;
    }

    private boolean placeBlock(Minecraft mc, ItemStack stack, BlockPlaceUtil.PlaceTarget target) {
        try {
            boolean placed = mc.playerController.onPlayerRightClick(
                    mc.thePlayer,
                    mc.theWorld,
                    stack,
                    target.blockPos,
                    target.facing,
                    target.hitVec);
            if (placed) {
                placeTimer.reset();
            }
            return placed;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void scheduleNextPlace(AutoPlaceModule autoPlace) {
        placeTimer.reset();
        int min = autoPlace.minDelay.getInt();
        int max = autoPlace.maxDelay.getInt();
        if (min > max) {
            int t = min;
            min = max;
            max = t;
        }
        nextPlaceDelay = min;
        if (max > min) {
            nextPlaceDelay += random.nextInt(max - min + 1);
        }
    }
}
