package com.taczrealism.feature;

import com.tacz.guns.util.block.BlockRayTrace;
import com.taczrealism.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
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
    }

    public static BlockHitResult trace(Level level, ClipContext context, Projectile bullet, Caliber caliber,
                                       State state, boolean explosive, int entityPierce) {
        BlockHitResult hit = BlockRayTrace.rayTraceBlocks(level, context);
        if (explosive || !(level instanceof ServerLevel server)) return hit;

        Vec3 from = context.getFrom();
        Vec3 to = context.getTo();
        Vec3 dir = to.subtract(from).normalize();
        double total = caliber.penetration() * Config.PEN_POWER.get();

        // ограничение цикла на случай странных форм блоков
        for (int i = 0; i < 40 && hit.getType() == HitResult.Type.BLOCK; i++) {
            // если раньше стены стоит существо и пуля в нём застрянет, стену не трогаем
            if (entityPierce <= 1 && entityBefore(server, bullet, from, hit.getLocation())) return hit;

            BlockPos pos = hit.getBlockPos();
            BlockState block = server.getBlockState(pos);
            double resistance = Resistance.of(server, pos, block);
            List<AABB> boxes = block.getCollisionShape(server, pos).toAabbs().stream().map(a -> a.move(pos)).toList();

            double thickness = 0;
            Vec3 exit = hit.getLocation().add(dir.scale(0.01));
            while (thickness < 2.0 && contains(boxes, exit)) {
                exit = exit.add(dir.scale(0.0625));
                thickness += 0.0625;
            }
            double cost = resistance * Math.max(0.25, thickness);
            boolean through = Config.PENETRATION.get() && resistance >= 0
                    && state.holes.size() < Config.PEN_MAX_BLOCKS.get()
                    && total - state.used >= cost;

            BlockDamage.bulletHit(server, pos, Math.max(0, total - state.used), bullet.getOwner());
            if (!through) return hit;

            state.used += cost;
            state.holes.add(hit.getLocation());
            block.onProjectileHit(server, block, hit, bullet);
            effects(server, block, pos, hit.getLocation());
            effects(server, block, pos, exit);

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

    private static void effects(ServerLevel level, BlockState state, BlockPos pos, Vec3 at) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 6, 0.05, 0.05, 0.05, 0.05);
        level.playSound(null, pos, state.getSoundType().getHitSound(), SoundSource.BLOCKS, 1.0F, 0.9F);
    }
}
