package com.taczrealism.client;

import com.taczrealism.Config;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.ForgeConfigSpec;

/** Простое меню: кнопка переключает значение или меняет его на шаг (Shift — в меньшую сторону) */
public class ConfigScreen extends Screen {
    private final Screen parent;
    private int page;

    public ConfigScreen(Screen parent) {
        super(Component.literal("TaCZ Realism"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int perPage = Math.max(1, (height - 80) / 22);
        int pages = (Config.ENTRIES.size() + perPage - 1) / perPage;
        page = Math.min(page, pages - 1);
        for (int i = 0; i < perPage && page * perPage + i < Config.ENTRIES.size(); i++) {
            Config.Entry entry = Config.ENTRIES.get(page * perPage + i);
            addRenderableWidget(Button.builder(label(entry), b -> {
                change(entry);
                b.setMessage(label(entry));
            }).bounds(width / 2 - 155, 30 + i * 22, 310, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("<"), b -> {
            page = (page + pages - 1) % pages;
            rebuildWidgets();
        }).bounds(width / 2 - 155, height - 30, 40, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> {
            page = (page + 1) % pages;
            rebuildWidgets();
        }).bounds(width / 2 + 115, height - 30, 40, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
                .bounds(width / 2 - 100, height - 30, 200, 20).build());
    }

    private static Component label(Config.Entry entry) {
        Object v = entry.value().get();
        String text = v instanceof Boolean on ? (on ? "ВКЛ" : "ВЫКЛ")
                : v instanceof Double d ? String.format("%.2f", d) : v.toString();
        return Component.literal(entry.name() + ": " + text);
    }

    private static void change(Config.Entry entry) {
        int sign = hasShiftDown() ? -1 : 1;
        if (entry.value() instanceof ForgeConfigSpec.BooleanValue b) {
            b.set(!b.get());
        } else if (entry.value() instanceof ForgeConfigSpec.IntValue i) {
            i.set((int) Math.max(1, Math.min(entry.max(), i.get() + sign)));
        } else if (entry.value() instanceof ForgeConfigSpec.DoubleValue d) {
            double step = entry.max() <= 1 ? 0.05 : entry.max() <= 10 ? 0.25 : 1;
            d.set(Math.max(0, Math.min(entry.max(), Math.round((d.get() + sign * step) * 100) / 100.0)));
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title.getString() + "  (Shift+клик — уменьшить)", width / 2, 12, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public void onClose() {
        Config.SPEC.save();
        minecraft.setScreen(parent);
    }
}
