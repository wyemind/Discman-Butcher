package discman.client;

import java.util.Random;
import net.minecraft.util.math.Vec3d;

/** Атмосферные эффекты, нарисованные геометрией. */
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

    /** Борт корабля: точка обшивки. k вдоль корпуса (-1 корма, 1 нос), h от киля (0) до палубы (1). */
    private static Vec3d hull(double k, double h, int side) {
        double width = 3.3 * Math.sqrt(Math.max(0, 1 - Math.pow(Math.abs(k), k > 0 ? 2.0 : 5.0))) + (k > 0.9 ? 0 : 0.15);
        double bulge = width * Math.sin(h * Math.PI * 0.5) * (1 - 0.06 * h * h);
        double sheer = Math.max(0, Math.abs(k) - 0.68) * (k > 0 ? 1.1 : 0.75);
        return v(side * bulge, -3.6 + h * (3.6 + sheer), k * 9);
    }

    /** Палуба на уровне y=0, нос смотрит в +Z. */
    static void hull(Paint p) {
        for (int i = 0; i < 24; i++) {
            double a = -1 + i / 12.0, b = -1 + (i + 1) / 12.0;
            for (int h = 0; h < 8; h++) for (int side : new int[]{-1, 1}) { // доски обшивки
                int color = h == 6 ? 0x2A1A10 : h == 7 ? 0xB8893A : h % 2 == 0 ? 0x6E4524 : 0x5A3618;
                p.quad(hull(a, h / 8.0, side), hull(b, h / 8.0, side), hull(b, (h + 1) / 8.0, side), hull(a, (h + 1) / 8.0, side), color, 255);
            }
            Vec3d l = hull(a, 1, -1), l2 = hull(b, 1, -1), r = hull(a, 1, 1), r2 = hull(b, 1, 1);
            for (int plank = 0; plank < 6; plank++) { // настил
                double u = plank / 6.0, w = (plank + 1) / 6.0;
                p.quad(v(l.x + (r.x - l.x) * u, l.y, l.z), v(l2.x + (r2.x - l2.x) * u, l2.y, l2.z),
                        v(l2.x + (r2.x - l2.x) * w, l2.y, l2.z), v(l.x + (r.x - l.x) * w, l.y, l.z), plank % 2 == 0 ? 0x9A6B3C : 0x855A30, 255);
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
        p.box(0, 0.80, -7.3, 3.6, 1.5, 2.5, 0x664028);
        p.box(0, 1.62, -7.3, 4.1, 0.17, 2.7, 0x43332C);
        for (int side : new int[]{-1, 1}) {
            Vec3d lantern = v(side * 1.67, 1.98, -6.0);
            p.box(lantern.x, lantern.y, lantern.z, 0.27, 0.39, 0.27, 0xFFBD68);
            p.halo(lantern, 0.59, 0xFFC677, 35);
        }
    }

    static void sea(Paint p, double level, float t) {
        int edge = 18, count = 2 * edge + 1;
        Vec3d[][] surface = new Vec3d[count][count];
        int[][] shades = new int[count][count];
        for (int x = 0; x < count; x++) for (int z = 0; z < count; z++) {
            double px = (x - edge) * 2.2, pz = (z - edge) * 2.2;
            double chop = Math.sin(px * .35 + t * .11) * .50 + Math.cos(pz * .28 + t * .085) * .45
                    + Math.sin(px * .42 + pz * .27 - t * .13) * .13;
            double distance = Math.max(Math.abs(px), Math.abs(pz));
            double spray = Math.max(0, (chop - .61) * 1.35);
            int water = Paint.mix(0x0B2340, 0x2B5B79, .37 + chop * .47);
            shades[x][z] = Paint.mix(Paint.mix(water, 0xB3C9D6, spray), 0x52667C, (distance - 21) / 25);
            surface[x][z] = v(px, level + chop, pz);
        }
        for (int x = 0; x < count - 1; x++) for (int z = 0; z < count - 1; z++) {
            p.quad4(surface[x][z], surface[x + 1][z], surface[x + 1][z + 1], surface[x][z + 1],
                    shades[x][z], shades[x + 1][z], shades[x + 1][z + 1], shades[x][z + 1], 255);
        }
    }
}
