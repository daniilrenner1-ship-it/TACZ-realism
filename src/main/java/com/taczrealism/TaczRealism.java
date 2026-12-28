package com.taczrealism;

import com.taczrealism.client.ClientSetup;
import com.taczrealism.item.MagazineItem;
import com.taczrealism.net.Net;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final RegistryObject<MobEffect> DEAFNESS = EFFECTS.register("deafness", DeafnessEffect::new);
    public static final RegistryObject<SoundEvent> RINGING = SOUNDS.register("ringing",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ID, "ringing")));
    public static final RegistryObject<Item> MAGAZINE = ITEMS.register("magazine", MagazineItem::new);
    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("magazines", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.taczrealism"))
            .icon(() -> new ItemStack(Items.IRON_INGOT))
            .displayItems((params, out) -> MagazineItem.fillTab(out))
            .build());

    public TaczRealism() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        EFFECTS.register(bus);
        SOUNDS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC, "taczrealism-v2.toml");
        Net.register();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientSetup::init);
    }

    private static class DeafnessEffect extends MobEffect {
        DeafnessEffect() { super(MobEffectCategory.HARMFUL, 0x8A8A8A); }
    }
}
