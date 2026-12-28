package com.taczrealism.feature;

import com.taczrealism.Config;
import com.taczrealism.TaczRealism;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Накопленный урон по блокам (пули и приклад), трещины и их плавное заживление */
@Mod.EventBusSubscriber(modid = TaczRealism.ID)
public class BlockDamage {
    private static class Damage {
        Block block;
        double amount, needed;
        long lastHit;
        boolean cracks;
        List<BlockPos> shown;
    }

    private static final Map<ServerLevel, Map<BlockPos, Damage>> ALL = new HashMap<>();

    private static int crackId(BlockPos pos) {
        return -1 - (pos.hashCode() & 0x3FFFFFFF);
    }

    private static void show(ServerLevel level, Damage d) {
        if (!d.cracks) return;
        int stage = Math.max(0, Math.min(9, (int) (d.amount / d.needed * 10)));
        for (BlockPos p : d.shown) level.destroyBlockProgress(crackId(p), p, stage);
    }

    private static void hide(ServerLevel level, Damage d) {
        for (BlockPos p : d.shown) level.destroyBlockProgress(crackId(p), p, -1);
    }

    /** Возвращает true, когда накопилось needed урона */
    public static boolean add(ServerLevel level, BlockPos key, double amount, double needed, boolean cracks,
                              List<BlockPos> shown) {
        Block block = level.getBlockState(key).getBlock();
        Damage d = ALL.computeIfAbsent(level, l -> new HashMap<>()).computeIfAbsent(key.immutable(), p -> new Damage());
        if (d.block != block) {
            d.block = block;
            d.amount = 0;
        }
        d.needed = needed;
        d.cracks = cracks;
        d.shown = shown;
        d.amount += amount;
        d.lastHit = level.getGameTime();
        if (d.amount >= needed - 1.0E-6) {
            clear(level, key);
            return true;
        }
        show(level, d);
        return false;
    }

    public static void clear(ServerLevel level, BlockPos key) {
        Map<BlockPos, Damage> map = ALL.get(level);
        Damage d = map == null ? null : map.remove(key);
        if (d != null) hide(level, d);
    }

    public static void bulletHit(ServerLevel level, BlockPos pos, double power, Entity owner) {
        if (!Config.MASTER.get() || !Config.DESTRUCTION.get() || !Config.BLOCK_DAMAGE.get() || power <= 0) return;
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        double durability = Resistance.of(level, pos, state).durability();
        if (durability < 0) return;
        if (state.hasBlockEntity() && !Config.BREAK_CONTAINERS.get()) return;
        if (owner instanceof ServerPlayer p && (!p.mayBuild() || !level.mayInteract(p, pos))) return;
        double needed = Math.max(0.5, durability * Config.DURABILITY.get());
        if (!add(level, pos, power, needed, true, List.of(pos.immutable()))) return;
        // уважаем приваты и защиту территорий
        if (owner instanceof ServerPlayer p
                && MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, p))) return;
        level.destroyBlock(pos, Config.BLOCK_DROPS.get(), owner);
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel level)) return;
        Map<BlockPos, Damage> map = ALL.get(level);
        if (map == null || map.isEmpty()) return;
        long time = level.getGameTime();
        long delay = Config.HEAL_DELAY.get() * 20L;
        int step = Config.HEAL_STEP.get();
        map.entrySet().removeIf(en -> {
            Damage d = en.getValue();
            if (level.getBlockState(en.getKey()).getBlock() != d.block) {
                hide(level, d);
                return true;
            }
            if (time - d.lastHit < delay) {
                if (time % 100 == 0) show(level, d); // клиент сам забывает трещины, обновляем
                return false;
            }
            if (time % step != 0) return false;
            // по одной стадии назад
            d.amount -= d.needed / 10;
            if (d.amount <= 0) {
                hide(level, d);
                return true;
            }
            show(level, d);
            return false;
        });
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload e) {
        ALL.remove(e.getLevel());
    }
}
