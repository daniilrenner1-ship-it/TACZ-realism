package com.taczrealism.feature;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.item.IGun;
import com.taczrealism.Config;
import com.taczrealism.TaczRealism;
import com.taczrealism.net.Net;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** Сообщает клиентам о выстрелах (гильза, вспышка) и взрывах */
@Mod.EventBusSubscriber(modid = TaczRealism.ID)
public class GunFx {
    public static final int NONE = -1, PISTOL = 0, RIFLE = 1, SHOTGUN = 2, HEAVY = 3;
    private static final List<String> NO_EJECT = List.of("rhino357", "taurus500", "taurus943", "db_long",
            "db_short", "m320", "rpg7", "springfield1873");

    @SubscribeEvent
    public static void onFire(GunFireEvent e) {
        if (!e.getLogicalSide().isServer() || !Config.MASTER.get()) return;
        LivingEntity shooter = e.getShooter();
        if (!(shooter.level() instanceof ServerLevel level)) return;
        IGun gun = IGun.getIGunOrNull(e.getGunItemStack());
        if (gun == null) return;
        var id = gun.getGunId(e.getGunItemStack());
        var index = TimelessAPI.getCommonGunIndex(id).orElse(null);
        if (index == null) return;

        int casing = NONE, delay = 0;
        if (!NO_EJECT.contains(id.getPath()) && !id.getPath().contains("revolver")) {
            var data = index.getGunData();
            String type = index.getType();
            double loudness = Caliber.of(data.getAmmoId(), 6).loudness();
            casing = "shotgun".equals(type) ? SHOTGUN : loudness >= 4 ? HEAVY : loudness >= 2.4 ? RIFLE : PISTOL;
            if ("MANUAL_ACTION".equals(data.getBolt().name())) delay = Config.CASING_BOLT_DELAY.get();
        }
        boolean suppressed = Acoustics.suppressed(shooter);
        for (ServerPlayer player : level.players()) {
            if (player.distanceTo(shooter) > 96) continue;
            Net.sendShot(player, shooter.getId(), casing, delay, suppressed);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Start e) {
        if (!Config.MASTER.get() || !(e.getLevel() instanceof ServerLevel level)) return;
        Vec3 at = e.getExplosion().getPosition();
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceTo(at) < 128) Net.sendExplosion(player, at);
        }
    }
}
