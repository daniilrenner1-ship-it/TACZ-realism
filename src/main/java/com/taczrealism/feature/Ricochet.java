package com.taczrealism.feature;

import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.util.block.BlockRayTrace;
import com.taczrealism.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Отскок считается сразу: луч от поверхности, урон первому существу на пути */
public class Ricochet {
    public static void tryBounce(ServerLevel level, EntityKineticBullet bullet, BlockHitResult hit, Vec3 dir,
                                 boolean shotgun) {
        if (!Config.RICOCHET.get() || (shotgun && !Config.RICOCHET_SHOTGUN.get())) return;
        RandomSource random = level.random;
        for (int bounce = 0; bounce < Config.RICOCHET_BOUNCES.get(); bounce++) {
            BlockState state = level.getBlockState(hit.getBlockPos());
            Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
            double dot = dir.dot(normal);
            double angle = Math.toDegrees(Math.asin(Math.min(1, Math.abs(dot))));
            double chance = Config.MAT_RICOCHET[Materials.of(state)].get() * Config.RICOCHET_CHANCE.get();
            if (angle > Config.RICOCHET_ANGLE.get() || random.nextDouble() >= chance) return;

            double spread = Config.RICOCHET_SPREAD.get();
            Vec3 out = dir.subtract(normal.scale(2 * dot))
                    .add(random.nextGaussian() * spread, random.nextGaussian() * spread, random.nextGaussian() * spread)
                    .normalize();
            if (out.dot(normal) <= 0) return;
            Vec3 start = hit.getLocation().add(normal.scale(0.02));
            play(level, start);

            Vec3 end = start.add(out.scale(Config.RICOCHET_RANGE.get()));
            BlockHitResult next = BlockRayTrace.rayTraceBlocks(level,
                    new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, bullet));
            Vec3 stop = next.getType() == HitResult.Type.BLOCK ? next.getLocation() : end;

            LivingEntity target = firstEntity(level, bullet, start, stop);
            Vec3 tracerEnd = target != null ? target.getBoundingBox().getCenter() : stop;
            if (Config.RICOCHET_TRACER.get()) {
                double length = Math.min(start.distanceTo(tracerEnd), 12);
                for (double d = 0.5; d < length; d += 0.6) {
                    Vec3 p = start.add(out.scale(d));
                    level.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                }
            }
            if (target != null) {
                float damage = (float) (bullet.getDamage(start) * Config.RICOCHET_DAMAGE.get());
                target.hurt(level.damageSources().thrown(bullet, bullet.getOwner()), damage);
                return;
            }
            if (next.getType() != HitResult.Type.BLOCK) return;
            Materials.hit(level, level.getBlockState(next.getBlockPos()), next.getBlockPos(), next.getLocation());
            hit = next;
            dir = out;
        }
    }

    private static LivingEntity firstEntity(ServerLevel level, EntityKineticBullet bullet, Vec3 from, Vec3 to) {
        Entity owner = bullet.getOwner();
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entity e : level.getEntities(bullet, new AABB(from, to).inflate(0.5))) {
            if (!(e instanceof LivingEntity living) || !living.isAlive()) continue;
            if (living == owner && !Config.RICOCHET_SELF.get()) continue;
            if (living != owner && living instanceof Player && !Config.RICOCHET_PLAYERS.get()) continue;
            var point = living.getBoundingBox().inflate(0.1).clip(from, to);
            if (point.isPresent() && point.get().distanceToSqr(from) < bestDistance) {
                bestDistance = point.get().distanceToSqr(from);
                best = living;
            }
        }
        return best;
    }

    private static void play(ServerLevel level, Vec3 at) {
        ResourceLocation id = ResourceLocation.tryParse(Config.RICOCHET_SOUND.get());
        if (id == null) return;
        level.playSound(null, BlockPos.containing(at), SoundEvent.createVariableRangeEvent(id), SoundSource.BLOCKS,
                Config.RICOCHET_VOLUME.get().floatValue(),
                Config.RICOCHET_PITCH.get().floatValue() + level.random.nextFloat() * 0.15F);
    }
}
