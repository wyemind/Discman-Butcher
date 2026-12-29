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
        for (Shard shard : shards)
            IceCrystal.draw(p, shard.base, shard.tip, shard.width, shard.seed, shard.opacity);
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
}
