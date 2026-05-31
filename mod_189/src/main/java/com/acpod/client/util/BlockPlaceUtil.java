package com.acpod.client.util;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

public final class BlockPlaceUtil {

    public static final class PlaceTarget {
        public final BlockPos blockPos;
        public final EnumFacing facing;
        public final Vec3 hitVec;

        PlaceTarget(BlockPos blockPos, EnumFacing facing, Vec3 hitVec) {
            this.blockPos = blockPos;
            this.facing = facing;
            this.hitVec = hitVec;
        }
    }

    private BlockPlaceUtil() {
    }

    public static PlaceTarget findBridgeTarget(EntityPlayerSP player, double edgeMargin, boolean moveOnly) {
        if (!player.onGround) {
            return null;
        }

        World world = player.worldObj;
        double[] move = getMoveDirection(player);
        double moveX = move[0];
        double moveZ = move[1];

        if (moveOnly && Math.abs(moveX) < 0.01D && Math.abs(moveZ) < 0.01D) {
            return null;
        }

        BlockPos feet = new BlockPos(player.posX, player.posY - 1.0D, player.posZ);
        int sx = moveX >= 0.01D ? 1 : (moveX <= -0.01D ? -1 : 0);
        int sz = moveZ >= 0.01D ? 1 : (moveZ <= -0.01D ? -1 : 0);

        if (sx == 0 && sz == 0) {
            sx = yawToX(player.rotationYaw);
            sz = yawToZ(player.rotationYaw);
        }

        BlockPos[] candidates = new BlockPos[]{
                feet.add(sx, 0, sz),
                feet.add(sx, -1, sz),
                feet.add(0, -1, sz),
                feet.add(sx, -1, 0),
                feet.add(sx, 0, 0),
                feet.add(0, 0, sz)
        };

        for (BlockPos airCandidate : candidates) {
            if (!world.isAirBlock(airCandidate)) {
                continue;
            }
            PlaceTarget target = targetForAir(world, airCandidate);
            if (target != null) {
                return target;
            }
        }
        return null;
    }

    public static PlaceTarget fromMouseOver(BlockPos pos, EnumFacing side, Vec3 hit) {
        if (pos == null || side == null) {
            return null;
        }
        return new PlaceTarget(pos, side, hit != null ? hit : centerHit(pos, side));
    }

    private static PlaceTarget targetForAir(World world, BlockPos airPos) {
        for (EnumFacing facing : EnumFacing.values()) {
            BlockPos neighbor = airPos.offset(facing);
            IBlockState state = world.getBlockState(neighbor);
            Block block = state.getBlock();
            if (block == null || block.getMaterial().isReplaceable() || world.isAirBlock(neighbor)) {
                continue;
            }
            return new PlaceTarget(neighbor, facing.getOpposite(), centerHit(neighbor, facing.getOpposite()));
        }
        return null;
    }

    private static Vec3 centerHit(BlockPos pos, EnumFacing face) {
        double x = pos.getX() + 0.5D + face.getFrontOffsetX() * 0.5D;
        double y = pos.getY() + 0.5D + face.getFrontOffsetY() * 0.5D;
        double z = pos.getZ() + 0.5D + face.getFrontOffsetZ() * 0.5D;
        return new Vec3(x, y, z);
    }

    private static double[] getMoveDirection(EntityPlayerSP player) {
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
        }

        double len = MathHelper.sqrt_double(moveX * moveX + moveZ * moveZ);
        if (len < 0.01D) {
            return new double[]{0.0D, 0.0D};
        }
        return new double[]{moveX / len, moveZ / len};
    }

    private static int yawToX(float yaw) {
        double rad = Math.toRadians(yaw);
        return (int) Math.signum(-Math.sin(rad));
    }

    private static int yawToZ(float yaw) {
        double rad = Math.toRadians(yaw);
        return (int) Math.signum(Math.cos(rad));
    }
}
