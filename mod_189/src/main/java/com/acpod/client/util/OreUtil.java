package com.acpod.client.util;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

public final class OreUtil {

    private OreUtil() {
    }

    public static boolean isValuable(Block block) {
        if (block == null) {
            return false;
        }
        return block == Blocks.coal_ore
                || block == Blocks.iron_ore
                || block == Blocks.gold_ore
                || block == Blocks.diamond_ore
                || block == Blocks.emerald_ore
                || block == Blocks.lapis_ore
                || block == Blocks.redstone_ore
                || block == Blocks.lit_redstone_ore
                || block == Blocks.quartz_ore
                || block == Blocks.chest
                || block == Blocks.trapped_chest
                || block == Blocks.mob_spawner;
    }

    public static float[] colorFor(Block block) {
        if (block == Blocks.diamond_ore) {
            return new float[]{0.3F, 0.95F, 1.0F, 0.55F};
        }
        if (block == Blocks.emerald_ore) {
            return new float[]{0.2F, 1.0F, 0.4F, 0.55F};
        }
        if (block == Blocks.gold_ore) {
            return new float[]{1.0F, 0.85F, 0.2F, 0.55F};
        }
        if (block == Blocks.iron_ore) {
            return new float[]{0.85F, 0.85F, 0.85F, 0.5F};
        }
        if (block == Blocks.coal_ore) {
            return new float[]{0.35F, 0.35F, 0.35F, 0.5F};
        }
        if (block == Blocks.lapis_ore) {
            return new float[]{0.2F, 0.35F, 1.0F, 0.55F};
        }
        if (block == Blocks.redstone_ore || block == Blocks.lit_redstone_ore) {
            return new float[]{1.0F, 0.15F, 0.15F, 0.55F};
        }
        if (block == Blocks.quartz_ore) {
            return new float[]{0.95F, 0.95F, 0.95F, 0.5F};
        }
        if (block == Blocks.chest || block == Blocks.trapped_chest) {
            return new float[]{1.0F, 0.65F, 0.1F, 0.45F};
        }
        if (block == Blocks.mob_spawner) {
            return new float[]{0.6F, 0.2F, 0.8F, 0.45F};
        }
        return new float[]{0.7F, 0.7F, 0.7F, 0.4F};
    }
}
