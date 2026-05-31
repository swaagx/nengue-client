package com.acpod.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import java.util.List;

public final class ReachUtil {

    private ReachUtil() {
    }

    public static Entity getEntityInReach(EntityPlayer player, double reach) {
        return getEntityInReach(player, reach, false);
    }

    public static Entity getEntityInReach(EntityPlayer player, double reach, boolean playersOnly) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || player == null) {
            return null;
        }

        Vec3 eye = player.getPositionEyes(1.0F);
        Vec3 look = player.getLook(1.0F);
        Vec3 end = eye.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);

        Entity pointed = null;
        double closest = reach;

        List<Entity> entities = mc.theWorld.getEntitiesWithinAABBExcludingEntity(
                player,
                player.getEntityBoundingBox()
                        .addCoord(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach)
                        .expand(1.0D, 1.0D, 1.0D)
        );

        for (Entity entity : entities) {
            if (entity.isDead || entity == player) {
                continue;
            }
            if (playersOnly && !(entity instanceof EntityPlayer)) {
                continue;
            }
            if (!entity.canBeCollidedWith()) {
                continue;
            }

            float border = entity.getCollisionBorderSize();
            AxisAlignedBB box = entity.getEntityBoundingBox().expand(border, border, border);
            MovingObjectPosition hit = box.calculateIntercept(eye, end);

            if (box.isVecInside(eye)) {
                if (reach >= 0.0D) {
                    pointed = entity;
                    closest = 0.0D;
                }
            } else if (hit != null) {
                double distance = eye.distanceTo(hit.hitVec);
                if (distance < closest) {
                    closest = distance;
                    pointed = entity;
                }
            }
        }

        return pointed;
    }

    public static Entity getPointedEntity(Minecraft mc) {
        if (mc == null) {
            return null;
        }
        MovingObjectPosition mop = mc.objectMouseOver;
        if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY && mop.entityHit != null) {
            return mop.entityHit;
        }
        try {
            java.lang.reflect.Field field = Minecraft.class.getDeclaredField("pointedEntity");
            field.setAccessible(true);
            Object value = field.get(mc);
            if (value instanceof Entity) {
                return (Entity) value;
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
