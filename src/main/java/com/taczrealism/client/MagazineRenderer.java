package com.taczrealism.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.client.model.BedrockGunModel;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.taczrealism.Config;
import com.taczrealism.item.MagazineItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Рисует только магазин из модели оружия TACZ. Кость магазина ищется по имени,
 * а положение и размер вычисляются по вершинам, поэтому работает и с ган-паками.
 */
public class MagazineRenderer extends BlockEntityWithoutLevelRenderer {
    private static final String[] BONES = {"magazine", "mag_standard", "mag", "magzine", "Magazine"};
    private static MagazineRenderer instance;

    private MagazineRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static MagazineRenderer instance() {
        if (instance == null) instance = new MagazineRenderer();
        return instance;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
                             int light, int overlay) {
        BedrockPart magazine = null;
        GunDisplayInstance display = null;
        if (Config.MAG_MODEL.get()) {
            ItemStack gun = GunItemBuilder.create().setId(MagazineItem.gunId(stack)).forceBuild();
            display = TimelessAPI.getGunDisplay(gun).orElse(null);
            BedrockGunModel model = display == null ? null : display.getGunModel();
            if (model != null) {
                for (String name : BONES) {
                    magazine = model.getNode(name);
                    if (magazine != null) break;
                }
            }
        }
        int level = stack.hasTag() ? stack.getTag().getInt("Level") : 0;
        boolean empty = !stack.hasTag() || stack.getTag().getInt("Count") <= 0;

        Bounds bounds = new Bounds();
        if (magazine != null) draw(magazine, parents(magazine), bounds, light, overlay, level, empty);
        if (magazine == null || bounds.isEmpty()) {
            fallback(pose, buffers, light, overlay);
            return;
        }
        float size = (float) Math.max(bounds.maxX - bounds.minX,
                Math.max(bounds.maxY - bounds.minY, bounds.maxZ - bounds.minZ));
        float scale = 0.9F / Math.max(0.001F, size) * Config.MAG_SCALE.get().floatValue();

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.ZP.rotationDegrees(180)); // модели Bedrock перевёрнуты
        if (context == ItemDisplayContext.GUI) pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.scale(scale, scale, scale);
        pose.translate(-(bounds.minX + bounds.maxX) / 2, -(bounds.minY + bounds.maxY) / 2,
                -(bounds.minZ + bounds.maxZ) / 2);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(display.getModelTexture()));
        List<BedrockPart> path = parents(magazine);
        drawInto(pose, magazine, path, out, light, overlay, level, empty);
        pose.popPose();
    }

    private static List<BedrockPart> parents(BedrockPart part) {
        List<BedrockPart> path = new ArrayList<>();
        for (BedrockPart p = part.getParent(); p != null; p = p.getParent()) path.add(0, p);
        return path;
    }

    private static void draw(BedrockPart part, List<BedrockPart> path, Bounds out, int light, int overlay,
                             int level, boolean empty) {
        drawInto(new PoseStack(), part, path, out, light, overlay, level, empty);
    }

    private static void drawInto(PoseStack pose, BedrockPart part, List<BedrockPart> path, VertexConsumer out,
                                 int light, int overlay, int level, boolean empty) {
        pose.pushPose();
        for (BedrockPart p : path) p.translateAndRotateAndScale(pose);
        tree(pose, part, out, light, overlay, level, empty);
        pose.popPose();
    }

    private static void tree(PoseStack pose, BedrockPart part, VertexConsumer out, int light, int overlay,
                             int level, boolean empty) {
        String name = part.name == null ? "" : part.name;
        if (name.equals("mag_standard") && level != 0) return;
        if (name.startsWith("mag_extended_") && !name.equals("mag_extended_" + level)) return;
        if (empty && name.contains("bullet")) return;
        if (name.contains("hand")) return;
        pose.pushPose();
        part.translateAndRotateAndScale(pose);
        part.compile(pose.last(), out, light, overlay, 1, 1, 1, 1);
        for (BedrockPart child : part.children) tree(pose, child, out, light, overlay, level, empty);
        pose.popPose();
    }

    /** Простая коробочка, если модели нет */
    private static void fallback(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(Casings.WHITE));
        float[][] quad = {{0.35F, 0.2F}, {0.65F, 0.2F}, {0.65F, 0.8F}, {0.35F, 0.8F}};
        for (float[] v : quad) {
            out.vertex(pose.last().pose(), v[0], v[1], 0.5F).color(70, 70, 75, 255).uv(0.5F, 0.5F)
                    .overlayCoords(overlay).uv2(light).normal(pose.last().normal(), 0, 0, 1).endVertex();
        }
    }

    /** Ничего не рисует, только запоминает границы вершин */
    private static class Bounds implements VertexConsumer {
        double minX = 1e9, minY = 1e9, minZ = 1e9, maxX = -1e9, maxY = -1e9, maxZ = -1e9;

        boolean isEmpty() {
            return minX > maxX;
        }

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
            maxZ = Math.max(maxZ, z);
            return this;
        }

        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer uv(float u, float v) { return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public void endVertex() { }
        @Override public void defaultColor(int r, int g, int b, int a) { }
        @Override public void unsetDefaultColor() { }
    }
}
