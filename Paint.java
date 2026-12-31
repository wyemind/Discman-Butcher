package discman.client;

import java.util.Random;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Matrix3f;
import net.minecraft.util.math.Matrix4f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vector4f;

/** 3D-движок эффектов: гладкое освещение с бликами, фаски и настоящее свечение (сложение цветов). */
final class Paint {
    private static final Identifier WHITE = new Identifier("discman", "textures/item/white.png");
    private static final Vec3d SUN = new Vec3d(0.4, 0.82, 0.41).normalize();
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
    /** Цвет поверхности с нормалью n: тёплый свет, холодная тень и блик. */
    private static int lit(int color, Vec3d n) {
        double d = n.dotProduct(SUN);
        int c = shade(color, (float) (0.56 + 0.5 * Math.max(0, d) + 0.08 * n.y));
        if (d < 0) c = mix(c, 0x1A2450, -d * 0.22);
        return mix(c, 0xFFFFFF, Math.pow(Math.max(0, d), 18) * 0.55);
    }

    /** Прозрачные вершины копятся и рисуются в flush(), уже после всего непрозрачного. */
    private final java.util.List<float[]> later = new java.util.ArrayList<>();

    private void solid(Vec3d p, Matrix4f pos, Matrix3f normal, VertexConsumer out, int color, int alpha) {
        out.vertex(pos, (float) p.x, (float) p.y, (float) p.z)
                .color(color >> 16 & 255, color >> 8 & 255, color & 255, alpha)
                .texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(15728880).normal(normal, 0, 1, 0).next();
    }
    void textureQuad(Identifier texture, boolean translucent, Vec3d a, Vec3d b, Vec3d c, Vec3d d,
                     float u, float v0, float u1, float v1, int color, int alpha) {
        VertexConsumer out = v.getBuffer(translucent ? RenderLayer.getEntityTranslucent(texture)
                : RenderLayer.getEntityCutoutNoCull(texture));
        Matrix4f pos = m.peek().getPositionMatrix();
        Matrix3f normal = m.peek().getNormalMatrix();
        textured(out, pos, normal, a, u, v0, color, alpha);
        textured(out, pos, normal, b, u1, v0, color, alpha);
        textured(out, pos, normal, c, u1, v1, color, alpha);
        textured(out, pos, normal, d, u, v1, color, alpha);
    }

    private static void textured(VertexConsumer out, Matrix4f pos, Matrix3f normal, Vec3d p,
                                 float u, float v, int color, int alpha) {
        out.vertex(pos, (float) p.x, (float) p.y, (float) p.z)
                .color(color >> 16 & 255, color >> 8 & 255, color & 255, alpha)
                .texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(15728880).normal(normal, 0, 1, 0).next();
    }

