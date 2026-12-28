package discman.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.math.Vec3d;

final class IcePrison {
    private static final int IMPACT = 215;
    private IcePrison() {}

    static void render(Paint p, Vec3d center, Vec3d camera, float t) {
        if (t <= 105) return;
        List<Shard> shards = new ArrayList<>();
        boolean shattered = t >= IMPACT;
        double age = (t - IMPACT) / 15;
        for (int i = 0; i < (shattered ? 26 : 15); i++) {
            double angle = i * 2.399963;
            Vec3d radial = new Vec3d(Math.cos(angle), 0, Math.sin(angle));
            if (shattered) {
                double travel = 0.62 + age * (2.5 + (i % 6) * 0.62);
                Vec3d start = center.add(radial.multiply(travel)).add(0, 0.65 + age * (1.7 + i % 4) - age * age, 0);
                Vec3d tip = start.add(radial.multiply(0.28 + i % 4 * 0.09)).add(0, 0.48 - 0.8 * age, 0);
                shards.add(new Shard(start, tip, 0.10 + i % 3 * 0.044, i, (int) (125 * Math.max(0, 1 - age))));
            } else {
                double delay = 105 + i * 3;
                double growth = Math.max(0, Math.min(1, (t - delay) / (20 + i % 4 * 4)));
                growth = 1 - Math.pow(1 - growth, 2.3);
                if (growth < 0.03) continue;
                double distance = 0.65 + (i % 4) * 0.24;
                double height = (i == 0 ? 3.64 : 1.18 + i % 6 * 0.36) * growth;
                Vec3d foot = center.add(radial.multiply(distance)).add(0, 0.02, 0);
                Vec3d tip = foot.subtract(radial.multiply(height * (i % 4 == 2 ? -0.56 : 0.38)))
                        .add(0, height, 0);
                shards.add(new Shard(foot, tip, (0.25 + i % 4 * 0.084) * growth, i, 115));
            }
        }
        shards.sort(Comparator.comparingDouble((Shard shard) -> shard.base.squaredDistanceTo(camera)).reversed());
        for (Shard shard : shards) draw(p, shard);
        if (!shattered) {
            double frost = Math.min(1, (t - 105) / 75.0);
            p.ring(center.add(0, 0.07, 0), 0.55 + frost * 1.57, 0.033, 0, 0, 0xC0F9FF, 154);
            p.ring(center.add(0, 0.10, 0), 0.75 + frost * 1.84, 0.018, 0, 0, 0x6CE1FF, 117);
        } else {
            p.ring(center.add(0, 0.24, 0), 0.9 + age * 5, 0.06, 0, 0, 0xE2FBFF,
                    (int) (225 * Math.max(0, 1 - age)));
            AbilityLight.disc(p, center.add(0, 1.05, 0), camera, 1.1 + age * 2, 0xD4FBFF,
                    (int) (180 * Math.pow(Math.max(0, 1 - age), 3)));
        }
    }

    private record Shard(Vec3d base, Vec3d tip, double width, int seed, int opacity) {}

    private static void draw(Paint p, Shard s) {
        Vec3d axis = s.tip.subtract(s.base).normalize();
        if (axis.lengthSquared() < 0.01 || s.opacity <= 0) return;
        Vec3d u = axis.crossProduct(Math.abs(axis.y) > 0.9 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize();
        Vec3d v = axis.crossProduct(u);
        Vec3d waist = s.base.lerp(s.tip, 0.54 + 0.045 * (s.seed % 4));
        Vec3d[] foot = new Vec3d[6], rim = new Vec3d[6];
        for (int i = 0; i < rim.length; i++) {
            double a = i * Math.PI / 3 + s.seed * 0.59;
            Vec3d offset = u.multiply(Math.cos(a) * s.width).add(v.multiply(Math.sin(a) * s.width));
            foot[i] = s.base.add(offset.multiply(0.55));
            rim[i] = waist.add(offset).add(axis.multiply((i % 3 - 1) * s.width * 0.38));
        }
        int[] glass = {0x439BDB, 0x8DE2F0, 0xBDF5FF, 0x489FDC, 0x9679EE, 0x90DCF6};
        for (int i = 0; i < rim.length; i++) {
            int j = (i + 1) % rim.length;
            int color = glass[(i + s.seed) % glass.length];
            p.add(foot[i], foot[j], rim[j], rim[i], 0x527FBA, color, s.opacity * 2 / 3, s.opacity);
            p.add(rim[i], rim[j], s.tip, s.tip, color, 0xDDFBFF, s.opacity, s.opacity * 4 / 5);
            if ((i + s.seed) % 3 == 0) {
                p.tube(foot[i], rim[i], s.width * 0.047, s.width * 0.035, 4, 0xADEEFF, s.opacity, true);
                p.tube(rim[i], s.tip, s.width * 0.04, 0, 4, 0xE5FCFF, s.opacity, true);
            }
        }
    }
}
