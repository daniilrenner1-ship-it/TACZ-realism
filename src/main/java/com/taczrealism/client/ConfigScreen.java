package com.taczrealism.client;

import com.taczrealism.Config;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.common.ForgeConfigSpec;

/** Меню с вкладками: переключатели, ползунки и выбор звуков */
public class ConfigScreen extends Screen {
    private final Screen parent;
    private int category;

    public ConfigScreen(Screen parent) {
        super(Component.literal("TaCZ Realism"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int tabs = Config.CATEGORIES.length;
        int tabWidth = Math.min(80, (width - 10) / tabs);
        for (int i = 0; i < tabs; i++) {
            int index = i;
            Button tab = Button.builder(Component.literal(Config.CATEGORIES[i]), b -> {
                category = index;
                rebuildWidgets();
            }).bounds(width / 2 - tabWidth * tabs / 2 + i * tabWidth, 22, tabWidth, 20).build();
            tab.active = i != category;
            addRenderableWidget(tab);
        }
        boolean sounds = Config.CATEGORIES[category].equals("Звуки дверей");
        int columns = sounds ? 1 : 2;
        int w = sounds ? Math.min(360, width - 20) : Math.min(200, (width - 20) / 2);
        int i = 0;
        for (Config.Entry entry : Config.ENTRIES) {
            if (entry.category() != category) continue;
            int x = width / 2 - (w * columns + 4) / 2 + (i % columns) * (w + 4);
            int y = 50 + (i / columns) * 22;
            addRenderableWidget(widget(entry, x, y, w));
            i++;
        }
        addRenderableWidget(Button.builder(Component.literal("Сбросить вкладку"), b -> {
            for (Config.Entry entry : Config.ENTRIES) if (entry.category() == category) reset(entry);
            rebuildWidgets();
        }).bounds(width / 2 - 154, height - 26, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
                .bounds(width / 2 + 4, height - 26, 150, 20).build());
    }

    @SuppressWarnings("unchecked")
    private static void reset(Config.Entry entry) {
        ((ForgeConfigSpec.ConfigValue<Object>) entry.value()).set(entry.def());
    }

    @SuppressWarnings("unchecked")
    private AbstractWidget widget(Config.Entry entry, int x, int y, int w) {
        if (entry.value() instanceof ForgeConfigSpec.BooleanValue value) {
            return Button.builder(toggle(entry, value.get()), b -> {
                value.set(!value.get());
                b.setMessage(toggle(entry, value.get()));
            }).bounds(x, y, w, 20).build();
        }
        if (entry.def() instanceof String) {
            var value = (ForgeConfigSpec.ConfigValue<String>) entry.value();
            return Button.builder(soundLabel(entry, value.get()), b -> {
                int size = Config.SOUND_PRESETS.size();
                int next = Math.floorMod(Config.SOUND_PRESETS.indexOf(value.get()) + (hasShiftDown() ? -1 : 1), size);
                value.set(Config.SOUND_PRESETS.get(next));
                b.setMessage(soundLabel(entry, value.get()));
                // сразу проигрываем выбранный звук
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(
                        SoundEvent.createVariableRangeEvent(new ResourceLocation(value.get())), 1.0F));
            }).bounds(x, y, w, 20).build();
        }
        return new Slider(entry, x, y, w);
    }

    private static Component toggle(Config.Entry entry, boolean on) {
        return Component.literal(entry.name() + ": " + (on ? "ВКЛ" : "ВЫКЛ"));
    }

    private static Component soundLabel(Config.Entry entry, String id) {
        return Component.literal(entry.name() + ": " + id.replace("minecraft:", ""));
    }

    private static class Slider extends AbstractSliderButton {
        private final Config.Entry entry;

        Slider(Config.Entry entry, int x, int y, int w) {
            super(x, y, w, 20, Component.empty(), position(entry));
            this.entry = entry;
            updateMessage();
        }

        private static double position(Config.Entry entry) {
            double current = ((Number) entry.value().get()).doubleValue();
            return Math.max(0, Math.min(1, (current - entry.min()) / (entry.max() - entry.min())));
        }

        private double selected() {
            double raw = entry.min() + value * (entry.max() - entry.min());
            double stepped = Math.round(raw / entry.step()) * entry.step();
            return Math.max(entry.min(), Math.min(entry.max(), Math.round(stepped * 100) / 100.0));
        }

        @Override
        protected void updateMessage() {
            if (entry == null) return;
            double v = selected();
            String text = entry.value() instanceof ForgeConfigSpec.IntValue ? String.valueOf((int) v)
                    : String.format("%.2f", v);
            setMessage(Component.literal(entry.name() + ": " + text));
        }

        @Override
        protected void applyValue() {
            if (entry.value() instanceof ForgeConfigSpec.IntValue i) i.set((int) selected());
            else if (entry.value() instanceof ForgeConfigSpec.DoubleValue d) d.set(selected());
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public void onClose() {
        Config.SPEC.save();
        minecraft.setScreen(parent);
    }
}
