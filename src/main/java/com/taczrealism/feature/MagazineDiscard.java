package com.taczrealism.feature;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.util.AttachmentDataUtils;
import com.taczrealism.Config;
import com.taczrealism.item.MagazineItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class MagazineDiscard {
    /** Есть ли у оружия съёмный магазин */
    public static boolean hasMagazine(ResourceLocation gunId) {
        if (Config.NO_DISCARD_GUNS.get().contains(gunId.toString())) return false;
        var index = TimelessAPI.getCommonGunIndex(gunId).orElse(null);
        if (index == null) return false;
        var data = index.getGunData();
        var reload = data.getReloadData();
        if (reload.isInfinite() || !"MAGAZINE".equals(reload.getType().name())) return false;
        String path = gunId.getPath();
        boolean auto = Config.MAG_AUTO.get() && !gunId.getNamespace().equals("tacz");
        if ("shotgun".equals(index.getType())) {
            return Config.MAG_SHOTGUNS.get().contains(gunId.toString())
                    || auto && (path.contains("saiga") || path.contains("vepr") || path.contains("aa12")
                    || path.contains("mag"));
        }
        if (auto) {
            String ammo = data.getAmmoId().getPath();
            if (path.contains("revolver")) return false;
            if (data.getExtendedMagAmmoAmount() == null && data.getAmmoAmount() <= 8
                    && (ammo.contains("357") || ammo.contains("500"))) return false;
        }
        return true;
    }

    public static void apply(ItemStack stack, LivingEntity shooter) {
        if (!Config.MASTER.get() || !Config.MAG_DISCARD.get() || shooter.level().isClientSide) return;
        if (!(shooter instanceof Player player) || (player.isCreative() && !Config.CREATIVE_DISCARD.get())) return;
        IGun gun = IGun.getIGunOrNull(stack);
        if (gun == null || gun.useInventoryAmmo(stack)) return;
        ResourceLocation gunId = gun.getGunId(stack);
        if (!hasMagazine(gunId)) return;
        var data = TimelessAPI.getCommonGunIndex(gunId).orElseThrow().getGunData();
        int count = gun.getCurrentAmmoCount(stack);
        // патрон в патроннике остаётся
        gun.setCurrentAmmoCount(stack, 0);
        if (!Config.MAG_DROP.get() || (count == 0 && !Config.MAG_DROP_EMPTY.get())) return;

        int capacity = AttachmentDataUtils.getAmmoCountWithAttachment(stack, data);
        int level = 0;
        int[] extended = data.getExtendedMagAmmoAmount();
        if (extended != null) {
            for (int i = 0; i < extended.length; i++) if (extended[i] == capacity) level = i + 1;
        }
        Vec3 look = player.getLookAngle();
        ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getEyeY() - 0.6, player.getZ(),
                MagazineItem.create(gunId, data.getAmmoId(), count, capacity, level));
        double force = Config.MAG_THROW.get();
        item.setDeltaMovement(look.x * force, 0.05, look.z * force);
        item.setPickUpDelay(Config.MAG_PICKUP_DELAY.get());
        item.lifespan = Config.MAG_LIFETIME.get() * 20;
        player.level().addFreshEntity(item);
        player.level().playSound(null, player.blockPosition(), SoundEvents.CHAIN_FALL, SoundSource.PLAYERS,
                Config.MAG_SOUND.get().floatValue(), 1.5F);
    }
}
