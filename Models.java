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
