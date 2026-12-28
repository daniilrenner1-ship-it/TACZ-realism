package com.taczrealism.client;

import com.taczrealism.Config;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Меню: разделы слева, прокручиваемый список справа, поиск по всем настройкам */
public class ConfigScreen extends Screen {
    private final Screen parent;
    private static int category;
    private final List<AbstractWidget> rows = new ArrayList<>();
    private int scroll;
    private int found;
    private String query = "";
    private boolean confirmReset;

    public ConfigScreen(Screen parent) {
        super(Component.literal("TaCZ Realism"));
        this.parent = parent;
    }

    private int visibleRows() {
        return Math.max(1, (height - 80) / 22);
    }

    private int side() {
        return Math.min(100, width / 4);
    }

    @Override
    protected void init() {
        rows.clear();
        int count = Config.CATEGORIES.length;
        int tabHeight = Math.min(18, (height - 30) / count);
        for (int i = 0; i < count; i++) {
            int index = i;
            Button tab = Button.builder(Component.literal(Config.CATEGORIES[i]), b -> {
                category = index;
                scroll = 0;
                query = "";
                rebuildWidgets();
            }).bounds(5, 24 + i * tabHeight, side(), tabHeight).build();
            tab.active = i != category || !query.isEmpty();
            addRenderableWidget(tab);
        }
        int left = side() + 12;
        int w = Math.min(320, width - left - 12);

        EditBox search = new EditBox(font, left, 24, w, 16, Component.literal("Поиск"));
        search.setValue(query);
        search.setHint(Component.literal("Поиск по настройкам..."));
        search.setResponder(text -> {
            query = text;
            scroll = 0;
            fill(left, w);
        });
        addRenderableWidget(search);

        addRenderableWidget(Button.builder(Component.literal("Сбросить раздел"), b -> {
            for (Config.Entry entry : Config.ENTRIES) if (entry.category() == category) reset(entry);
            rebuildWidgets();
        }).bounds(left, height - 26, w / 3 - 2, 20).build());
        addRenderableWidget(Button.builder(Component.literal(confirmReset ? "Точно всё?" : "Сбросить всё"), b -> {
            if (confirmReset) Config.ENTRIES.forEach(ConfigScreen::reset);
            confirmReset = !confirmReset;
            rebuildWidgets();
        }).bounds(left + w / 3 + 1, height - 26, w / 3 - 2, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
                .bounds(left + 2 * w / 3 + 2, height - 26, w / 3 - 2, 20).build());
        fill(left, w);
    }

    private void fill(int left, int w) {
        rows.forEach(this::removeWidget);
        rows.clear();
        String needle = query.toLowerCase(Locale.ROOT).trim();
        List<Config.Entry> list = Config.ENTRIES.stream()
                .filter(e -> needle.isEmpty() ? e.category() == category
                        : (Config.CATEGORIES[e.category()] + " " + e.name()).toLowerCase(Locale.ROOT).contains(needle))
                .toList();
        found = list.size();
        scroll = Math.max(0, Math.min(scroll, found - visibleRows()));
        for (int i = 0; i < visibleRows() && scroll + i < found; i++) {
            AbstractWidget widget = widget(list.get(scroll + i), left, 46 + i * 22, w);
            rows.add(widget);
            addRenderableWidget(widget);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll -= (int) Math.signum(delta) * 2;
        fill(side() + 12, Math.min(320, width - side() - 24));
        return true;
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
        if (entry.options() != null) {
            var value = (ForgeConfigSpec.ConfigValue<String>) entry.value();
            return Button.builder(choiceLabel(entry, value.get()), b -> {
                int size = entry.options().size();
                int next = Math.floorMod(entry.options().indexOf(value.get()) + (hasShiftDown() ? -1 : 1), size);
                value.set(entry.options().get(next));
                b.setMessage(choiceLabel(entry, value.get()));
                ResourceLocation id = ResourceLocation.tryParse(value.get());
                // сразу проигрываем выбранный звук
                if (value.get().startsWith("minecraft:") && id != null) {
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(
                            SoundEvent.createVariableRangeEvent(id), 1.0F));
                }
            }).bounds(x, y, w, 20).build();
        }
        return new Slider(entry, x, y, w);
    }

    private static Component toggle(Config.Entry entry, boolean on) {
        return Component.literal(entry.name() + ": " + (on ? "ВКЛ" : "ВЫКЛ"));
    }

    private static Component choiceLabel(Config.Entry entry, String id) {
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
            return Math.max(entry.min(), Math.min(entry.max(), Math.round(stepped * 1000) / 1000.0));
        }

        @Override
        protected void updateMessage() {
            if (entry == null) return;
            double v = selected();
            String text = entry.value() instanceof ForgeConfigSpec.IntValue ? String.valueOf((int) v)
                    : String.format(entry.step() < 0.01 ? "%.3f" : "%.2f", v);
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
        g.drawCenteredString(font, "TaCZ Realism  (настроек: " + Config.ENTRIES.size() + ")", width / 2, 8, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partial);
        int visible = visibleRows();
        if (found > visible) {
            int x = side() + 14 + Math.min(320, width - side() - 24);
            int track = visible * 22 - 2;
            int thumb = Math.max(10, track * visible / found);
            int top = 46 + (track - thumb) * scroll / (found - visible);
            g.fill(x, 46, x + 4, 46 + track, 0x60000000);
            g.fill(x, top, x + 4, top + thumb, 0xFFAAAAAA);
        }
    }

    @Override
    public void onClose() {
        Config.SPEC.save();
        minecraft.setScreen(parent);
    }
}
