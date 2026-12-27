package com.taczrealism.client;

import com.taczrealism.Config;
import com.taczrealism.TaczRealism;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;


@Mod.EventBusSubscriber(modid = TaczRealism.ID, value = Dist.CLIENT)
public class ClientSounds {
    private static Ringing ringing;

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
            ringing = null;
            return;
        }
        if (mc.isPaused()) return;
        if (deaf()) {
            if (ringing == null || ringing.isStopped()) {
                mc.getSoundManager().stop(); // обрываем всё, что уже играет
                ringing = new Ringing();
                mc.getSoundManager().play(ringing);
            }
            return;
        }
        ringing = null;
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
