package com.taczrealism.feature;

import com.tacz.guns.api.event.common.GunMeleeEvent;
import com.taczrealism.Config;
import com.taczrealism.TaczRealism;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TaczRealism.ID)
public class Doors {
    @SubscribeEvent
    public static void onMelee(GunMeleeEvent e) {
        if (!Config.DOORS.get() || !e.getLogicalSide().isServer()) return;
        if (!(e.getShooter() instanceof ServerPlayer player) || player.isSpectator() || !player.mayBuild()) return;
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(3.0)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock door) || state.getValue(DoorBlock.OPEN)) return;
        if (!level.mayInteract(player, pos)) return;

        if (!state.is(BlockTags.WOODEN_DOORS)) {
            // трещины всегда на верхней половине
            BlockPos upper = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos : pos.above();
            if (!BlockDamage.add(level, upper, 1, Config.IRON_HITS.get(), Config.DOOR_CRACKS.get())) {
                level.playSound(null, pos, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.BLOCKS, 1.0F, 1.0F);
                return;
            }
        }
        door.setOpen(player, level, state, pos, true);
        level.playSound(null, pos, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.BLOCKS, 1.0F, 1.0F);
    }
}
