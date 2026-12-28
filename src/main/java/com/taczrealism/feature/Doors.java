package com.taczrealism.feature;

import com.tacz.guns.api.event.common.GunMeleeEvent;
import com.taczrealism.Config;
import com.taczrealism.TaczRealism;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = TaczRealism.ID)
public class Doors {
    @SubscribeEvent
    public static void onMelee(GunMeleeEvent e) {
        if (!Config.MASTER.get() || !Config.DOORS.get() || !e.getLogicalSide().isServer()) return;
        if (!(e.getShooter() instanceof ServerPlayer player) || player.isSpectator() || !player.mayBuild()) return;
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye,
                eye.add(player.getLookAngle().scale(Config.REACH.get())),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!level.mayInteract(player, pos)) return;

        List<BlockPos> targets = new ArrayList<>(); // что переключать
        List<BlockPos> cracks = new ArrayList<>();  // где рисовать трещины
        targets.add(pos);
        boolean wood, door = state.getBlock() instanceof DoorBlock;
        boolean twin = false;

        if (door) {
            wood = state.is(BlockTags.WOODEN_DOORS);
            // трещины всегда на верхней половине
            cracks.add(upper(state, pos));
            BlockPos other = partner(level, pos, state);
            if (other != null) {
                twin = true;
                targets.add(other);
                cracks.add(upper(level.getBlockState(other), other));
            }
        } else if (state.getBlock() instanceof TrapDoorBlock && Config.TRAPDOORS.get()) {
            wood = state.is(BlockTags.WOODEN_TRAPDOORS);
            cracks.add(pos);
        } else if (state.getBlock() instanceof FenceGateBlock && Config.GATES.get()) {
            wood = true;
            cracks.add(pos);
        } else {
            return;
        }

        boolean open = state.getValue(BlockStateProperties.OPEN);
        if (open && !Config.CLOSE_DOORS.get()) return;

        int hits;
        if (wood) hits = twin ? Config.WOOD_DOUBLE_HITS.get() : Config.WOOD_HITS.get();
        else if (door) hits = twin ? Config.IRON_DOUBLE_HITS.get() : Config.IRON_HITS.get();
        else hits = Config.IRON_TRAPDOOR_HITS.get();
        if (open && (wood || !Config.CLOSE_NEEDS_HITS.get())) hits = 1;

        // общий счётчик для обеих створок
        BlockPos key = cracks.get(0);
        for (BlockPos p : cracks) if (p.asLong() < key.asLong()) key = p;

        if (hits > 1) {
            if (!BlockDamage.add(level, key, 1, hits, Config.DOOR_CRACKS.get(), cracks)) {
                if (wood) level.playSound(null, pos, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.BLOCKS, 1F, 1F);
                else play(level, pos, Config.SOUND_IRON_HIT.get());
                return;
            }
        } else {
            BlockDamage.clear(level, key);
        }

        for (BlockPos p : targets) {
            BlockState s = level.getBlockState(p);
            if (!s.hasProperty(BlockStateProperties.OPEN) || s.getValue(BlockStateProperties.OPEN) != open) continue;
            // калитка открывается от игрока
            if (s.getBlock() instanceof FenceGateBlock && !open
                    && s.getValue(FenceGateBlock.FACING) == player.getDirection().getOpposite()) {
                s = s.setValue(FenceGateBlock.FACING, player.getDirection());
            }
            level.setBlock(p, s.setValue(BlockStateProperties.OPEN, !open), 10);
        }
        play(level, pos, open
                ? (wood ? Config.SOUND_WOOD_CLOSE.get() : Config.SOUND_IRON_CLOSE.get())
                : (wood ? Config.SOUND_WOOD_OPEN.get() : Config.SOUND_IRON_OPEN.get()));
    }

    /** Открывает дверь выстрелом по замку */
    public static void forceOpen(ServerLevel level, BlockPos lower, boolean both) {
        BlockState state = level.getBlockState(lower);
        if (!(state.getBlock() instanceof DoorBlock)) return;
        BlockPos other = both ? partner(level, lower, state) : null;
        boolean wood = state.is(BlockTags.WOODEN_DOORS);
        BlockDamage.clear(level, lower.above());
        level.setBlock(lower, state.setValue(BlockStateProperties.OPEN, true), 10);
        if (other != null) {
            BlockDamage.clear(level, other.above());
            level.setBlock(other, level.getBlockState(other).setValue(BlockStateProperties.OPEN, true), 10);
        }
        play(level, lower, wood ? Config.SOUND_WOOD_OPEN.get() : Config.SOUND_IRON_OPEN.get());
    }

    private static BlockPos upper(BlockState door, BlockPos pos) {
        return door.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos : pos.above();
    }

    /** Вторая створка двойной двери: тот же тип и направление, петля с другой стороны */
    private static BlockPos partner(ServerLevel level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(DoorBlock.FACING);
        DoorHingeSide hinge = state.getValue(DoorBlock.HINGE);
        BlockPos other = pos.relative(hinge == DoorHingeSide.LEFT ? facing.getClockWise() : facing.getCounterClockWise());
        BlockState s = level.getBlockState(other);
        boolean match = s.getBlock() instanceof DoorBlock
                && s.is(BlockTags.WOODEN_DOORS) == state.is(BlockTags.WOODEN_DOORS)
                && s.getValue(DoorBlock.FACING) == facing
                && s.getValue(DoorBlock.HINGE) != hinge
                && s.getValue(DoorBlock.HALF) == state.getValue(DoorBlock.HALF);
        return match ? other : null;
    }

    private static void play(ServerLevel level, BlockPos pos, String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null) return;
        level.playSound(null, pos, SoundEvent.createVariableRangeEvent(location), SoundSource.BLOCKS, 1F, 1F);
    }
}
