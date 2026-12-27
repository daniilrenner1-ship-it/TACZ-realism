package com.taczrealism.mixin;

import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.item.ModernKineticGunItem;
import com.taczrealism.feature.MagazineDiscard;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ModernKineticGunItem.class, remap = false)
public abstract class ReloadMixin {
    // к этому моменту TACZ уже выбрал тактическую или пустую перезарядку
    @Inject(method = "startReload", at = @At("RETURN"), remap = false)
    private void taczrealism$discard(ShooterDataHolder data, ItemStack gun, LivingEntity shooter,
                                     CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) MagazineDiscard.apply(gun, shooter);
    }
}
