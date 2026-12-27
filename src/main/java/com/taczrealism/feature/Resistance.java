package com.taczrealism.feature;

import com.taczrealism.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

public class Resistance {
    /** -1 означает, что блок нельзя пробить и сломать */
    public static double of(Level level, BlockPos pos, BlockState state) {
        String prefix = ForgeRegistries.BLOCKS.getKey(state.getBlock()) + "=";
        for (String line : Config.BLOCK_RESISTANCE.get()) {
            if (line.startsWith(prefix)) {
                try {
                    return Double.parseDouble(line.substring(prefix.length()).trim());
                } catch (NumberFormatException ignored) {
                }
            }
        }
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0 || hardness >= 50) return -1;
        if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) return hardness * 2.0;
        if (state.is(BlockTags.MINEABLE_WITH_AXE)) return hardness * 0.6;
        if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) return hardness * 3.0;
        return hardness;
    }
}
