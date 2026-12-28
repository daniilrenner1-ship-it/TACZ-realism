package com.taczrealism.client;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.client.animation.statemachine.GunAnimationConstant;
import com.taczrealism.Config;
import com.taczrealism.TaczRealism;
import com.taczrealism.feature.GunCondition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Свет от вспышек, щелчок при осечке, шкала нагрева */
@Mod.EventBusSubscriber(modid = TaczRealism.ID, value = Dist.CLIENT)
public class ClientFx {
    private static final Map<BlockPos, Integer> LIGHTS = new HashMap<>();
    private static final List<int[]> PENDING = new ArrayList<>(); // {задержка, стрелок, тип}
    private static long lastClick;

    public static void shot(int shooterId, int casing, int delay, boolean suppressed) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Entity shooter = mc.level.getEntity(shooterId);
        if (shooter == null) return;
        boolean own = shooter == mc.player;
        if (casing >= 0 && Config.CASINGS.get() && (own ? Config.CASING_OWN.get() : Config.CASING_OTHERS.get())) {
            PENDING.add(new int[]{delay, shooterId, casing});
        }
        if (!Config.LIGHT_SHOTS.get() || (!own && !Config.LIGHT_OTHERS.get())) return;
        if (suppressed && !Config.LIGHT_SUPPRESSED.get()) return;
        int power = suppressed ? Config.LIGHT_SUPPRESSED_LEVEL.get() : Config.LIGHT_LEVEL.get();
        Vec3 at = shooter.getEyePosition().add(shooter.getLookAngle().scale(1.0));
        if (!light(BlockPos.containing(at), power, Config.LIGHT_TICKS.get())) {
            light(BlockPos.containing(shooter.getEyePosition()), power, Config.LIGHT_TICKS.get());
        }
    }

    public static void explosion(double x, double y, double z) {
        if (!Config.LIGHT_EXPLOSIONS.get()) return;
        light(BlockPos.containing(x, y + 0.5, z), Config.LIGHT_EXPLOSION_LEVEL.get(),
                Config.LIGHT_EXPLOSION_TICKS.get());
    }

    /** Невидимый блок света только на клиенте, мир на сервере не меняется */
    private static boolean light(BlockPos pos, int power, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (!Config.MASTER.get() || !Config.LIGHTS.get() || mc.level == null || mc.player == null) return false;
        if (mc.player.blockPosition().distSqr(pos) > Math.pow(Config.LIGHT_DISTANCE.get(), 2)) return false;
        BlockState state = mc.level.getBlockState(pos);
        if (!state.isAir() && !LIGHTS.containsKey(pos)) return false;
        if (LIGHTS.size() >= Config.LIGHT_MAX.get() && !LIGHTS.containsKey(pos)) return false;
        mc.level.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, power), 19);
        LIGHTS.merge(pos, ticks, Math::max);
        return true;
    }

    public static void click(boolean jam) {
        Minecraft mc = Minecraft.getInstance();
        // событие может прийти из потока стрельбы TACZ
        mc.execute(() -> {
            long now = System.currentTimeMillis();
            if (now - lastClick < 250 || mc.player == null) return;
            lastClick = now;
            ResourceLocation id = ResourceLocation.tryParse(Config.JAM_CLICK.get());
            if (id != null) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(id), 1.6F,
                        Config.JAM_VOLUME.get().floatValue() * 0.5F));
            }
            mc.player.displayClientMessage(Component.translatable(jam ? "message.taczrealism.jam"
                    : "message.taczrealism.overheat", ClientSetup.CLEAR.getTranslatedKeyMessage()), true);
        });
    }

    public static void clearAnimation() {
        Minecraft mc = Minecraft.getInstance();
        String mode = Config.JAM_ANIMATION.get();
        if (mc.player == null || mode.equals("none")) return;
        TimelessAPI.getGunDisplay(mc.player.getMainHandItem()).ifPresent(display -> {
            var machine = display.getAnimationStateMachine();
            if (machine != null && machine.isInitialized()) machine.trigger(mode.equals("bolt")
                    ? GunAnimationConstant.INPUT_BOLT : GunAnimationConstant.INPUT_INSPECT);
        });
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            LIGHTS.clear();
            PENDING.clear();
            return;
        }
        if (mc.isPaused()) return;
        LIGHTS.entrySet().removeIf(en -> {
            en.setValue(en.getValue() - 1);
            if (en.getValue() >= 0) return false;
            if (mc.level.getBlockState(en.getKey()).is(Blocks.LIGHT)) {
                mc.level.setBlock(en.getKey(), Blocks.AIR.defaultBlockState(), 19);
            }
            return true;
        });
        PENDING.removeIf(p -> {
            if (p[0]-- > 0) return false;
            Entity shooter = mc.level.getEntity(p[1]);
            if (shooter != null) Casings.eject(shooter, p[2]);
            return true;
        });
    }

    @SubscribeEvent
    public static void hud(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || !Config.MASTER.get()) return;
        ItemStack gun = mc.player.getMainHandItem();
        GuiGraphics g = e.getGuiGraphics();
        int cx = g.guiWidth() / 2 + Config.HUD_X.get();
        int cy = g.guiHeight() / 2 + Config.HUD_Y.get();
        if (GunCondition.jammed(gun) && Config.JAM_MESSAGE.get()) {
            g.drawCenteredString(mc.font, Component.translatable("message.taczrealism.jam",
                    ClientSetup.CLEAR.getTranslatedKeyMessage()), cx, cy + 10, 0xFF5555);
        }
        if (!Config.HEAT.get() || !Config.HEAT_HUD.get()) return;
        double heat = GunCondition.heat(gun, mc.level.getGameTime());
        if (heat < 1) return;
        int width = Config.HUD_WIDTH.get();
        int color = GunCondition.overheated(gun, mc.level.getGameTime()) ? 0xFFFF2020
                : heat > 70 ? 0xFFFF8000 : 0xFFFFD040;
        g.fill(cx - width / 2 - 1, cy - 1, cx + width / 2 + 1, cy + 4, 0x90000000);
        g.fill(cx - width / 2, cy, cx - width / 2 + (int) (width * heat / 100), cy + 3, color);
        if (Config.HEAT_PERCENT.get()) {
            g.drawString(mc.font, (int) heat + "%", cx + width / 2 + 4, cy - 2, color);
        }
    }
}
