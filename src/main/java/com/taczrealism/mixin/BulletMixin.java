package com.taczrealism.mixin;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.entity.EntityKineticBullet;
import com.taczrealism.Config;
import com.taczrealism.feature.Caliber;
import com.taczrealism.feature.Penetration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EntityKineticBullet.class, remap = false)
public abstract class BulletMixin {
    @Shadow private ResourceLocation ammoId;
    @Shadow private ResourceLocation gunId;
    @Shadow private boolean explosion;
    @Shadow private int pierce;
    @Shadow private Vec3 startPos;

    @Unique private final Penetration.State taczrealism$state = new Penetration.State();

    @Redirect(method = "onBulletTick", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lcom/tacz/guns/util/block/BlockRayTrace;rayTraceBlocks(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;"))
    private BlockHitResult taczrealism$penetrate(Level level, ClipContext context) {
        EntityKineticBullet self = (EntityKineticBullet) (Object) this;
        Caliber caliber = Caliber.of(ammoId, self.getDamage(context.getFrom()));
        boolean shotgun = TimelessAPI.getCommonGunIndex(gunId).map(i -> "shotgun".equals(i.getType())).orElse(false);
        return Penetration.trace(level, context, self, caliber, taczrealism$state, explosion, pierce, shotgun);
    }

    /** Ослабляем урон по целям, стоящим за пробитыми преградами */
    @Inject(method = "getDamage", at = @At("RETURN"), cancellable = true, remap = false)
    private void taczrealism$reduce(Vec3 hit, CallbackInfoReturnable<Float> cir) {
        if (startPos == null) return;
        float damage = cir.getReturnValueF();
        for (Vec3 hole : taczrealism$state.holes) {
            if (hit.distanceToSqr(startPos) > hole.distanceToSqr(startPos)) {
                damage *= Config.PEN_DAMAGE_KEPT.get().floatValue();
            }
        }
        cir.setReturnValue(damage);
    }
}
