package com.taczrealism.feature;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.taczrealism.Config;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class MagazineDiscard {
    public static void apply(ItemStack stack, LivingEntity shooter) {
        if (!Config.MAG_DISCARD.get() || shooter.level().isClientSide) return;
        if (!(shooter instanceof Player player) || (player.isCreative() && !Config.CREATIVE_DISCARD.get())) return;
        IGun gun = IGun.getIGunOrNull(stack);
        if (gun == null || gun.useInventoryAmmo(stack)) return;
        if (Config.NO_DISCARD_GUNS.get().contains(gun.getGunId(stack).toString())) return;
        TimelessAPI.getCommonGunIndex(gun.getGunId(stack)).ifPresent(index -> {
            var reload = index.getGunData().getReloadData();
            if ("shotgun".equals(index.getType()) || reload.isInfinite()
                    || !"MAGAZINE".equals(reload.getType().name())) return;
            // патрон в патроннике остаётся, пропадает только магазин
            gun.setCurrentAmmoCount(stack, 0);
        });
    }
}
