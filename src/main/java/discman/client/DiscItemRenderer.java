package discman.client;

import discman.Discman;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.Matrix3f;
import net.minecraft.util.math.Matrix4f;
import net.minecraft.util.math.Vec3f;

/** Small custom 3D disc: beveled metal rim, layered label, grooves and a colored center jewel. */
public final class DiscItemRenderer implements BuiltinItemRendererRegistry.DynamicItemRenderer {
    private static final Identifier WHITE = new Identifier("discman", "textures/item/white.png");
    private static final int[] METAL = {0xA45CE8, 0x45E6E0, 0xE07A4A, 0xFFD23C, 0x8B7184, 0x2E5BE0, 0x2FE06A};
    private final int index;

    public DiscItemRenderer(int index) {
        this.index = Math.max(0, Math.min(Discman.DISCS.length - 1, index));
    }

    @Override
    public void render(ItemStack stack, ModelTransformation.Mode mode, MatrixStack matrices,
                       VertexConsumerProvider consumers, int light, int overlay) {
        int base = METAL[index];
        float turn = (Util.getMeasuringTimeMs() % 12000L) / 12000.0f;
        matrices.push();
        matrices.translate(0.5, 0.5, 0.5);
        matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(turn * 360f));
        matrices.scale(0.90f, 0.90f, 0.90f);
        VertexConsumer out = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE));
        Matrix4f pos = matrices.peek().getPositionMatrix();
        Matrix3f normal = matrices.peek().getNormalMatrix();

        // Thick outer cylinder, segmented to catch light around the circumference.
        int segments = 48;
        for (int i = 0; i < segments; i++) {
            double a = i * Math.PI * 2 / segments;
            double b = (i + 1) * Math.PI * 2 / segments;
            float x1 = (float) (Math.cos(a) * 0.47), y1 = (float) (Math.sin(a) * 0.47);
            float x2 = (float) (Math.cos(b) * 0.47), y2 = (float) (Math.sin(b) * 0.47);
            int edge = shade(base, 0.48f + 0.38f * (float) Math.max(0, Math.cos(a - 0.8)));
            vertex(out, pos, normal, x1, y1, 0.035f, 0.5f + x1, 0.5f - y1, edge, light, 0, 1, 0);
            vertex(out, pos, normal, x2, y2, 0.035f, 0.5f + x2, 0.5f - y2, edge, light, 0, 1, 0);
            vertex(out, pos, normal, x2, y2, -0.035f, 0.5f + x2, 0.5f - y2, shade(edge, 0.42f), light, 0, 1, 0);
            vertex(out, pos, normal, x1, y1, -0.035f, 0.5f + x1, 0.5f - y1, shade(edge, 0.42f), light, 0, 1, 0);
        }

        // Enamel face, divided into polished color segments.
        for (int i = 0; i < segments; i++) {
            double a = i * Math.PI * 2 / segments;
            double b = (i + 1) * Math.PI * 2 / segments;
            float ax = (float) (Math.cos(a) * 0.445), ay = (float) (Math.sin(a) * 0.445);
            float bx = (float) (Math.cos(b) * 0.445), by = (float) (Math.sin(b) * 0.445);
            int shade = shade(base, 0.78f + 0.20f * (float) Math.sin(a * 2.0 + 0.7));
            vertex(out, pos, normal, 0, 0, 0.037f, 0.5f, 0.5f, shade, light, 0, 0, 1);
            vertex(out, pos, normal, ax, ay, 0.037f, 0.5f + ax, 0.5f - ay, shade, light, 0, 0, 1);
            vertex(out, pos, normal, bx, by, 0.037f, 0.5f + bx, 0.5f - by, shade, light, 0, 0, 1);
            vertex(out, pos, normal, 0, 0, 0.037f, 0.5f, 0.5f, shade, light, 0, 0, 1);
        }

        // Concentric grooves and inset center.
        ring(out, pos, normal, 0.365f, 0.008f, base, light);
        ring(out, pos, normal, 0.315f, 0.004f, 0xE8F3FF, light);
        ring(out, pos, normal, 0.205f, 0.012f, shade(base, 0.62f), light);
        disk(out, pos, normal, 0.16f, 0.041f, shade(base, 0.72f), light);
        disk(out, pos, normal, 0.095f, 0.046f, 0xF5F7FF, light);
        disk(out, pos, normal, 0.052f, 0.050f, base, light);
        matrices.pop();
    }

    private static void ring(VertexConsumer out, Matrix4f pos, Matrix3f normal, float radius,
                             float width, int color, int light) {
        for (int i = 0; i < 64; i++) {
            double a = i * Math.PI * 2 / 64, b = (i + 1) * Math.PI * 2 / 64;
            strip(out, pos, normal, (float) (Math.cos(a) * radius), (float) (Math.sin(a) * radius),
                    (float) (Math.cos(a) * (radius + width)), (float) (Math.sin(a) * (radius + width)),
                    (float) (Math.cos(b) * radius), (float) (Math.sin(b) * radius),
                    (float) (Math.cos(b) * (radius + width)), (float) (Math.sin(b) * (radius + width)),
                    color, light);
        }
    }

    private static void strip(VertexConsumer out, Matrix4f pos, Matrix3f normal,
                              float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy,
                              int color, int light) {
        vertex(out, pos, normal, ax, ay, 0.044f, 0.5f + ax, 0.5f - ay, color, light, 0, 0, 1);
        vertex(out, pos, normal, bx, by, 0.044f, 0.5f + bx, 0.5f - by, color, light, 0, 0, 1);
        vertex(out, pos, normal, dx, dy, 0.044f, 0.5f + dx, 0.5f - dy, color, light, 0, 0, 1);
        vertex(out, pos, normal, cx, cy, 0.044f, 0.5f + cx, 0.5f - cy, color, light, 0, 0, 1);
    }

    private static void disk(VertexConsumer out, Matrix4f pos, Matrix3f normal, float radius,
                             float z, int color, int light) {
        for (int i = 0; i < 64; i++) {
            double a = i * Math.PI * 2 / 64, b = (i + 1) * Math.PI * 2 / 64;
            float ax = (float) (Math.cos(a) * radius), ay = (float) (Math.sin(a) * radius);
            float bx = (float) (Math.cos(b) * radius), by = (float) (Math.sin(b) * radius);
            vertex(out, pos, normal, 0, 0, z, 0.5f, 0.5f, color, light, 0, 0, 1);
            vertex(out, pos, normal, ax, ay, z, 0.5f + ax, 0.5f - ay, color, light, 0, 0, 1);
            vertex(out, pos, normal, bx, by, z, 0.5f + bx, 0.5f - by, color, light, 0, 0, 1);
            vertex(out, pos, normal, 0, 0, z, 0.5f, 0.5f, color, light, 0, 0, 1);
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f pos, Matrix3f normal, float x, float y, float z,
                               float u, float v, int color, int light, float nx, float ny, float nz) {
        out.vertex(pos, x, y, z).color(color >> 16 & 255, color >> 8 & 255, color & 255, 255)
                .texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(normal, nx, ny, nz).next();
    }

    private static int shade(int color, float factor) {
        return Math.min(255, Math.max(0, (int) ((color >> 16 & 255) * factor))) << 16
                | Math.min(255, Math.max(0, (int) ((color >> 8 & 255) * factor))) << 8
                | Math.min(255, Math.max(0, (int) ((color & 255) * factor)));
    }
}
