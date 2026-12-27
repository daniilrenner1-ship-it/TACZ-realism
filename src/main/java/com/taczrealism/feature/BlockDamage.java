package com.taczrealism.feature;

import com.taczrealism.Config;
import com.taczrealism.TaczRealism;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** Накопленный урон по блокам (пули и приклад) и трещины */
@Mod.EventBusSubscriber(modid = TaczRealism.ID)
public class BlockDamage {
    private static class Damage {
        BlockState state;
        double amount;
        long lastHit;
    }

    private static final Map<ServerLevel, Map<BlockPos, Damage>> ALL = new HashMap<>();

    private static int crackId(BlockPos pos) {
        return -1 - (pos.hashCode() & 0x3FFFFFFF);
    }

    /** Возвращает true, когда накопилось needed урона */
    public static boolean add(ServerLevel level, BlockPos pos, double amount, double needed, boolean showCracks) {
        BlockState state = level.getBlockState(pos);
        Damage d = ALL.computeIfAbsent(level, l -> new HashMap<>()).computeIfAbsent(pos.immutable(), p -> new Damage());
        if (d.state == null || d.state.getBlock() != state.getBlock()) {
            d.state = state;
            d.amount = 0;
        }
        d.amount += amount;
        d.lastHit = level.getGameTime();
        if (d.amount >= needed - 1.0E-6) {
            clear(level, pos);
            return true;
        }
        if (showCracks) level.destroyBlockProgress(crackId(pos), pos, Math.min(9, (int) (d.amount / needed * 10)));
        return false;
    }

    public static void clear(ServerLevel level, BlockPos pos) {
        Map<BlockPos, Damage> map = ALL.get(level);
        if (map != null) map.remove(pos);
        level.destroyBlockProgress(crackId(pos), pos, -1);
    }

    public static void bulletHit(ServerLevel level, BlockPos pos, double power, Entity owner) {
        if (!Config.BLOCK_DAMAGE.get() || power <= 0) return;
        BlockState state = level.getBlockState(pos);
        double resistance = Resistance.of(level, pos, state);
        if (state.isAir() || resistance < 0) return;
        if (state.hasBlockEntity() && !Config.BREAK_CONTAINERS.get()) return;
        if (owner instanceof ServerPlayer p && (!p.mayBuild() || !level.mayInteract(p, pos))) return;
        double needed = Math.max(0.2, resistance) * Config.DURABILITY.get();
        if (!add(level, pos, power, needed, true)) return;
        // уважаем приваты и защиту территорий
        if (owner instanceof ServerPlayer p
                && MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, p))) return;
        level.destroyBlock(pos, Config.BLOCK_DROPS.get(), owner);
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level)) return;
        Map<BlockPos, Damage> map = ALL.get(level);
        if (map == null || level.getGameTime() % 20 != 0) return;
        long limit = Config.BLOCK_RESET_SECONDS.get() * 20L;
        map.entrySet().removeIf(en -> {
            boolean old = level.getGameTime() - en.getValue().lastHit > limit;
            if (old) level.destroyBlockProgress(crackId(en.getKey()), en.getKey(), -1);
            return old;
        });
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload e) {
        ALL.remove(e.getLevel());
    }
}
