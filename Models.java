package discman.client;

import java.util.Random;
import net.minecraft.util.math.Vec3d;

/** Крупные модели: молнии, шар, голем, корабль, акула и другие. */
final class Models {
    static Vec3d v(double x, double y, double z) { return new Vec3d(x, y, z); }

    static void bolt(Paint p, Vec3d from, Vec3d to, int seed, double width) {
        Random r = new Random(seed * 341873L);
        Vec3d last = from;
        double jitter = to.subtract(from).length() * 0.06;
        for (int i = 1; i <= 10; i++) {
            Vec3d next = from.add(to.subtract(from).multiply(i / 10.0));
            if (i < 10) next = next.add(r.nextGaussian() * jitter, r.nextGaussian() * jitter, r.nextGaussian() * jitter);
            double w = width * (1 - i / 16.0);
            p.beam(last, next, w, 0xFFFFFF, 0x3090FF);
            if (i == 10) p.halo(to, width * 3, 0x4FB8FF, 60);
            if (i % 3 == 0) { // ветка
                Vec3d end = next.add(r.nextGaussian() * jitter * 3, r.nextGaussian() * jitter * 2, r.nextGaussian() * jitter * 3);
                p.tube(next, end, w * 0.3, 0, 5, 0xBFEAFF, 230, true);
            }
            last = next;
        }
    }

    static void orb(Paint p, Vec3d c, double r, float t) {
        p.ball(c, r * 0.42, r * 0.42, r * 0.42, 0xFFFFFF, 255, true);
        double pulse = 1 + 0.07 * Math.sin(t * 1.3);
        p.ball(c, r * 0.7 * pulse, r * 0.7 * pulse, r * 0.7 * pulse, 0x8FE8FF, 120, true);
        p.ball(c, r * pulse, r * pulse, r * pulse, 0x2A6CFF, 60, true);
        p.halo(c, r * 1.4, 0x2060FF, 34);
        for (int i = 0; i < 3; i++) p.ring(c, r * (1.1 + i * 0.08), r * 0.025, 0.5 + i * 1.0 + t * 0.07, t * (0.11 + i * 0.05), 0x9FDCFF, 220);
        Random rnd = new Random((int) t * 31L);
        for (int i = 0; i < 7; i++) {
            Vec3d d = v(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()).normalize();
            bolt(p, c.add(d.multiply(r * 0.4)), c.add(d.multiply(r * 1.55)), (int) t * 9 + i, r * 0.05);
        }
    }

    static void shark(Paint p, Vec3d center, Vec3d dir, double swim, double open) {
        Vec3d f = dir.normalize(), s = v(-f.z, 0, f.x).normalize(), up = v(0, 1, 0);
        double[] at = {1.55, 1.2, 0.65, 0.0, -0.65, -1.2, -1.65};
        double[] rad = {0.07, 0.27, 0.43, 0.45, 0.31, 0.16, 0.07};
        Vec3d[] pts = new Vec3d[at.length];
        for (int i = 0; i < at.length; i++)
            pts[i] = center.add(f.multiply(at[i])).add(s.multiply(Math.sin(swim - i * 0.8) * i * 0.035));
        for (int i = 0; i + 1 < at.length; i++) {
            p.tube(pts[i], pts[i + 1], rad[i], rad[i + 1], 10, 0x5E7488, 255, false);
            p.tube(pts[i].add(0, -rad[i] * 0.3, 0), pts[i + 1].add(0, -rad[i + 1] * 0.3, 0), rad[i] * 0.8, rad[i + 1] * 0.8, 10,
                    0xD7E0E6, 255, false);
        }
        Vec3d fin = pts[2].add(0, 0.38, 0); // спинной плавник
        p.quad(fin.add(f.multiply(0.2)), fin.subtract(f.multiply(0.55)), fin.subtract(f.multiply(0.6)).add(0, 0.7, 0),
                fin.subtract(f.multiply(0.3)).add(0, 0.55, 0), 0x46596B, 255);
        for (int side : new int[]{-1, 1}) {
            Vec3d base = pts[2].add(s.multiply(side * 0.35)).add(0, -0.15, 0);
            p.quad(base.add(f.multiply(0.2)), base.subtract(f.multiply(0.25)),
                    base.add(s.multiply(side * 0.75)).subtract(f.multiply(0.6)).add(0, -0.3, 0), base.add(s.multiply(side * 0.2)), 0x4E6276, 255);
            p.ball(pts[1].add(s.multiply(side * 0.24)).add(0, 0.09, 0), 0.055, 0.055, 0.055, 0x050505, 255, true);
            for (int g = 0; g < 3; g++) { // жабры
                Vec3d q = pts[2].add(f.multiply(0.25 - g * 0.11)).add(s.multiply(side * 0.43));
                p.tube(q.add(0, 0.14, 0), q.add(0, -0.14, 0), 0.015, 0.015, 4, 0x2A3846, 255, true);
            }
        }
        Vec3d tail = pts[6];
        for (int side : new int[]{-1, 1}) p.quad(tail.add(0, 0.05, 0), tail.subtract(f.multiply(0.55)).add(0, side * 0.75, 0),
                tail.subtract(f.multiply(0.75)).add(0, side * 0.6, 0), tail.subtract(f.multiply(0.25)), 0x46596B, 255);
        Vec3d jaw = pts[1].add(0, -0.22 - open * 0.2, 0); // челюсть и зубы
        p.tube(jaw.subtract(f.multiply(0.3)), jaw.add(f.multiply(0.3)).add(0, -open * 0.15, 0), 0.19, 0.05, 8, 0xB8323C, 255, false);
        for (int i = 0; i < 6; i++) for (int side : new int[]{-1, 1}) {
            Vec3d q = pts[1].add(f.multiply(0.3 - i * 0.11)).add(s.multiply(side * (0.08 + i * 0.022))).add(0, -0.17, 0);
            p.tube(q, q.add(0, -0.11, 0), 0.032, 0, 4, 0xFFFFFF, 255, false);
        }
    }

