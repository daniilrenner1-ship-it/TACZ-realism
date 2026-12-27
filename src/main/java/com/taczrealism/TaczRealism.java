package com.taczrealism;

import com.taczrealism.client.ClientSetup;
import com.taczrealism.net.Net;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(TaczRealism.ID)
public class TaczRealism {
    public static final String ID = "taczrealism";

    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ID);

    public static final RegistryObject<MobEffect> DEAFNESS = EFFECTS.register("deafness", DeafnessEffect::new);
    public static final RegistryObject<SoundEvent> ECHO = sound("echo");
    public static final RegistryObject<SoundEvent> RINGING = sound("ringing");

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ID, name)));
    }

    public TaczRealism() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        EFFECTS.register(bus);
        SOUNDS.register(bus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        Net.register();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientSetup::init);
    }

    private static class DeafnessEffect extends MobEffect {
        DeafnessEffect() { super(MobEffectCategory.HARMFUL, 0x8A8A8A); }
    }
}
