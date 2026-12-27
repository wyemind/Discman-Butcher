package discman.client;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Matrix3f;
import net.minecraft.util.math.Matrix4f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;

/** Цветные светящиеся бруски: из них собраны все эффекты. */
final class Paint {
    private static final Identifier WHITE = new Identifier("discman", "textures/item/white.png");
    final MatrixStack m;
    private final VertexConsumer out;

    Paint(MatrixStack m, VertexConsumerProvider v) {
        this.m = m;
        this.out = v.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE));
    }

    void box(double x, double y, double z, double w, double h, double d, int color) {
        float x0 = (float) (x - w / 2), x1 = (float) (x + w / 2), y0 = (float) (y - h / 2), y1 = (float) (y + h / 2),
                z0 = (float) (z - d / 2), z1 = (float) (z + d / 2);
        // оттенки граней, чтобы был объём
        face(shade(color, 1f), x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        face(shade(color, 0.6f), x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        face(shade(color, 0.9f), x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        face(shade(color, 0.9f), x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        face(shade(color, 0.78f), x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        face(shade(color, 0.78f), x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
    }

    /** Брусок от a до b толщиной w. */
    void link(Vec3d a, Vec3d b, double w, int color) {
        Vec3d d = b.subtract(a), mid = a.add(d.multiply(0.5));
        m.push();
        m.translate(mid.x, mid.y, mid.z);
        m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion((float) Math.toDegrees(Math.atan2(d.x, d.z))));
        m.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion((float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)))));
        box(0, 0, 0, w, w, d.length(), color);
        m.pop();
    }

    static int shade(int c, float k) {
        return Math.min(255, (int) ((c >> 16 & 255) * k)) << 16 | Math.min(255, (int) ((c >> 8 & 255) * k)) << 8
                | Math.min(255, (int) ((c & 255) * k));
    }

    private void face(int color, float... p) {
        Matrix4f pos = m.peek().getPositionMatrix();
        Matrix3f normal = m.peek().getNormalMatrix();
        for (int i = 0; i < 4; i++)
            out.vertex(pos, p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).color(color >> 16 & 255, color >> 8 & 255, color & 255, 255)
                    .texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(15728880).normal(normal, 0, 1, 0).next();
    }
}
