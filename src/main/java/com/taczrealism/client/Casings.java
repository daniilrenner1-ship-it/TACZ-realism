package com.taczrealism.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.taczrealism.Config;
import com.taczrealism.TaczRealism;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** Гильзы с простой физикой: полёт, отскоки, лежат на земле */
@Mod.EventBusSubscriber(modid = TaczRealism.ID, value = Dist.CLIENT)
public class Casings {
    public static final ResourceLocation WHITE = new ResourceLocation(TaczRealism.ID, "textures/white.png");
    // длина, толщина для: пистолет, винтовка, дробовик, крупный калибр
    private static final float[][] SIZES = {{0.045F, 0.022F}, {0.085F, 0.024F}, {0.11F, 0.045F}, {0.17F, 0.042F}};
    private static final List<Casing> ALL = new ArrayList<>();

    private static class Casing {
        Vec3 pos, old, speed;
        float yaw, pitch, oldYaw, oldPitch, spin;
        int type, age, bounces;
        boolean resting;
    }

    public static void eject(Entity shooter, int type) {
        RandomSource r = shooter.level().random;
        Vec3 look = shooter.getLookAngle();
        double yaw = Math.toRadians(shooter.getYRot());
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Casing c = new Casing();
        c.type = type;
        c.pos = shooter.getEyePosition()
                .add(look.scale(Config.CASING_FORWARD.get()))
                .add(right.scale(Config.CASING_RIGHT.get()))
                .add(0, -Config.CASING_DOWN.get(), 0);
        c.old = c.pos;
        double side = Config.CASING_SPEED.get() * (0.8 + r.nextDouble() * 0.4);
        c.speed = right.scale(side)
                .add(look.scale((r.nextDouble() - 0.5) * 0.06))
                .add(0, Config.CASING_UP.get() * (0.8 + r.nextDouble() * 0.4), 0)
                .add(shooter.getDeltaMovement().x, 0, shooter.getDeltaMovement().z);
        c.yaw = c.oldYaw = shooter.getYRot() + r.nextFloat() * 40 - 20;
        c.spin = 30 + r.nextFloat() * 40;
        ALL.add(c);
        while (ALL.size() > Config.CASING_MAX.get()) ALL.remove(0);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !Config.CASINGS.get()) {
            ALL.clear();
            return;
        }
        if (mc.isPaused()) return;
        int life = Config.CASING_LIFETIME.get() * 20;
        ALL.removeIf(c -> ++c.age > life);
        for (Casing c : ALL) {
            c.old = c.pos;
            c.oldYaw = c.yaw;
            c.oldPitch = c.pitch;
            if (c.resting) {
                // блок под гильзой могли сломать
                if (c.age % 10 == 0 && mc.level.getBlockState(BlockPos.containing(c.pos.add(0, -0.08, 0))).isAir()) {
                    c.resting = false;
                }
                continue;
            }
            c.speed = c.speed.add(0, -Config.CASING_GRAVITY.get(), 0).scale(0.98);
            Vec3 next = c.pos.add(c.speed);
            BlockHitResult hit = mc.level.clip(new ClipContext(c.pos, next, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, mc.player));
            if (hit.getType() == HitResult.Type.BLOCK) {
                bounce(mc, c, hit);
            } else {
                c.pos = next;
                c.yaw += c.spin * 0.5F;
                c.pitch += c.spin;
            }
        }
    }

    private static void bounce(Minecraft mc, Casing c, BlockHitResult hit) {
        Direction face = hit.getDirection();
        c.pos = hit.getLocation().add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.012));
        double k = Config.CASING_BOUNCE.get() ? Config.CASING_BOUNCINESS.get() : 0;
        double f = Config.CASING_FRICTION.get();
        Vec3 v = c.speed;
        double speed = v.length();
        c.speed = switch (face.getAxis()) {
            case X -> new Vec3(-v.x * k, v.y * f, v.z * f);
            case Y -> new Vec3(v.x * f, -v.y * k, v.z * f);
            case Z -> new Vec3(v.x * f, v.y * f, -v.z * k);
        };
        c.spin *= 0.6F;
        if (face == Direction.UP && Math.abs(c.speed.y) < 0.05) {
            c.resting = true;
            c.pitch = c.oldPitch = 0;
        }
        if (Config.CASING_SOUND.get() && speed > 0.08 && c.bounces++ < 3) {
            float volume = Config.CASING_VOLUME.get().floatValue();
            mc.getSoundManager().play(new SimpleSoundInstance(
                    c.type == 2 ? SoundEvents.WOOD_HIT : SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, volume,
                    c.type == 3 ? 1.5F : 2.0F, mc.level.random, c.pos.x, c.pos.y, c.pos.z));
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || ALL.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        PoseStack pose = e.getPoseStack();
        Vec3 camera = e.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType type = RenderType.entityCutoutNoCull(WHITE);
        VertexConsumer out = buffers.getBuffer(type);
        float partial = e.getPartialTick();
        float size = Config.CASING_SIZE.get().floatValue();
        for (Casing c : ALL) {
            Vec3 p = c.old.lerp(c.pos, partial);
            if (p.distanceToSqr(camera) > 48 * 48) continue;
            float length = SIZES[c.type][0] * size, thick = SIZES[c.type][1] * size;
            pose.pushPose();
            pose.translate(p.x - camera.x, p.y - camera.y + (c.resting ? thick / 2 : 0), p.z - camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(partial, c.oldYaw, c.yaw)));
            pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partial, c.oldPitch, c.pitch)));
            int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(p));
            if (c.type == 2) {
                // красная пластиковая гильза с латунным донцем
                box(pose, out, thick, thick, -length / 2 + length * 0.3F, length / 2, 180, 35, 30, light);
                box(pose, out, thick, thick, -length / 2, -length / 2 + length * 0.3F, 205, 165, 60, light);
            } else {
                box(pose, out, thick, thick, -length / 2, length / 2, 205, 165, 60, light);
            }
            pose.popPose();
        }
        buffers.endBatch(type);
    }

    private static void box(PoseStack pose, VertexConsumer out, float width, float height, float from, float to,
                            int r, int g, int b, int light) {
        float x = width / 2, y = height / 2;
        float[][][] faces = {
                {{-x, -y, from}, {-x, y, from}, {x, y, from}, {x, -y, from}},
                {{-x, -y, to}, {x, -y, to}, {x, y, to}, {-x, y, to}},
                {{-x, -y, from}, {x, -y, from}, {x, -y, to}, {-x, -y, to}},
                {{-x, y, from}, {-x, y, to}, {x, y, to}, {x, y, from}},
                {{-x, -y, from}, {-x, -y, to}, {-x, y, to}, {-x, y, from}},
                {{x, -y, from}, {x, y, from}, {x, y, to}, {x, -y, to}}};
        int[][] normals = {{0, 0, -1}, {0, 0, 1}, {0, -1, 0}, {0, 1, 0}, {-1, 0, 0}, {1, 0, 0}};
        Matrix4f matrix = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        for (int i = 0; i < 6; i++) {
            for (float[] v : faces[i]) {
                out.vertex(matrix, v[0], v[1], v[2]).color(r, g, b, 255).uv(0.5F, 0.5F)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                        .normal(normal, normals[i][0], normals[i][1], normals[i][2]).endVertex();
            }
        }
    }
}
