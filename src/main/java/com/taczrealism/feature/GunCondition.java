package com.taczrealism.feature;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.api.item.IGun;
import com.taczrealism.Config;
import com.taczrealism.TaczRealism;
import com.taczrealism.client.ClientFx;
import com.taczrealism.net.Net;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Перегрев и осечки: состояние хранится в NBT оружия */
@Mod.EventBusSubscriber(modid = TaczRealism.ID)
public class GunCondition {
    private static final Map<UUID, int[]> CLEARING = new HashMap<>(); // {тики, слот}

    public static boolean jammed(ItemStack gun) {
        return Config.MASTER.get() && Config.JAM.get() && gun.hasTag() && gun.getTag().getBoolean("TrJam");
    }

    public static double heat(ItemStack gun, long time) {
        if (!gun.hasTag()) return 0;
        CompoundTag tag = gun.getTag();
        double idle = (time - tag.getLong("TrHeatTime")) / 20.0 - Config.HEAT_DELAY.get();
        // клиент может отставать на несколько тиков; большая разница значит другой мир
        if (tag.getLong("TrHeatTime") - time > 200) return 0;
        return Math.max(0, tag.getDouble("TrHeat") - Math.max(0, idle) * Config.HEAT_COOL.get());
    }

    public static boolean overheated(ItemStack gun, long time) {
        return Config.MASTER.get() && Config.HEAT.get() && Config.HEAT_LOCK.get() && gun.hasTag()
                && gun.getTag().getBoolean("TrOver") && heat(gun, time) > Config.HEAT_RESUME.get();
    }

    @SubscribeEvent
    public static void onShoot(GunShootEvent e) {
        ItemStack gun = e.getGunItemStack();
        boolean jam = jammed(gun);
        if (!jam && !overheated(gun, e.getShooter().level().getGameTime())) return;
        e.setCanceled(true);
        if (e.getLogicalSide().isClient()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFx.click(jam));
        }
    }

    @SubscribeEvent
    public static void onFire(GunFireEvent e) {
        if (!e.getLogicalSide().isServer() || !Config.MASTER.get()) return;
        LivingEntity shooter = e.getShooter();
        ItemStack stack = e.getGunItemStack();
        IGun gun = IGun.getIGunOrNull(stack);
        if (gun == null) return;
        boolean creative = shooter instanceof Player p && p.isCreative();
        long time = shooter.level().getGameTime();
        CompoundTag tag = stack.getOrCreateTag();
        double heat = heat(stack, time);

        if (Config.HEAT.get() && (!creative || Config.HEAT_CREATIVE.get())) {
            double loudness = TimelessAPI.getCommonGunIndex(gun.getGunId(stack))
                    .map(i -> Caliber.of(i.getGunData().getAmmoId(), 6).loudness()).orElse(2.0);
            double add = Config.HEAT_PER_SHOT.get() * (1 + (loudness - 2) * Config.HEAT_CALIBER.get());
            if (Acoustics.suppressed(shooter)) add *= Config.HEAT_SUPPRESSOR.get();
            boolean over = tag.getBoolean("TrOver") && heat > Config.HEAT_RESUME.get();
            heat = Math.min(100, heat + Math.max(0, add));
            tag.putDouble("TrHeat", heat);
            tag.putLong("TrHeatTime", time);
            tag.putBoolean("TrOver", over || heat >= 100);
        }

        boolean canJam = Config.JAM.get() && (!creative || Config.JAM_CREATIVE.get())
                && (shooter instanceof Player || Config.JAM_MOBS.get());
        if (canJam) {
            int shots = tag.getInt("TrShots") + 1;
            double chance = Config.JAM_CHANCE.get() + Config.JAM_HOT_BONUS.get() * heat / 100;
            if (shots > Config.JAM_MIN_SHOTS.get() && shooter.getRandom().nextDouble() * 100 < chance) {
                tag.putBoolean("TrJam", true);
                shots = 0;
                play(shooter, Config.JAM_SOUND.get());
            }
            tag.putInt("TrShots", shots);
        }
    }

    @SubscribeEvent
    public static void onReload(GunReloadEvent e) {
        if (!jammed(e.getGunItemStack())) return;
        e.setCanceled(true);
        if (e.getLogicalSide().isServer() && Config.JAM_RELOAD_CLEARS.get()
                && e.getEntity() instanceof ServerPlayer player) {
            startClear(player);
        }
    }

    public static void startClear(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!jammed(stack) || CLEARING.containsKey(player.getUUID())) return;
        CLEARING.put(player.getUUID(), new int[]{Config.JAM_TICKS.get(), player.getInventory().selected});
        Net.sendAnimation(player);
        play(player, Config.JAM_CLEAR_SOUND.get());
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer player)) return;
        ItemStack stack = player.getMainHandItem();
        int[] clearing = CLEARING.get(player.getUUID());
        if (clearing != null) {
            if (player.getInventory().selected != clearing[1]) {
                CLEARING.remove(player.getUUID());
            } else if (--clearing[0] <= 0) {
                CLEARING.remove(player.getUUID());
                finishClear(player, stack);
            }
        }
        smoke(player, stack);
    }

    private static void finishClear(ServerPlayer player, ItemStack stack) {
        IGun gun = IGun.getIGunOrNull(stack);
        if (gun == null || !stack.hasTag()) return;
        stack.getTag().remove("TrJam");
        int ammo = gun.getCurrentAmmoCount(stack);
        if (Config.JAM_LOSE_ROUND.get() && !player.isCreative() && ammo > 0) {
            gun.setCurrentAmmoCount(stack, ammo - 1);
        }
        play(player, Config.JAM_CLEAR_SOUND.get());
    }

    private static void smoke(ServerPlayer player, ItemStack stack) {
        if (!Config.MASTER.get() || !Config.HEAT.get() || !Config.HEAT_SMOKE.get()) return;
        if (player.tickCount % Config.SMOKE_INTERVAL.get() != 0 || IGun.getIGunOrNull(stack) == null) return;
        ServerLevel level = player.serverLevel();
        double heat = heat(stack, level.getGameTime());
        if (heat <= 0 || heat < Config.HEAT_SMOKE_FROM.get()) return;
        Vec3 look = player.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 at = player.getEyePosition().add(look.scale(1.1)).add(right.scale(0.15)).add(0, -0.15, 0);
        level.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, Config.SMOKE_COUNT.get(), 0.02, 0.02, 0.02, 0.004);
    }

    private static void play(LivingEntity entity, String sound) {
        ResourceLocation id = ResourceLocation.tryParse(sound);
        if (id == null) return;
        entity.level().playSound(null, entity.blockPosition(), SoundEvent.createVariableRangeEvent(id),
                SoundSource.PLAYERS, Config.JAM_VOLUME.get().floatValue(), 1.3F);
    }
}
