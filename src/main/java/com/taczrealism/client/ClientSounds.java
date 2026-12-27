package com.taczrealism.client;

import com.taczrealism.Config;
import com.taczrealism.TaczRealism;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@Mod.EventBusSubscriber(modid = TaczRealism.ID, value = Dist.CLIENT)
public class ClientSounds {
    private static class Delayed {
        int ticks;
        final float volume, pitch;

        Delayed(int ticks, float volume, float pitch) {
            this.ticks = ticks;
            this.volume = volume;
            this.pitch = pitch;
        }
    }

    private static final List<Delayed> QUEUE = new ArrayList<>();
    private static Ringing ringing;

    public static void echo(float volume, float loudness) {
        float pitch = Math.max(0.6F, 1.25F - loudness * 0.1F);
        for (int i = 0; i < 4; i++) {
            if (QUEUE.size() > 40) return;
            QUEUE.add(new Delayed(2 + i * 5, volume * (float) Math.pow(0.6, i), pitch - i * 0.05F));
        }
    }

    private static boolean deaf() {
        var player = Minecraft.getInstance().player;
        return player != null && player.hasEffect(TaczRealism.DEAFNESS.get());
    }

    @SubscribeEvent
    public static void mute(PlaySoundEvent e) {
        SoundInstance sound = e.getSound();
        if (sound != null && deaf() && !sound.getLocation().equals(TaczRealism.RINGING.get().getLocation())) {
            e.setSound(null);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            QUEUE.clear();
            ringing = null;
            return;
        }
        if (mc.isPaused()) return;
        if (deaf()) {
            QUEUE.clear();
            if (ringing == null || ringing.isStopped()) {
                mc.getSoundManager().stop(); // обрываем всё, что уже играет
                ringing = new Ringing();
                mc.getSoundManager().play(ringing);
            }
            return;
        }
        ringing = null;
        for (Iterator<Delayed> it = QUEUE.iterator(); it.hasNext(); ) {
            Delayed d = it.next();
            if (--d.ticks > 0) continue;
            it.remove();
            mc.getSoundManager().play(new SimpleSoundInstance(TaczRealism.ECHO.get().getLocation(),
                    SoundSource.PLAYERS, d.volume, d.pitch, RandomSource.create(), false, 0,
                    SoundInstance.Attenuation.NONE, 0, 0, 0, true));
        }
    }

    private static class Ringing extends AbstractTickableSoundInstance {
        Ringing() {
            super(TaczRealism.RINGING.get(), SoundSource.PLAYERS, RandomSource.create());
            this.looping = true;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
            this.volume = Math.max(0.01F, Config.RING_VOLUME.get().floatValue());
        }

        @Override
        public void tick() {
            var player = Minecraft.getInstance().player;
            MobEffectInstance effect = player == null ? null : player.getEffect(TaczRealism.DEAFNESS.get());
            if (effect == null) {
                stop();
                return;
            }
            // последние 3 секунды звон затихает
            float fade = Math.min(1.0F, effect.getDuration() / 60.0F);
            this.volume = Math.max(0.01F, Config.RING_VOLUME.get().floatValue() * fade);
        }
    }
}
