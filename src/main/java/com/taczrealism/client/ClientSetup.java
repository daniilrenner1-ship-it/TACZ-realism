package com.taczrealism.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.taczrealism.net.Net;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.lwjgl.glfw.GLFW;

public class ClientSetup {
    private static final KeyMapping SETTINGS = new KeyMapping("key.taczrealism.settings",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_BRACKET, "key.categories.taczrealism");

    public static final KeyMapping CLEAR = new KeyMapping("key.taczrealism.clear",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.taczrealism");

    public static void init() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new ConfigScreen(parent)));
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener((RegisterKeyMappingsEvent e) -> {
                    e.register(SETTINGS);
                    e.register(CLEAR);
                });
        // открытие по клавише
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            while (CLEAR.consumeClick()) {
                if (mc.screen == null && mc.player != null) Net.sendClear();
            }
            while (SETTINGS.consumeClick()) {
                if (mc.screen == null) mc.setScreen(new ConfigScreen(null));
            }
        });
        // кнопка в меню паузы
        MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Init.Post e) -> {
            if (!(e.getScreen() instanceof PauseScreen screen)) return;
            e.addListener(Button.builder(Component.literal("TaCZ Realism"),
                            b -> Minecraft.getInstance().setScreen(new ConfigScreen(screen)))
                    .bounds(5, 5, 100, 20).build());
        });
    }
}
