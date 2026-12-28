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

/** Маленький 3D-движок: грани, трубы, конусы, шары, с прозрачностью и освещением граней. */
final class Paint {
    private static final Identifier WHITE = new Identifier("discman", "textures/item/white.png");
    private static final Vec3d SUN = new Vec3d(0.4, 0.85, 0.33).normalize();
    final MatrixStack m;
    private final VertexConsumerProvider v;

    Paint(MatrixStack m, VertexConsumerProvider v) {
        this.m = m;
        this.v = v;
    }

    static int shade(int c, float k) {
        return Math.max(0, Math.min(255, (int) ((c >> 16 & 255) * k))) << 16
                | Math.max(0, Math.min(255, (int) ((c >> 8 & 255) * k))) << 8
                | Math.max(0, Math.min(255, (int) ((c & 255) * k)));
    }
    static int mix(int a, int b, double k) {
        k = Math.max(0, Math.min(1, k));
        int r = (int) ((a >> 16 & 255) * (1 - k) + (b >> 16 & 255) * k);
        int g = (int) ((a >> 8 & 255) * (1 - k) + (b >> 8 & 255) * k);
        int bl = (int) ((a & 255) * (1 - k) + (b & 255) * k);
        return r << 16 | g << 8 | bl;
    }

    /** Четырёхугольник с отдельным цветом на каждую пару вершин (для градиентов). */
    void grad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int low, int high, int alpha) {
        VertexConsumer out = v.getBuffer(alpha < 255 ? RenderLayer.getEntityTranslucent(WHITE)
                : RenderLayer.getEntityCutoutNoCull(WHITE));
        Matrix4f pos = m.peek().getPositionMatrix();
        Matrix3f normal = m.peek().getNormalMatrix();
        vertex(out, pos, normal, a, low, alpha);
        vertex(out, pos, normal, b, low, alpha);
        vertex(out, pos, normal, c, high, alpha);
        vertex(out, pos, normal, d, high, alpha);
    }
    private void vertex(VertexConsumer out, Matrix4f pos, Matrix3f normal, Vec3d p, int color, int alpha) {
        out.vertex(pos, (float) p.x, (float) p.y, (float) p.z)
                .color(color >> 16 & 255, color >> 8 & 255, color & 255, alpha)
                .texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(15728880).normal(normal, 0, 1, 0).next();
    }
    /** Светящаяся грань без теней. */
    void glow(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int color, int alpha) { grad(a, b, c, d, color, color, alpha); }
    /** Грань с тенью по направлению. */
    void quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int color, int alpha) {
        Vec3d n = c.subtract(a).crossProduct(d.subtract(b)).normalize();
        float k = (float) (0.55 + 0.5 * Math.abs(n.dotProduct(SUN)));
        int lit = shade(color, k);
        grad(a, b, c, d, lit, lit, alpha);
    }

    void box(double x, double y, double z, double w, double h, double d, int color) {
        Vec3d[] p = new Vec3d[8];
        for (int i = 0; i < 8; i++) p[i] = new Vec3d(x + ((i & 1) == 0 ? -w : w) / 2,
                y + ((i & 2) == 0 ? -h : h) / 2, z + ((i & 4) == 0 ? -d : d) / 2);
        int[][] faces = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
        for (int[] f : faces) quad(p[f[0]], p[f[1]], p[f[2]], p[f[3]], color, 255);
    }

    /** Труба или конус от a до b с радиусами r1, r2; крышки закрыты. */
    void tube(Vec3d a, Vec3d b, double r1, double r2, int sides, int color, int alpha, boolean glow) {
        Vec3d dir = b.subtract(a).normalize();
        Vec3d u = dir.crossProduct(Math.abs(dir.y) > 0.95 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize();
        Vec3d w = dir.crossProduct(u);
        for (int i = 0; i < sides; i++) {
            double s = i * Math.PI * 2 / sides, t = (i + 1) * Math.PI * 2 / sides;
            Vec3d p = u.multiply(Math.cos(s)).add(w.multiply(Math.sin(s)));
            Vec3d q = u.multiply(Math.cos(t)).add(w.multiply(Math.sin(t)));
            Vec3d a1 = a.add(p.multiply(r1)), a2 = a.add(q.multiply(r1)), b1 = b.add(p.multiply(r2)), b2 = b.add(q.multiply(r2));
            if (glow) {
                glow(a1, a2, b2, b1, color, alpha);
                if (r1 > 0.02) glow(a, a1, a2, a, color, alpha);
                if (r2 > 0.02) glow(b, b1, b2, b, color, alpha);
            } else {
                quad(a1, a2, b2, b1, color, alpha);
                if (r1 > 0.02) quad(a, a1, a2, a, color, alpha);
                if (r2 > 0.02) quad(b, b1, b2, b, color, alpha);
            }
        }
    }
    /** Светящийся брусок. */
    void link(Vec3d a, Vec3d b, double w, int color) { tube(a, b, w / 2, w / 2, 6, color, 255, true); }
    /** Луч: яркая сердцевина и два слоя свечения. */
    void beam(Vec3d a, Vec3d b, double r, int core, int aura) {
        tube(a, b, r * 0.45, r * 0.45, 8, core, 255, true);
        tube(a, b, r, r, 10, aura, 110, true);
        tube(a, b, r * 1.7, r * 1.7, 10, aura, 45, true);
    }

    /** Эллипсоид. */
    void ball(Vec3d c, double rx, double ry, double rz, int color, int alpha, boolean glow) {
        int rows = 8, cols = 14;
        for (int i = 0; i < rows; i++) {
            double a = -Math.PI / 2 + Math.PI * i / rows, b = -Math.PI / 2 + Math.PI * (i + 1) / rows;
            for (int k = 0; k < cols; k++) {
                double s = k * Math.PI * 2 / cols, t = (k + 1) * Math.PI * 2 / cols;
                Vec3d p1 = c.add(Math.cos(a) * Math.cos(s) * rx, Math.sin(a) * ry, Math.cos(a) * Math.sin(s) * rz);
                Vec3d p2 = c.add(Math.cos(a) * Math.cos(t) * rx, Math.sin(a) * ry, Math.cos(a) * Math.sin(t) * rz);
                Vec3d p3 = c.add(Math.cos(b) * Math.cos(t) * rx, Math.sin(b) * ry, Math.cos(b) * Math.sin(t) * rz);
                Vec3d p4 = c.add(Math.cos(b) * Math.cos(s) * rx, Math.sin(b) * ry, Math.cos(b) * Math.sin(s) * rz);
                if (glow) glow(p1, p2, p3, p4, color, alpha);
                else quad(p1, p2, p3, p4, color, alpha);
            }
        }
    }

    /** Кольцо; tilt наклоняет его вокруг оси X, spin крутит вокруг Y. */
    void ring(Vec3d c, double radius, double thick, double tilt, double spin, int color, int alpha) {
        Vec3d last = null;
        for (int i = 0; i <= 24; i++) {
            double a = i * Math.PI / 12;
            double x = Math.cos(a) * radius, y = Math.sin(a) * radius * Math.sin(tilt), z = Math.sin(a) * radius * Math.cos(tilt);
            Vec3d p = c.add(x * Math.cos(spin) - z * Math.sin(spin), y, x * Math.sin(spin) + z * Math.cos(spin));
            if (last != null) tube(last, p, thick, thick, 5, color, alpha, true);
            last = p;
        }
    }

    /** Кристалл: шестигранная призма с острой вершиной. */
    void crystal(Vec3d base, Vec3d tip, double r, int color, int alpha) {
        Vec3d neck = base.add(tip.subtract(base).multiply(0.68));
        tube(base, neck, r * 0.8, r, 6, color, alpha, false);
        tube(neck, tip, r, 0, 6, mix(color, 0xFFFFFF, 0.45), alpha, false);
        tube(base, tip, r * 0.18, 0, 4, 0xFFFFFF, 200, true);
    }

    /** Гладкий купол-небо с градиентом снизу вверх. */
    void sky(double radius, int low, int high) {
        for (int i = -4; i < 10; i++) {
            double a = Math.PI / 2 * i / 10, b = Math.PI / 2 * (i + 1) / 10;
            int c1 = mix(low, high, i / 10.0), c2 = mix(low, high, (i + 1) / 10.0);
            for (int k = 0; k < 32; k++) {
                double s = k * Math.PI / 16, t = (k + 1) * Math.PI / 16;
                grad(new Vec3d(Math.cos(a) * Math.cos(s), Math.sin(a), Math.cos(a) * Math.sin(s)).multiply(radius),
                        new Vec3d(Math.cos(a) * Math.cos(t), Math.sin(a), Math.cos(a) * Math.sin(t)).multiply(radius),
                        new Vec3d(Math.cos(b) * Math.cos(t), Math.sin(b), Math.cos(b) * Math.sin(t)).multiply(radius),
                        new Vec3d(Math.cos(b) * Math.cos(s), Math.sin(b), Math.cos(b) * Math.sin(s)).multiply(radius), c1, c2, 255);
            }
        }
    }
}