    /** Борт корабля: точка обшивки. k вдоль корпуса (-1 корма, 1 нос), h от киля (0) до палубы (1). */
    private static Vec3d hull(double k, double h, int side) {
        double width = 3.3 * Math.sqrt(Math.max(0, 1 - Math.pow(Math.abs(k), k > 0 ? 2.0 : 5.0))) + (k > 0.9 ? 0 : 0.15);
        double bulge = width * Math.sin(h * Math.PI * 0.5) * (1 - 0.06 * h * h);
        double sheer = Math.max(0, Math.abs(k) - 0.6) * (k > 0 ? 2.2 : 3.0);
        return v(side * bulge, -3.6 + h * (3.6 + sheer), k * 9);
    }

    /** Палуба на уровне y=0, нос смотрит в +Z. */
    static void ship(Paint p, float t) {
        for (int i = 0; i < 24; i++) {
            double a = -1 + i / 12.0, b = -1 + (i + 1) / 12.0;
            for (int h = 0; h < 8; h++) for (int side : new int[]{-1, 1}) { // доски обшивки
                int color = h == 6 ? 0x2A1A10 : h == 7 ? 0xB8893A : h % 2 == 0 ? 0x6E4524 : 0x5A3618;
                p.quad(hull(a, h / 8.0, side), hull(b, h / 8.0, side), hull(b, (h + 1) / 8.0, side), hull(a, (h + 1) / 8.0, side), color, 255);
            }
            Vec3d l = hull(a, 1, -1), l2 = hull(b, 1, -1), r = hull(a, 1, 1), r2 = hull(b, 1, 1);
            for (int plank = 0; plank < 6; plank++) { // настил
                double u = plank / 6.0, w = (plank + 1) / 6.0;
                p.quad(v(l.x + (r.x - l.x) * u, 0, l.z), v(l2.x + (r2.x - l2.x) * u, 0, l2.z),
                        v(l2.x + (r2.x - l2.x) * w, 0, l2.z), v(l.x + (r.x - l.x) * w, 0, l.z), plank % 2 == 0 ? 0x9A6B3C : 0x855A30, 255);
            }
            for (int side : new int[]{-1, 1}) { // фальшборт с перилами
                Vec3d q = hull(a, 1, side), q2 = hull(b, 1, side);
                p.tube(q, q.add(0, 0.85, 0), 0.07, 0.07, 6, 0x8A5A30, 255, false);
                p.tube(q.add(0, 0.9, 0), q2.add(0, 0.9, 0), 0.11, 0.11, 6, 0xC0924A, 255, false);
            }
        }
        for (int i = 0; i < 4; i++) for (int side : new int[]{-1, 1}) { // пушки и порты
            Vec3d q = hull(-0.5 + i * 0.33, 0.62, side);
            p.box(q.x, q.y, q.z, 0.14, 0.62, 0.7, 0x1A100A);
            p.tube(q, q.add(side * 0.9, 0, 0), 0.19, 0.14, 8, 0x2C2C34, 255, false);
        }
        double[][] masts = {{-2.2, 12.5}, {7.6, 10}};
        for (double[] mast : masts) {
            double z = mast[0], high = mast[1];
            p.tube(v(0, 0, z), v(0, high, z), 0.27, 0.13, 10, 0x5A3A1C, 255, false);
            p.tube(v(0, high * 0.74, z), v(0, high * 0.74 + 0.45, z), 0.75, 0.85, 10, 0x6E4524, 255, false);
            for (int sail = 0; sail < 2; sail++) {
                double top = high * (sail == 0 ? 0.68 : 0.96), height = high * (sail == 0 ? 0.42 : 0.19), half = sail == 0 ? 3.9 : 2.5;
                p.tube(v(-half - 0.2, top, z + 0.3), v(half + 0.2, top, z + 0.3), 0.1, 0.1, 8, 0x4A2E17, 255, false);
                for (int x = 0; x < 8; x++) for (int y = 0; y < 5; y++) { // надутый парус
                    Vec3d[] q = new Vec3d[4];
                    for (int c = 0; c < 4; c++) {
                        double u = (x + (c == 1 || c == 2 ? 1 : 0)) / 8.0, w = (y + (c >= 2 ? 1 : 0)) / 5.0;
                        double puff = Math.sin(u * Math.PI) * Math.sin(w * Math.PI * 0.85 + 0.2) * (1.3 + 0.15 * Math.sin(t * 0.14 + u * 5));
                        q[c] = v((u - 0.5) * 2 * half * (0.86 + 0.14 * w), top - w * height, z + 0.3 + puff);
                    }
                    p.quad(q[0], q[1], q[2], q[3], y == 2 ? 0x8A1422 : 0xD8CFB8, 255);
                }
            }
            for (int side : new int[]{-1, 1}) for (int i = 0; i < 3; i++) // ванты
                p.tube(v(0, high * 0.74, z), v(side * 3.2, 0.9, z - 1.2 + i * 0.7), 0.025, 0.025, 4, 0x20180F, 255, false);
        }
        for (int i = 0; i < 8; i++) { // чёрный флаг
            double a = i * 0.28, wave = Math.sin(t * 0.3 - i * 0.8) * 0.25, next = Math.sin(t * 0.3 - (i + 1) * 0.8) * 0.25;
            p.quad(v(wave, 13.5, -2.2 - a), v(next, 13.5, -2.48 - a), v(next, 12.4, -2.48 - a), v(wave, 12.4, -2.2 - a), 0x101014, 255);
        }
        p.ball(v(0, 13.0, -2.9), 0.28, 0.28, 0.1, 0xEDEDED, 255, false);
        p.tube(v(0, 1.0, 8.6), v(0, 3.0, 12.2), 0.18, 0.06, 8, 0x5A3A1C, 255, false); // бушприт
        p.box(0, 0.85, -7.6, 4.2, 1.7, 2.2, 0x6E4524);                                // кормовая каюта
        p.box(0, 1.78, -7.6, 4.6, 0.18, 2.5, 0xB8893A);
        for (int i = -1; i <= 1; i++) p.box(i * 1.2, 1.0, -6.47, 0.55, 0.65, 0.06, 0xFFC850);
        p.ring(v(0, 2.7, -7.0), 0.55, 0.06, Math.PI / 2, 0, 0x8A5A30, 255);           // штурвал
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            p.tube(v(0, 2.7, -7.0), v(Math.cos(a) * 0.75, 2.7 + Math.sin(a) * 0.75, -7.0), 0.035, 0.035, 5, 0x8A5A30, 255, false);
        }
        for (int side : new int[]{-1, 1}) { // фонари
            p.tube(v(side * 2.0, 1.8, -8.5), v(side * 2.0, 2.9, -8.5), 0.05, 0.05, 6, 0x222228, 255, false);
            p.ball(v(side * 2.0, 3.1, -8.5), 0.22, 0.28, 0.22, 0xFFD060, 255, true);
            p.ball(v(side * 2.0, 3.1, -8.5), 0.55, 0.6, 0.55, 0xFFB030, 50, true);
        }
    }

    /** Сплошная волнующаяся вода. */
    static void sea(Paint p, double level, float t) {
        for (int x = -18; x < 18; x++) for (int z = -18; z < 18; z++) {
            Vec3d a = wave(x, z, level, t), b = wave(x + 1, z, level, t), c = wave(x + 1, z + 1, level, t), d = wave(x, z + 1, level, t);
            double crest = (a.y + c.y) / 2 - level;
            p.quad(a, b, c, d, Paint.mix(0x0B2A5E, 0x2E7AB8, crest * 0.9 + 0.3), 255);
            if (crest > 0.55) p.glow(a.add(0, 0.05, 0), b.add(0, 0.05, 0), c.add(0, 0.05, 0), d.add(0, 0.05, 0), 0xDDF2FF, 110);
        }
    }
    private static Vec3d wave(int x, int z, double level, float t) {
        double px = x * 2.2, pz = z * 2.2;
        return v(px, level + Math.sin(px * 0.35 + t * 0.11) * 0.5 + Math.cos(pz * 0.28 + t * 0.085) * 0.45, pz);
    }
}
