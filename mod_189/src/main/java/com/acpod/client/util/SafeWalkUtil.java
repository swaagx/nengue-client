package com.acpod.client.util;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public final class SafeWalkUtil {

    private SafeWalkUtil() {
    }

    public static boolean wouldStepOff(EntityPlayerSP player, double margin, String mode, int minSupport) {
        if (!player.onGround || player.motionY > 0.0D) {
            return false;
        }

        double[] move = getMoveVector(player);
        double moveX = move[0];
        double moveZ = move[1];
        if (Math.abs(moveX) < 0.001D && Math.abs(moveZ) < 0.001D) {
            return false;
        }

        int supported = countSupportedCorners(player, margin);
        if (supported < minSupport) {
            return false;
        }

        if ("Quina".equalsIgnoreCase(mode)) {
            return wouldStepOffLeadingEdge(player, margin, moveX, moveZ);
        }
        return wouldStepOffFull(player, margin, moveX, moveZ);
    }

    public static boolean isNearEdge(EntityPlayerSP player, double margin) {
        if (!player.onGround) {
            return false;
        }
        return countSupportedCorners(player, margin) <= 3;
    }

    public static int countSupportedCorners(EntityPlayerSP player, double margin) {
        World world = player.worldObj;
        AxisAlignedBB box = player.getEntityBoundingBox();
        double y = player.posY - 1.0D;
        double[][] corners = new double[][]{
                {box.minX + margin, box.minZ + margin},
                {box.maxX - margin, box.minZ + margin},
                {box.minX + margin, box.maxZ - margin},
                {box.maxX - margin, box.maxZ - margin}
        };
        int supported = 0;
        for (double[] corner : corners) {
            if (!world.isAirBlock(new BlockPos(corner[0], y, corner[1]))) {
                supported++;
            }
        }
        return supported;
    }

    public static double[] getMoveVector(EntityPlayerSP player) {
        double moveX = player.motionX;
        double moveZ = player.motionZ;
        float forward = player.movementInput.moveForward;
        float strafe = player.movementInput.moveStrafe;

        if (Math.abs(moveX) < 0.003D && Math.abs(moveZ) < 0.003D) {
            if (forward == 0.0F && strafe == 0.0F) {
                return new double[]{0.0D, 0.0D};
            }
            double yaw = Math.toRadians(player.rotationYaw);
            moveX = -Math.sin(yaw) * forward + Math.cos(yaw) * strafe;
            moveZ = Math.cos(yaw) * forward + Math.sin(yaw) * strafe;
            double len = MathHelper.sqrt_double(moveX * moveX + moveZ * moveZ);
            if (len < 0.01D) {
                return new double[]{0.0D, 0.0D};
            }
            moveX = moveX / len * 0.28D;
            moveZ = moveZ / len * 0.28D;
        }
        return new double[]{moveX, moveZ};
    }

    private static boolean wouldStepOffFull(EntityPlayerSP player, double margin, double moveX, double moveZ) {
        World world = player.worldObj;
        AxisAlignedBB box = player.getEntityBoundingBox();
        double nextMinX = box.minX + moveX;
        double nextMaxX = box.maxX + moveX;
        double nextMinZ = box.minZ + moveZ;
        double nextMaxZ = box.maxZ + moveZ;
        double y = player.posY - 1.0D;

        double[][] corners = new double[][]{
                {nextMinX + margin, nextMinZ + margin},
                {nextMaxX - margin, nextMinZ + margin},
                {nextMinX + margin, nextMaxZ - margin},
                {nextMaxX - margin, nextMaxZ - margin}
        };

        for (double[] corner : corners) {
            if (world.isAirBlock(new BlockPos(corner[0], y, corner[1]))) {
                return true;
            }
        }
        return false;
    }

    private static boolean wouldStepOffLeadingEdge(EntityPlayerSP player, double margin,
                                                   double moveX, double moveZ) {
        World world = player.worldObj;
        AxisAlignedBB box = player.getEntityBoundingBox();
        double nextMinX = box.minX + moveX;
        double nextMaxX = box.maxX + moveX;
        double nextMinZ = box.minZ + moveZ;
        double nextMaxZ = box.maxZ + moveZ;
        double y = player.posY - 1.0D;

        double[][] leading = leadingCorners(nextMinX, nextMaxX, nextMinZ, nextMaxZ, moveX, moveZ, margin);
        for (double[] corner : leading) {
            if (world.isAirBlock(new BlockPos(corner[0], y, corner[1]))) {
                return true;
            }
        }
        return false;
    }

    private static double[][] leadingCorners(double minX, double maxX, double minZ, double maxZ,
                                             double moveX, double moveZ, double margin) {
        if (moveX > 0.001D && moveZ > 0.001D) {
            return new double[][]{{maxX - margin, maxZ - margin}};
        }
        if (moveX > 0.001D && moveZ < -0.001D) {
            return new double[][]{{maxX - margin, minZ + margin}};
        }
        if (moveX < -0.001D && moveZ > 0.001D) {
            return new double[][]{{minX + margin, maxZ - margin}};
        }
        if (moveX < -0.001D && moveZ < -0.001D) {
            return new double[][]{{minX + margin, minZ + margin}};
        }
        if (moveX > 0.001D) {
            return new double[][]{{maxX - margin, minZ + margin}, {maxX - margin, maxZ - margin}};
        }
        if (moveX < -0.001D) {
            return new double[][]{{minX + margin, minZ + margin}, {minX + margin, maxZ - margin}};
        }
        if (moveZ > 0.001D) {
            return new double[][]{{minX + margin, maxZ - margin}, {maxX - margin, maxZ - margin}};
        }
        return new double[][]{{minX + margin, minZ + margin}, {maxX - margin, minZ + margin}};
    }
}
