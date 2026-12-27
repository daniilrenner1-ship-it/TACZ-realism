package com.taczrealism.feature;

import com.taczrealism.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

public class Resistance {
    /**
     * penetration: сколько силы тратит пуля на полный блок (-1 = насквозь нельзя).
     * durability: сколько урона нужно, чтобы сломать (-1 = не ломается).
     */
    public record Material(double penetration, double durability) {}

    private static Material m(double penetration, double durability) {
        return new Material(penetration, durability);
    }

    public static Material of(Level level, BlockPos pos, BlockState state) {
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0) return m(-1, -1);
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        for (String line : Config.BLOCK_OVERRIDES.get()) {
            Material custom = parse(line, id, state);
            if (custom != null) return custom;
        }
        String name = id.getPath();
        if (name.contains("reinforced_deepslate")) return m(-1, -1);
        if (name.contains("glass")) return name.contains("tinted") ? m(0.2, 3) : m(0.1, 1);
        if (state.is(BlockTags.LEAVES)) return m(0.05, 2);
        if (state.is(BlockTags.WOOL) || state.is(BlockTags.WOOL_CARPETS)) return m(0.3, 8);
        if (name.equals("hay_block")) return m(0.8, 12);
        if (name.contains("concrete_powder")) return m(2.0, 14);
        if (name.contains("concrete")) return m(1.8, 32);
        if (name.contains("copper")) return m(3.5, 40);
        if (name.contains("ice")) return m(0.8, 5);
        if (name.contains("glowstone") || name.contains("lantern")) return m(0.3, 2);
        if (name.contains("netherrack")) return m(1.4, 9);
        if (name.contains("deepslate")) return m(3.2, 48);
        if (name.contains("sandstone")) return m(2.0, 24);
        if (name.contains("brick") || name.contains("terracotta")) return m(2.2, 30);
        if (name.endsWith("_ore")) return m(3.0, 40);
        if (state.is(BlockTags.LOGS)) return m(1.5, 22);
        if (state.is(BlockTags.MINEABLE_WITH_AXE)) return m(0.8, 10);
        if (name.contains("snow")) return m(0.6, 4);
        if (name.contains("sand") || name.contains("gravel")) return m(2.2, 16);
        if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) return m(1.5, 13);
        if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            if (hardness >= 25) return m(-1, 120);
            return m(2.6, 36);
        }
        if (hardness >= 25) return m(-1, 120);
        return m(hardness, Math.max(1, hardness * 8));
    }

    private static Material parse(String line, ResourceLocation id, BlockState state) {
        int eq = line.indexOf('=');
        if (eq < 0) return null;
        String key = line.substring(0, eq).trim();
        if (key.startsWith("#")) {
            ResourceLocation tag = ResourceLocation.tryParse(key.substring(1));
            if (tag == null || !state.is(TagKey.create(Registries.BLOCK, tag))) return null;
        } else if (!key.equals(id.toString())) {
            return null;
        }
        String[] parts = line.substring(eq + 1).split(",");
        try {
            return m(Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim()));
        } catch (RuntimeException e) {
            return null;
        }
    }
}
