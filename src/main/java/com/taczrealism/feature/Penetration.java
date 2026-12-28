package com.taczrealism.feature;

import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.util.block.BlockRayTrace;
import com.taczrealism.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class Penetration {
    /** Состояние одной пули между тиками */
    public static class State {
        public double used;
        public final java.util.List<Vec3> holes = new java.util.ArrayList<>();
        /** Уже пробитые блоки: если тик кончился внутри стены, второй раз за неё не платим */
        public final java.util.Set<BlockPos> passed = new java.util.HashSet<>();
    }

    public static BlockHitResult trace(Level level, ClipContext context, Projectile bullet, Caliber caliber,
                                       State state, boolean explosive, int entityPierce,
                                       boolean shotgun) {
        BlockHitResult hit = BlockRayTrace.rayTraceBlocks(level, context);
        if (explosive || !Config.MASTER.get() || !(level instanceof ServerLevel server)) return hit;

        Vec3 from = context.getFrom();
        Vec3 to = context.getTo();
        Vec3 dir = to.subtract(from).normalize();
        double total = caliber.penetration() * Config.PEN_POWER.get();

        // ограничение цикла на случай странных форм блоков
        for (int i = 0; i < 40 && hit.getType() == HitResult.Type.BLOCK; i++) {
            BlockPos pos = hit.getBlockPos();
            boolean again = state.passed.contains(pos);
            // если раньше стены стоит существо и пуля в нём застрянет, стену не трогаем
            if (!again && entityPierce <= 1 && entityBefore(server, bullet, from, hit.getLocation())) return hit;

            BlockState block = server.getBlockState(pos);
            List<AABB> boxes = block.getCollisionShape(server, pos).toAabbs().stream().map(a -> a.move(pos)).toList();
            double thickness = 0;
            Vec3 exit = hit.getLocation().add(dir.scale(0.01));
            while (thickness < 2.0 && contains(boxes, exit)) {
                exit = exit.add(dir.scale(0.0625));
                thickness += 0.0625;
            }

            if (!again) {
                double resistance = Resistance.of(server, pos, block).penetration();
                // выстрел под углом не должен сильно удорожать стену
                double cost = resistance * Math.max(0.25, Math.min(1.0, thickness));
                boolean through = Config.DESTRUCTION.get() && Config.PENETRATION.get() && resistance >= 0
                        && state.holes.size() < Config.PEN_MAX_BLOCKS.get()
                        && total - state.used >= cost;

                BlockDamage.bulletHit(server, pos, Math.max(0, total - state.used), bullet.getOwner());
                Materials.hit(server, block, pos, hit.getLocation());
                // замок выбивается, даже если дробь прошла дверь насквозь
                Locks.shot(server, hit, bullet.getOwner(), shotgun);
                if (!through) {
                    Ricochet.tryBounce(server, (EntityKineticBullet) bullet, hit, dir, shotgun);
                    return hit;
                }

                state.used += cost;
                state.passed.add(pos.immutable());
                state.holes.add(hit.getLocation());
                block.onProjectileHit(server, block, hit, bullet);
                if (Config.EXIT_EFFECTS.get()) Materials.hit(server, block, pos, exit);
            }

            from = exit;
            if (from.distanceToSqr(context.getFrom()) >= to.distanceToSqr(context.getFrom())) {
                return BlockHitResult.miss(to, hit.getDirection(), BlockPos.containing(to));
            }
            hit = BlockRayTrace.rayTraceBlocks(server,
                    new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, bullet));
        }
        return hit;
    }

    private static boolean contains(List<AABB> boxes, Vec3 point) {
        for (AABB box : boxes) if (box.contains(point)) return true;
        return false;
    }

    private static boolean entityBefore(ServerLevel level, Entity bullet, Vec3 from, Vec3 to) {
        Entity owner = ((Projectile) bullet).getOwner();
        return !level.getEntities(bullet, new AABB(from, to).inflate(0.5),
                e -> e != owner && e instanceof LivingEntity && e.isAlive()
                        && e.getBoundingBox().clip(from, to).isPresent()).isEmpty();
    }
}
