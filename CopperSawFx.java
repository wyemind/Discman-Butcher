package discman.client;

import java.util.Random;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

final class CopperSawFx {
    private static final Vec3d UP = new Vec3d(0, 1, 0);

    private CopperSawFx() {}

    static void wake(Paint paint, Vec3d camera, Vec3d end, float age) {
        double fade = Math.max(0, 1 - age / 10f);
        if (fade <= 0) return;
        Vec3d across = end.crossProduct(UP).normalize().multiply(.11);
        Vec3d previous = Vec3d.ZERO;
        for (int i = 1; i <= 5; i++) {
            double f = i / 5.0;
            Vec3d next = end.multiply(f).add(across.multiply(Math.sin(i * 3.48) * Math.sin(f * Math.PI)));
            streak(paint, camera, previous, next, .039 * fade, (int) (175 * fade));
            previous = next;
        }
    }

    static void render(Paint paint, Vec3d camera, Vec3d forward, float height, float age, int seed, boolean finish) {
        float fade = MathHelper.clamp(1 - age / (finish ? 19f : 9f), 0, 1);
        if (fade <= 0) return;
        Vec3d side = UP.crossProduct(forward);
        double size = MathHelper.clamp(height / 1.8, .48, 1.8);
        Random pattern = new Random(seed * 7151L);
        if (finish) {
            double spread = size * (.56 + .75 * Math.min(1, age / 7f));
            for (int i = 0; i < 7; i++) {
                double angle = i * 2.40 + pattern.nextDouble() * .52;
                Vec3d radial = new Vec3d(Math.cos(angle), 0, Math.sin(angle));
                Vec3d end = radial.multiply(spread * (.72 + pattern.nextDouble() * .7))
                        .add(0, (i % 3 == 0 ? 1.1 : -.28 + pattern.nextDouble() * .9) * size, 0);
                bolt(paint, camera, Vec3d.ZERO, end, size * .29, .039 * size, fade, age, seed + i * 31);
            }
            AbilityLight.disc(paint, Vec3d.ZERO, camera, spread * .9, 0x7FCCFF, (int) (107 * fade * fade));
        } else {
            // Short arcs bridge the near side of the target and its opposite edges.
            Vec3d contact = forward.multiply(-.47 * size).add(side.multiply(-.22 * size));
            for (int i = 0; i < 3; i++) {
                double sign = i == 1 ? -1 : 1;
                Vec3d end = side.multiply(sign * size * (.46 + i * .12))
                        .add(forward.multiply(.26 * size)).add(0, (.66 - i * .60) * size, 0);
                bolt(paint, camera, contact, end, size * .22, .028 * size, fade, age, seed + i * 31);
            }
            AbilityLight.disc(paint, contact, camera, .36 * size, 0xBCE7FF, (int) (99 * fade * fade));
        }
    }

    private static void bolt(Paint paint, Vec3d camera, Vec3d start, Vec3d end, double bend, double width,
                             double fade, float age, int seed) {
        Random random = new Random(seed * 4369L + (long) (age / 2.3) * 157);
        Vec3d axis = end.subtract(start).normalize();
        Vec3d side = axis.crossProduct(UP).normalize();
        Vec3d normal = axis.crossProduct(side);
        Vec3d previous = start;
        int segments = 7;
        for (int i = 1; i <= segments; i++) {
            double t = i / (double) segments;
            double jitter = Math.sin(Math.PI * t) * bend;
            Vec3d next = start.lerp(end, t).add(side.multiply((random.nextDouble() - .5) * 2 * jitter))
                    .add(normal.multiply((random.nextDouble() - .5) * 1.8 * jitter));
            double flicker = .66 + .34 * Math.sin(age * 2.1 + i * 1.6 + seed);
            int alpha = (int) (247 * fade * (.65 + .35 * flicker));
            streak(paint, camera, previous, next, width * (1 - t * .73), alpha);
            if (i == 3 || i == 5) {
                Vec3d fork = next.add(side.multiply(bend * (i == 3 ? 1.05 : -1.35))).add(axis.multiply(bend * .86));
                Vec3d tip = fork.add(normal.multiply(bend * .67)).add(axis.multiply(bend * .98));
                streak(paint, camera, next, fork, width * .45, alpha * 2 / 3);
                streak(paint, camera, fork, tip, width * .25, alpha / 3);
            }
            previous = next;
        }
    }

    private static void streak(Paint paint, Vec3d camera, Vec3d a, Vec3d b, double width, int alpha) {
        Vec3d across = b.subtract(a).crossProduct(camera.subtract(a)).normalize();
        if (across.lengthSquared() < .001) across = new Vec3d(1, 0, 0);
        paint.ribbon(a, b, across.multiply(width * 3.5), across.multiply(width * 2.8), 0x7BCBFF, 0x514EFF,
                alpha / 2, alpha / 2);
        paint.ribbon(a, b, across.multiply(width), across.multiply(width * .86), 0xF5FAFF, 0x80DFFF, alpha, alpha * 4 / 5);
    }
}
