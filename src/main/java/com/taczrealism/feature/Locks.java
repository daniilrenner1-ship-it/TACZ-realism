package com.taczrealism.feature;

import com.taczrealism.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class Locks {
    private static final Map<BlockPos, long[]> PELLETS = new HashMap<>(); // {тик, количество}

    public static void shot(ServerLevel level, BlockHitResult hit, Entity owner, boolean shotgun) {
        if (!Config.LOCKS.get() || (!shotgun && !Config.LOCKS_ALL_GUNS.get())) return;
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock) || state.getValue(DoorBlock.OPEN)) return;
        boolean wood = state.is(BlockTags.WOODEN_DOORS);
        if (wood && !Config.LOCKS_WOOD.get()) return;
        if (owner == null || owner.position().distanceTo(hit.getLocation()) > Config.LOCK_RANGE.get()) return;
        if (owner instanceof Player p && (!p.mayBuild() || !level.mayInteract(p, pos))) return;

        BlockPos lower = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        if (!Config.LOCKS_ANYWHERE.get()) {
            // ручка на стороне, противоположной петлям
            Direction facing = state.getValue(DoorBlock.FACING);
            Direction handle = state.getValue(DoorBlock.HINGE) == DoorHingeSide.LEFT
                    ? facing.getClockWise() : facing.getCounterClockWise();
            Vec3 rel = hit.getLocation().subtract(Vec3.atBottomCenterOf(lower));
            double side = rel.x * handle.getStepX() + rel.z * handle.getStepZ();
            double size = Config.LOCK_SIZE.get();
            if (side < 0.5 - size || Math.abs(rel.y - Config.LOCK_HEIGHT.get()) > size) return;
        }
        long now = level.getGameTime();
        PELLETS.values().removeIf(v -> Math.abs(now - v[0]) > 5);
        long[] count = PELLETS.computeIfAbsent(lower.immutable(), k -> new long[]{now, 0});
        if (++count[1] < Config.LOCK_PELLETS.get()) return;
        PELLETS.remove(lower);
        if (level.random.nextDouble() >= Config.LOCK_CHANCE.get()) return;

        Doors.forceOpen(level, lower, Config.LOCKS_DOUBLE.get());
        if (Config.LOCKS_SPARKS.get()) {
            Vec3 at = hit.getLocation();
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 20, 0.05, 0.05, 0.05, 0.5);
        }
        ResourceLocation id = ResourceLocation.tryParse(Config.LOCK_SOUND.get());
        if (id != null) {
            level.playSound(null, pos, SoundEvent.createVariableRangeEvent(id), SoundSource.BLOCKS,
                    Config.LOCK_VOLUME.get().floatValue(), 1.6F);
        }
    }
}
