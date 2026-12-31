package discman.client;

import java.util.Random;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

final class CopperDashFx {
    private CopperDashFx() {}

    static void trail(Paint paint, Vec3d forward, Vec3d camera, double length, float time, int seed) {
        double charge = MathHelper.clamp((18 - time) / 14.0, 0, 1);
        if (length <= 0.1 || charge <= 0) return;
        Vec3d side = new Vec3d(-forward.z, 0, forward.x);
        Vec3d end = forward.multiply(length);
        Random random = new Random(seed * 1193L + (int) (time / 3) * 71L);
        for (int strand = 0; strand < 3; strand++) {
            Vec3d last = Vec3d.ZERO;
            int segments = MathHelper.clamp((int) Math.ceil(length * 2.0), 3, 21);
            for (int step = 1; step <= segments; step++) {
                double f = step / (double) segments;
                double spread = Math.sin(f * Math.PI) * charge;
                double stagger = (strand - 1) * 0.36 + (random.nextDouble() - 0.5) * 0.54;
                Vec3d next = forward.multiply(f * length).add(side.multiply(stagger * spread))
                        .add(0, (random.nextDouble() - 0.44) * 0.84 * spread, 0);
                double width = (strand == 1 ? 0.048 : 0.028) * charge;
                arc(paint, last, next, width, charge);
                if (spread > 0.3 && (step + strand * 2) % 4 == 0) {
                    double sign = stagger < 0 ? -1 : 1;
                    Vec3d branch = next.add(side.multiply(sign * (0.27 + spread * 0.74)))
                            .add(forward.multiply(0.27)).add(0, (random.nextDouble() - 0.4) * 0.9, 0);
                    arc(paint, next, branch, width * 0.58, charge * 0.72);
                }
                last = next;
            }
        }
        double expansion = 0.4 + Math.min(time, 15) * 0.093;
        for (int i = 0; i < 7; i++) {
            double angle = i * Math.PI * 2 / 7 + time * 0.024;
            Vec3d radial = side.multiply(Math.cos(angle)).add(forward.multiply(Math.sin(angle)));
            Vec3d foot = end.add(radial.multiply(expansion));
            Vec3d crest = foot.add(radial.multiply(0.16)).add(0, 0.38 + (i % 3) * 0.12, 0);
            Vec3d tip = crest.add(radial.multiply(0.25)).add(0, 0.16 * (i % 2), 0);
            arc(paint, end.lerp(foot, 0.58), foot, 0.025 * charge, charge);
            arc(paint, foot, crest, 0.020 * charge, charge);
            arc(paint, crest, tip, 0.016 * charge, charge * 0.55);
        }
        AbilityLight.disc(paint, end, camera, 0.51 + expansion * 0.2, 0xA6ECFF, (int) (88 * charge));
    }

    static void strike(Paint paint, Vec3d camera, float time, int seed) {
        double charge = MathHelper.clamp((12 - time) / 9.0, 0, 1);
        if (charge <= 0) return;
        Random random = new Random(seed * 9817L + (int) (time / 2) * 59L);
        Vec3d contact = new Vec3d(0, 0.14, 0);
        Vec3d last = contact;
        for (int step = 1; step <= 8; step++) {
            Vec3d next = new Vec3d((random.nextDouble() - 0.5) * 0.97, step * 0.59,
                    (random.nextDouble() - 0.5) * 0.97);
            arc(paint, last, next, (0.051 - step * 0.003) * charge, charge);
            if (step % 2 == 0) {
                Vec3d branch = next.add(random.nextDouble() - 0.5, 0.5, random.nextDouble() - 0.5);
                arc(paint, next, branch, 0.020 * charge, charge * 0.74);
            }
            last = next;
        }
        AbilityLight.disc(paint, contact, camera, 0.65, 0xA3E5FF, (int) (98 * charge));
    }

    private static void arc(Paint paint, Vec3d from, Vec3d to, double width, double opacity) {
        paint.tube(from, to, width * 2.45, width * 2.45, 5, 0x4FAAFF, (int) (82 * opacity), true);
        paint.tube(from, to, width, width, 5, 0xE1F7FF, (int) (243 * opacity), true);
    }
}