    private void defer(Vec3d p, int color, int alpha) {
        Vector4f q = new Vector4f((float) p.x, (float) p.y, (float) p.z, 1);
        q.transform(m.peek().getPositionMatrix());
        later.add(new float[]{q.getX(), q.getY(), q.getZ(), color, alpha});
    }
    void flush() {
        if (later.isEmpty()) return;
        // этот слой не пишет в буфер глубины, поэтому ореол ничего не закрывает
        VertexConsumer out = v.getBuffer(RenderLayer.getBeaconBeam(WHITE, true));
        for (float[] q : later) {
            int color = (int) q[3];
            out.vertex(q[0], q[1], q[2]).color(color >> 16 & 255, color >> 8 & 255, color & 255, (int) q[4])
                    .texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(15728880).normal(0, 1, 0).next();
        }
        later.clear();
    }
    /** Четыре вершины, у каждой свой цвет. */
    void quad4(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int ca, int cb, int cc, int cd, int alpha) {
        if (alpha < 255) {
            defer(a, ca, alpha);
            defer(b, cb, alpha);
            defer(c, cc, alpha);
            defer(d, cd, alpha);
            return;
        }
        VertexConsumer out = v.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE));
        Matrix4f pos = m.peek().getPositionMatrix();
        Matrix3f normal = m.peek().getNormalMatrix();
        solid(a, pos, normal, out, ca, alpha);
        solid(b, pos, normal, out, cb, alpha);
        solid(c, pos, normal, out, cc, alpha);
        solid(d, pos, normal, out, cd, alpha);
    }
    void grad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int low, int high, int alpha) {
        quad4(a, b, c, d, low, low, high, high, alpha);
    }
    /** Свечение. */
    void glow(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int color, int alpha) {
        quad4(a, b, c, d, color, color, color, color, Math.min(255, alpha));
    }
    /** Грань с затуханием: у a,b прозрачность a1, у c,d прозрачность a2. Видна с обеих сторон. */
    void add(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int low, int high, int a1, int a2) {
        defer(a, low, a1); defer(b, low, a1); defer(c, high, a2); defer(d, high, a2);
        defer(d, high, a2); defer(c, high, a2); defer(b, low, a1); defer(a, low, a1);
    }
    /** Полоса с яркой осью и прозрачными краями. */
    void ribbon(Vec3d from, Vec3d to, Vec3d left, Vec3d right, int core, int edge, int start, int end) {
        feather(from, to, to.add(right), from.add(left), core, edge, start, end);
        feather(to, from, from.subtract(left), to.subtract(right), core, edge, end, start);
    }

    private void feather(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int core, int edge, int start, int end) {
        defer(a, core, start); defer(b, core, end); defer(c, edge, 0); defer(d, edge, 0);
        defer(d, edge, 0); defer(c, edge, 0); defer(b, core, end); defer(a, core, start);
    }

    void quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int color, int alpha) {
        Vec3d n = c.subtract(a).crossProduct(d.subtract(b)).normalize();
        if (n.dotProduct(SUN) < 0) n = n.multiply(-1);
        int k = lit(color, n);
        quad4(a, b, c, d, k, k, k, k, alpha);
    }

    /** Брусок со скруглёнными краями (фаской). */
    void box(double x, double y, double z, double w, double h, double d, int color) {
        double b = Math.min(w, Math.min(h, d)) * 0.14;
        if (b < 0.008) b = 0;
        Vec3d c = new Vec3d(x, y, z);
        double[] half = {w / 2, h / 2, d / 2};
        for (int axis = 0; axis < 3; axis++) for (int s : new int[]{-1, 1}) { // грани
            int u = (axis + 1) % 3, t = (axis + 2) % 3;
            Vec3d[] q = new Vec3d[4];
            for (int i = 0; i < 4; i++) {
                double[] p = new double[3];
                p[axis] = s * half[axis];
                p[u] = (i == 1 || i == 2 ? 1 : -1) * (half[u] - b);
                p[t] = (i >= 2 ? 1 : -1) * (half[t] - b);
                q[i] = c.add(p[0], p[1], p[2]);
            }
            double[] n = new double[3];
            n[axis] = s;
            int k = lit(color, new Vec3d(n[0], n[1], n[2]));
            quad4(q[0], q[1], q[2], q[3], k, k, k, k, 255);
        }
        if (b == 0) return;
        for (int axis = 0; axis < 3; axis++) for (int s : new int[]{-1, 1}) for (int r : new int[]{-1, 1}) { // рёбра
            int u = (axis + 1) % 3, t = (axis + 2) % 3;
            double[] a1 = new double[3], a2 = new double[3], b2 = new double[3], b1 = new double[3];
            a1[axis] = b1[axis] = -(half[axis] - b);
            a2[axis] = b2[axis] = half[axis] - b;
            a1[u] = a2[u] = s * half[u];
            a1[t] = a2[t] = r * (half[t] - b);
            b1[u] = b2[u] = s * (half[u] - b);
            b1[t] = b2[t] = r * half[t];
            double[] n1 = new double[3], n2 = new double[3];
            n1[u] = s;
            n2[t] = r;
            int k1 = lit(color, new Vec3d(n1[0], n1[1], n1[2])), k2 = lit(color, new Vec3d(n2[0], n2[1], n2[2]));
            quad4(c.add(a1[0], a1[1], a1[2]), c.add(a2[0], a2[1], a2[2]), c.add(b2[0], b2[1], b2[2]), c.add(b1[0], b1[1], b1[2]),
                    k1, k1, k2, k2, 255);
        }
    }

    /** Труба или конус. Толстые трубы гладкие, шестигранники остаются гранёными (кристаллы). */
    void tube(Vec3d a, Vec3d b, double r1, double r2, int sides, int color, int alpha, boolean glow) {
        boolean smooth = sides >= 8;
        if (smooth && Math.max(r1, r2) > 0.3) sides = Math.max(sides, 18);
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
                continue;
            }
            if (smooth) {
                int cp = lit(color, p), cq = lit(color, q);
                quad4(a1, a2, b2, b1, cp, cq, cq, cp, alpha);
            } else quad(a1, a2, b2, b1, color, alpha);
            if (r1 > 0.02) quad(a, a1, a2, a, color, alpha);
            if (r2 > 0.02) quad(b, b1, b2, b, color, alpha);
        }
    }
    void link(Vec3d a, Vec3d b, double w, int color) {
        tube(a, b, w / 2, w / 2, 6, color, 255, true);
        tube(a, b, w * 1.3, w * 1.3, 6, color, 60, true);
    }
    /** Луч: белая сердцевина и мягкий ореол из нескольких слоёв. */
    void beam(Vec3d a, Vec3d b, double r, int core, int aura) {
        tube(a, b, r * 0.4, r * 0.4, 8, core, 255, true);
        tube(a, b, r * 0.7, r * 0.7, 10, core, 110, true);
        tube(a, b, r * 1.1, r * 1.1, 10, aura, 90, true);
        tube(a, b, r * 1.8, r * 1.8, 10, aura, 35, true);
        tube(a, b, r * 2.8, r * 2.8, 10, aura, 14, true);
    }

    /** Эллипсоид с гладким освещением. Мелкие шарики рисуются проще. */
    void ball(Vec3d c, double rx, double ry, double rz, int color, int alpha, boolean glow) {
        double size = Math.max(rx, Math.max(ry, rz));
        int rows = size < 0.15 ? 4 : size < 0.6 ? 9 : 14, cols = size < 0.15 ? 6 : size < 0.6 ? 14 : 24;
        for (int i = 0; i < rows; i++) {
            double a = -Math.PI / 2 + Math.PI * i / rows, b = -Math.PI / 2 + Math.PI * (i + 1) / rows;
            for (int k = 0; k < cols; k++) {
                double s = k * Math.PI * 2 / cols, t = (k + 1) * Math.PI * 2 / cols;
                Vec3d n1 = new Vec3d(Math.cos(a) * Math.cos(s), Math.sin(a), Math.cos(a) * Math.sin(s));
                Vec3d n2 = new Vec3d(Math.cos(a) * Math.cos(t), Math.sin(a), Math.cos(a) * Math.sin(t));
                Vec3d n3 = new Vec3d(Math.cos(b) * Math.cos(t), Math.sin(b), Math.cos(b) * Math.sin(t));
                Vec3d n4 = new Vec3d(Math.cos(b) * Math.cos(s), Math.sin(b), Math.cos(b) * Math.sin(s));
                Vec3d p1 = c.add(n1.x * rx, n1.y * ry, n1.z * rz), p2 = c.add(n2.x * rx, n2.y * ry, n2.z * rz);
                Vec3d p3 = c.add(n3.x * rx, n3.y * ry, n3.z * rz), p4 = c.add(n4.x * rx, n4.y * ry, n4.z * rz);
                if (glow) glow(p1, p2, p3, p4, color, alpha);
                else quad4(p1, p2, p3, p4, lit(color, n1), lit(color, n2), lit(color, n3), lit(color, n4), alpha);
            }
        }
    }
    /** Мягкое сияние вокруг точки. */
    void halo(Vec3d c, double r, int color, int strength) {
        ball(c, r * 0.6, r * 0.6, r * 0.6, color, strength, true);
        ball(c, r, r, r, color, strength / 2, true);
        ball(c, r * 1.5, r * 1.5, r * 1.5, color, strength / 4, true);
    }

    void ring(Vec3d c, double radius, double thick, double tilt, double spin, int color, int alpha) {
        Vec3d last = null;
        for (int i = 0; i <= 40; i++) {
            double a = i * Math.PI / 20;
            double x = Math.cos(a) * radius, y = Math.sin(a) * radius * Math.sin(tilt), z = Math.sin(a) * radius * Math.cos(tilt);
            Vec3d p = c.add(x * Math.cos(spin) - z * Math.sin(spin), y, x * Math.sin(spin) + z * Math.cos(spin));
            if (last != null) {
                tube(last, p, thick, thick, 5, color, alpha, true);
                tube(last, p, thick * 3, thick * 3, 5, color, alpha / 6, true);
            }
            last = p;
        }
    }

    void crystal(Vec3d base, Vec3d tip, double r, int color, int alpha) {
        Vec3d neck = base.add(tip.subtract(base).multiply(0.68));
        tube(base, neck, r * 0.8, r, 6, color, alpha, false);
        tube(neck, tip, r, 0, 6, mix(color, 0xFFFFFF, 0.45), alpha, false);
        tube(base, tip, r * 0.18, 0, 4, 0xFFFFFF, 200, true);
        tube(base, tip, r * 1.5, 0, 6, color, 28, true);
    }

    /** Мерцающие звёзды на куполе. */
    void stars(double radius, int count, float t, int color) {
        Random r = new Random(count * 7919L);
        for (int i = 0; i < count; i++) {
            double a = r.nextDouble() * Math.PI * 2, b = r.nextDouble() * 1.35 + 0.05;
            Vec3d c = new Vec3d(Math.cos(b) * Math.cos(a), Math.sin(b), Math.cos(b) * Math.sin(a)).multiply(radius);
            double s = (0.08 + r.nextDouble() * 0.16) * (0.7 + 0.3 * Math.sin(t * 0.15 + i));
            ball(c, s, s, s, color, 230, true);
        }
    }
    /** Ленты северного сияния. */
    void aurora(double radius, float t, int low, int high) {
        for (int band = 0; band < 3; band++) {
            Vec3d lastA = null, lastB = null;
            for (int i = 0; i <= 64; i++) {
                double a = i * Math.PI / 32;
                double y = 9 + band * 5 + Math.sin(a * 3 + t * 0.04 + band) * 2.4;
                Vec3d p = new Vec3d(Math.cos(a) * radius, y, Math.sin(a) * radius);
                Vec3d q = p.add(0, 5 + Math.sin(a * 7 - t * 0.09 + band * 2) * 2, 0);
                if (lastA != null) add(lastA, p, q, lastB, low, high, 110 - band * 20, 0);
                lastA = p;
                lastB = q;
            }
        }
    }
    /** Расходящиеся столбы света. */
    void rays(Vec3d from, int count, double length, double width, int color, float t) {
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count + t * 0.012;
            Vec3d side = new Vec3d(-Math.sin(a), 0, Math.cos(a)).multiply(width);
            Vec3d end = from.add(Math.cos(a) * length * 0.5, -length, Math.sin(a) * length * 0.5);
            add(from, from, end.add(side), end.subtract(side), color, color, 90, 0);
        }
    }
    /** Искры, поднимающиеся от земли по спирали. */
    void sparks(Vec3d c, double radius, double height, int count, float t, int color) {
        for (int i = 0; i < count; i++) {
            double k = (t * 0.02 + i * 0.6180339) % 1.0;
            double a = i * 2.39996 + t * 0.03, r = radius * (0.35 + 0.65 * ((i * 0.37) % 1.0));
            Vec3d p = c.add(Math.cos(a) * r, k * height, Math.sin(a) * r);
            tube(p, p.add(0, 0.35 * (1 - k) + 0.05, 0), 0.035 * (1 - k) + 0.008, 0, 4, color, 220, true);
        }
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
