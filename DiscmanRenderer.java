package discman.client;

import discman.Discman;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Matrix3f;
import net.minecraft.util.math.Matrix4f;
import net.minecraft.util.math.Vec3f;

/** Пила по чертежу. Клинок вдоль +X, зубья вниз, толщина по Z. Размеры в блоках. */
public final class DiscmanRenderer implements BuiltinItemRendererRegistry.DynamicItemRenderer {
    private static final Identifier WHITE = new Identifier("discman", "textures/item/white.png");
    private static final int GLOW = 15728880;
    private static final int BODY = 0x1C1B22, PLATE = 0x34323C, STEEL = 0x6A6975, GRIP = 0x14110F,
            ROSE = 0x7A0F24, ROSE_LIGHT = 0xB02640, CRIMSON = 0xD0103A;

    private MatrixStack m;
    private VertexConsumer out;
    private int light, overlay;

    @Override
    public void render(ItemStack stack, ModelTransformation.Mode mode, MatrixStack matrices,
                       VertexConsumerProvider consumers, int light, int overlay) {
        this.m = matrices;
        this.out = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE));
        this.light = light;
        this.overlay = overlay;
        boolean playing = DiscPlayer.playing();
        float time = (Util.getMeasuringTimeMs() % 1000000L) / 1000f;
        boolean cutting = MinecraftClient.getInstance().options.attackKey.isPressed();
        float pulse = DiscPlayer.pulse;
        int neon = cutting ? hsv(time * 1.7f, 0.95f, 1f) : playing ? hsv(DiscPlayer.hue, 0.95f, 0.65f + 0.35f * pulse) : hsv(time * 0.12f, 0.88f, 0.82f);

        m.push();
        m.translate(0.5, 0.5, 0.5);
        // рукоять с обмоткой, защитная дуга с шипами, курок
        box(-0.16f, 0, 0, 0.30f, 0.07f, 0.07f, GRIP, false);
        for (int i = 0; i < 7; i++) box(-0.29f + i * 0.043f, 0, 0, 0.014f, 0.082f, 0.082f, PLATE, false);
        box(-0.13f, -0.14f, 0, 0.36f, 0.028f, 0.05f, BODY, false);
        box(-0.31f, -0.07f, 0, 0.028f, 0.16f, 0.05f, BODY, false);
        for (int i = 0; i < 6; i++) box(-0.27f + i * 0.055f, -0.165f, 0, 0.022f, 0.025f, 0.035f, STEEL, false);
        box(-0.02f, -0.06f, 0, 0.022f, 0.08f, 0.03f, STEEL, false);
        // роза на навершии
        box(-0.34f, 0, 0, 0.05f, 0.11f, 0.11f, ROSE, false);
        box(-0.375f, 0, 0, 0.04f, 0.075f, 0.075f, ROSE_LIGHT, false);
        box(-0.40f, 0, 0, 0.025f, 0.04f, 0.04f, ROSE, false);
        for (int i = 0; i < 6; i++) spin(-0.32f, 0, 0, i * 60, 0.03f, 0.075f, 0.02f, 0x3A0A14);
        // корпус с диском
        box(0.11f, 0, 0, 0.24f, 0.22f, 0.085f, BODY, false);
        box(0.11f, 0, 0, 0.19f, 0.26f, 0.065f, PLATE, false);
        box(0.09f, 0.145f, 0, 0.13f, 0.03f, 0.05f, STEEL, false);
        for (int i = 0; i < 4; i++) { // болты по углам и решётка выхлопа
            float bx = i < 2 ? 0.01f : 0.21f, by = i % 2 == 0 ? 0.09f : -0.09f;
            box(bx, by, 0, 0.018f, 0.018f, 0.10f, STEEL, false);
            box(0.225f + i * 0.016f, -0.04f, 0, 0.008f, 0.07f, 0.092f, GRIP, false);
        }
        for (int i = 0; i < 9; i++) { // кабели от корпуса к рукояти
            float k = i / 8f;
            box(-0.02f - k * 0.27f, 0.11f - k * 0.11f + MathHelper.sin(k * 3.14f) * 0.045f, 0.035f,
                    0.04f, 0.016f, 0.016f, i % 2 == 0 ? BODY : ROSE, false);
        }
        int disc = Discman.inserted(stack);
        float change = MathHelper.clamp((Util.getMeasuringTimeMs() - DiscPlayer.changedAt) / 700f, 0, 1);
        float eject = MathHelper.sin(change * (float) Math.PI);
        for (int s : new int[]{-1, 1}) {
            float z = s * 0.048f;
            for (int i = 0; i < 8; i++) spin(0.10f, 0.0f, z, i * 22.5f, 0.19f, 0.038f, 0.006f, neon); // светящееся кольцо
            box(0.205f, 0.02f, z, 0.025f, 0.075f, 0.006f, neon, true);   // индикатор
            box(0.19f, -0.075f, z, 0.022f, 0.022f, 0.008f, 0xFF2030, true);
            for (int i = 0; i < 8; i++) spin(0.10f, 0, z + s * 0.003f, i * 22.5f, 0.17f, 0.034f, 0.004f, 0x0B0A0F); // лоток
            if (disc < 0) continue;
            float dz = z + s * (0.008f + eject * 0.09f);
            float angle = (playing ? time * 260 : 0) + change * 1080;
            int color = Discman.COLORS[disc];
            for (int i = 0; i < 12; i++) { // круглый диск с переливом его цвета
                float shine = 0.75f + 0.25f * MathHelper.sin(i * 1.05f);
                int shade = (int) ((color >> 16 & 255) * shine) << 16 | (int) ((color >> 8 & 255) * shine) << 8
                        | (int) ((color & 255) * shine);
                spin(0.10f, 0, dz + s * i * 0.00012f, angle + i * 15, 0.158f, 0.021f, 0.004f, shade);
            }
            spin(0.10f, 0, dz + s * 0.004f, angle + 30, 0.13f, 0.008f, 0.002f, 0xFFFFFF);
            box(0.10f, 0, dz + s * 0.006f, 0.045f, 0.045f, 0.006f, BODY, true);
            box(0.10f, 0, dz + s * 0.01f, 0.018f, 0.018f, 0.004f, STEEL, true);
        }
        // клинок
        box(0.55f, -0.005f, 0, 0.64f, 0.115f, 0.045f, BODY, false);
        box(0.52f, -0.005f, 0, 0.50f, 0.05f, 0.056f, PLATE, false);
        box(0.885f, 0.0f, 0, 0.04f, 0.085f, 0.045f, BODY, false);
        for (int s : new int[]{-1, 1}) { // шипастые лозы и роза на клинке
            for (int i = 0; i < 6; i++)
                spin(0.55f + i * 0.05f, -0.005f, s * 0.030f, i % 2 == 0 ? 22 : -22, 0.065f, 0.008f, 0.004f, ROSE);
            box(0.835f, -0.005f, s * 0.031f, 0.05f, 0.05f, 0.008f, ROSE, false);
            box(0.835f, -0.005f, s * 0.037f, 0.026f, 0.026f, 0.008f, ROSE_LIGHT, false);
        }
        for (int i = 0; i < 9; i++) { // заклёпки и боковые рёбра клинка
            box(0.29f + i * 0.068f, 0.034f, 0, 0.012f, 0.012f, 0.064f, STEEL, false);
            box(0.32f + i * 0.068f, -0.036f, 0, 0.040f, 0.008f, 0.060f, STEEL, false);
        }
        float links = (Util.getMeasuringTimeMs() % 100000L) / 1000f * (cutting ? 0.55f + pulse * 0.8f : playing ? 0.3f : 0.08f) % 0.04f;
        for (int i = 0; i < 16; i++) box(0.25f + i * 0.04f + links, -0.062f, 0, 0.026f, 0.020f, 0.058f, PLATE, false);
        // радужная трубка по хребту
        for (int i = 0; i < 20; i++)
            box(0.265f + i * 0.029f, 0.078f, 0, 0.030f, 0.034f, 0.034f, hsv(i / 24f - time * 0.35f, 0.9f, 1f), true);
        for (float x : new float[]{0.255f, 0.44f, 0.66f, 0.855f}) box(x, 0.07f, 0, 0.025f, 0.058f, 0.05f, STEEL, false);
        // зубья: бегут по нижней кромке и огибают нос
        float speed = cutting ? 0.45f + pulse * 1.15f : playing ? 0.25f + pulse * 0.45f : 0.08f;
        float offset = (time * speed) % 0.052f;
        for (int i = 0; i < 12; i++) tooth(0.25f + i * 0.052f + offset, -0.078f, 0, neon);
        for (int i = 0; i < 3; i++) tooth(0.90f, -0.055f + i * 0.045f + offset * 0.5f, 90, neon);
        box(0.56f, -0.066f, 0, 0.64f, 0.012f, 0.052f, neon, true);
        if (cutting) for (int i = 0; i < 36; i++) { // RGB-искры и дуги вдоль цепи
            float k = (time * (1.6f + i % 5 * 0.25f) + i * 0.137f) % 1f;
            float sx = 0.25f + (i * 0.173f) % 0.68f - k * 0.16f;
            float sy = -0.09f - k * (0.05f + i % 7 * 0.022f);
            float sz = MathHelper.sin(i * 12.9f) * k * 0.13f;
            float size = 0.022f * (1 - k) + 0.004f;
            box(sx, sy, sz, size * 2.2f, size, size, hsv(i / 36f + time, 0.9f, 1f), true);
            if (i % 6 == 0) box(sx, 0.11f + k * 0.07f, sz, 0.008f, 0.04f * (1 - k), 0.008f, hsv(i / 12f - time, 0.9f, 1f), true);
        }
        m.pop();
    }

    private void tooth(float x, float y, float turn, int color) {
        m.push();
        m.translate(x, y, 0);
        m.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(turn));
        box(0, 0, 0, 0.032f, 0.022f, 0.028f, color, true);
        box(0.008f, -0.018f, 0, 0.018f, 0.018f, 0.022f, color, true);
        box(0.016f, -0.032f, 0, 0.008f, 0.012f, 0.016f, color, true);
        m.pop();
    }

    private void spin(float x, float y, float z, float degrees, float w, float h, float d, int color) {
        m.push();
        m.translate(x, y, z);
        m.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(degrees));
        box(0, 0, 0, w, h, d, color, true);
        m.pop();
    }

    private static int hsv(float h, float s, float v) {
        return MathHelper.hsvToRgb((h - MathHelper.floor(h)) * 0.9999f, s, v);
    }

    private void box(float x, float y, float z, float w, float h, float d, int color, boolean glow) {
        float x0 = x - w / 2, x1 = x + w / 2, y0 = y - h / 2, y1 = y + h / 2, z0 = z - d / 2, z1 = z + d / 2;
        int l = glow ? GLOW : light;
        face(color, l, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        face(color, l, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        face(color, l, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        face(color, l, 0, 0, -1, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        face(color, l, 1, 0, 0, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        face(color, l, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
    }

    private void face(int color, int l, float nx, float ny, float nz, float... p) {
        Matrix4f pos = m.peek().getPositionMatrix();
        Matrix3f normal = m.peek().getNormalMatrix();
        for (int i = 0; i < 4; i++)
            out.vertex(pos, p[i * 3], p[i * 3 + 1], p[i * 3 + 2])
                    .color(color >> 16 & 255, color >> 8 & 255, color & 255, 255)
                    .texture(0, 0).overlay(overlay).light(l).normal(normal, nx, ny, nz).next();
    }
}
