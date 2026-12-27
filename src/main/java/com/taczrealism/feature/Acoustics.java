package com.taczrealism.feature;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.resource.modifier.custom.SilenceModifier;
import com.taczrealism.Config;
import com.taczrealism.TaczRealism;
import com.taczrealism.net.Net;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = TaczRealism.ID)
public class Acoustics {
    /** Оглушение накладывается с задержкой, чтобы выстрел успел прозвучать */
    private static final Map<UUID, int[]> PENDING = new HashMap<>(); // {задержка, длительность}
    private static final Map<UUID, Long> LAST_ECHO = new HashMap<>();

    @SubscribeEvent
    public static void onFire(GunFireEvent e) {
        if (!e.getLogicalSide().isServer()) return;
        LivingEntity shooter = e.getShooter();
        if (!(shooter.level() instanceof ServerLevel level)) return;
        IGun gun = IGun.getIGunOrNull(e.getGunItemStack());
        if (gun == null) return;
        var index = TimelessAPI.getCommonGunIndex(gun.getGunId(e.getGunItemStack())).orElse(null);
        if (index == null || !enclosed(level, shooter)) return;

        Caliber caliber = Caliber.of(index.getGunData().getAmmoId(), index.getBulletData().getDamageAmount());
        boolean suppressed = suppressed(shooter);
        double radius = Config.DEAF_RADIUS.get();

        // не больше одного эха в 3 тика от стрелка, иначе очередь забьёт звуковые каналы
        Long last = LAST_ECHO.get(shooter.getUUID());
        boolean playEcho = Config.ECHO.get() && (last == null || level.getGameTime() - last >= 3
                || level.getGameTime() < last);
        if (playEcho) LAST_ECHO.put(shooter.getUUID(), level.getGameTime());

        for (ServerPlayer player : level.players()) {
            double distance = player.distanceTo(shooter);
            if (distance > radius * 3) continue;
            if (playEcho) {
                double volume = Config.ECHO_VOLUME.get() * Math.min(1.5, 0.4 + caliber.loudness() / 5)
                        * (suppressed ? Config.SUPPRESSED_ECHO.get() : 1) * (1 - distance / (radius * 3));
                Net.sendEcho(player, (float) volume, (float) caliber.loudness());
            }
            if (!Config.DEAFNESS.get() || suppressed || distance > radius) continue;
            if (player.isCreative() || player.isSpectator()) continue;
            if (caliber.loudness() < Config.DEAF_MIN_LOUDNESS.get()) continue;
            double seconds = caliber.loudness() * Config.DEAF_SECONDS.get() * (1 - 0.5 * distance / radius);
            int ticks = (int) (Math.min(seconds, Config.DEAF_MAX_SECONDS.get()) * 20);
            int[] pending = PENDING.computeIfAbsent(player.getUUID(), id -> new int[]{6, 0});
            pending[1] = Math.max(pending[1], ticks);
        }
    }

    private static boolean suppressed(LivingEntity shooter) {
        AttachmentCacheProperty cache = IGunOperator.fromLivingEntity(shooter).getCacheProperty();
        if (cache == null) return false;
        Pair<Integer, Boolean> silence = cache.getCache(SilenceModifier.ID);
        return silence != null && Boolean.TRUE.equals(silence.right());
    }

    /** Пускаем лучи во все стороны: если почти все упираются в блоки, помещение замкнутое */
    private static boolean enclosed(ServerLevel level, LivingEntity shooter) {
        Vec3 eye = shooter.getEyePosition();
        int rays = 0, hits = 0;
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    if (x == 0 && y == 0 && z == 0) continue;
                    Vec3 end = eye.add(new Vec3(x, y, z).normalize().scale(Config.SCAN_DISTANCE.get()));
                    rays++;
                    if (level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                            shooter)).getType() == HitResult.Type.BLOCK) hits++;
                }
            }
        }
        return hits >= rays * Config.ENCLOSED_RATIO.get();
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer player)) return;
        int[] pending = PENDING.get(player.getUUID());
        if (pending == null || --pending[0] > 0) return;
        PENDING.remove(player.getUUID());
        if (!player.isCreative() && !player.isSpectator()) {
            player.addEffect(new MobEffectInstance(TaczRealism.DEAFNESS.get(), pending[1], 0, false, false, true));
        }
    }
}
