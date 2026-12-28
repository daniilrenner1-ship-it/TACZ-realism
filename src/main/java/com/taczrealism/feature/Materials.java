package com.taczrealism.feature;

import com.taczrealism.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public class Materials {
    // порядок совпадает с Config.MATERIAL_KEYS
    public static final int METAL = 0, WOOD = 1, CONCRETE = 2, STONE = 3, GLASS = 4, DIRT = 5, SAND = 6,
            FOLIAGE = 7, CLOTH = 8, OTHER = 9;

    public static int of(BlockState state) {
        String name = ForgeRegistries.BLOCKS.getKey(state.getBlock()).getPath();
        SoundType sound = state.getSoundType();
        if (name.contains("glass") || sound == SoundType.GLASS) return GLASS;
        if (sound == SoundType.METAL || sound == SoundType.ANVIL || sound == SoundType.COPPER
                || sound == SoundType.CHAIN || sound == SoundType.NETHERITE_BLOCK || name.contains("iron")
                || name.contains("gold_block") || name.contains("steel")) return METAL;
        if (name.contains("concrete_powder")) return SAND;
        if (name.contains("concrete")) return CONCRETE;
        if (state.is(BlockTags.WOOL) || state.is(BlockTags.WOOL_CARPETS)) return CLOTH;
        if (state.is(BlockTags.LEAVES) || sound == SoundType.GRASS && !name.endsWith("grass_block")) return FOLIAGE;
        if (state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS) || state.is(BlockTags.MINEABLE_WITH_AXE)) return WOOD;
        if (name.contains("sand") && !name.contains("sandstone") || name.contains("gravel")) return SAND;
        if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) return DIRT;
        if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) return STONE;
        return OTHER;
    }

    public static void hit(ServerLevel level, BlockState state, BlockPos pos, Vec3 at) {
        int m = of(state);
        if (!Config.MATERIALS.get() || !Config.MAT_ON[m].get()) return;
        int n = Config.MAT_COUNT[m].get();
        ParticleOptions debris = new BlockParticleOption(ParticleTypes.BLOCK, state);
        SoundEvent sound = state.getSoundType().getHitSound();
        float pitch = 0.9F;
        if (n > 0) spawn(level, debris, at, n, 0.05);
        switch (m) {
            case METAL -> {
                spawn(level, ParticleTypes.CRIT, at, n, 0.35);
                spawn(level, ParticleTypes.ELECTRIC_SPARK, at, n, 0.4);
                sound = SoundEvents.CHAIN_HIT;
                pitch = 1.6F;
            }
            case WOOD -> spawn(level, new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.STICK)), at, n, 0.12);
            case CONCRETE -> {
                spawn(level, ParticleTypes.POOF, at, n / 2, 0.03);
                spawn(level, ParticleTypes.WHITE_ASH, at, n * 4, 0.02);
            }
            case STONE -> {
                spawn(level, ParticleTypes.SMOKE, at, n / 2, 0.02);
                spawn(level, ParticleTypes.CRIT, at, n / 4, 0.2);
            }
            case GLASS -> {
                spawn(level, debris, at, n * 2, 0.15);
                sound = SoundEvents.GLASS_BREAK;
                pitch = 1.3F;
            }
            case DIRT, SAND -> spawn(level, ParticleTypes.POOF, at, n / 2, 0.04);
            default -> { }
        }
        float volume = (float) (Config.MAT_SOUND[m].get() * Config.MATERIAL_VOLUME.get());
        if (volume > 0) level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch);
    }

    private static void spawn(ServerLevel level, ParticleOptions type, Vec3 at, int count, double speed) {
        if (count <= 0) return;
        level.sendParticles(type, at.x, at.y, at.z, count, 0.05, 0.05, 0.05,
                speed * Config.PARTICLE_SPREAD.get());
    }
}
