package discman.client;

import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

final class ReworkedEffects {
    private static final Identifier WATER = new Identifier("discman", "textures/effect/water_crest.png");
    private static final Identifier PLASMA = new Identifier("discman", "textures/effect/solar_plasma.png");
    private static final Vec3d UP = new Vec3d(0, 1, 0);

    private ReworkedEffects() {}

    static void waterSlash(Paint p, Vec3d forward, float age) {
        double fade = clamp((17 - age) / 10);
        if (fade <= 0) return;
        Vec3d right = UP.crossProduct(forward);
        int alpha = (int) (242 * fade);
        final int samples = 28;
        for (int i = 0; i < samples; i++) {
            double a = 2.0 * i / samples - 1, b = 2.0 * (i + 1) / samples - 1;
            Vec3d edgeA = waterPoint(right, forward, a, age), edgeB = waterPoint(right, forward, b, age);
            Vec3d wakeA = edgeA.subtract(forward.multiply(.57 * (1 - a * a))).add(0, -.57 * (1 - a * a), 0);
            Vec3d wakeB = edgeB.subtract(forward.multiply(.57 * (1 - b * b))).add(0, -.57 * (1 - b * b), 0);
            p.textureQuad(WATER, true, edgeA, edgeB, wakeB, wakeA,
                    i / (float) samples, 0, (i + 1f) / samples, 1, 0xFFFFFF, alpha);
            p.ribbon(edgeA, edgeB, UP.multiply(.065 * (1 - a * a)), UP.multiply(.065 * (1 - b * b)),
                    0xBBFAFF, 0x289EF4, (int) (alpha * (1 - a * a)), (int) (alpha * (1 - b * b)));
        }
        for (int i = 0; i < 10; i++) {
            double f = -.90 + i * .20;
            Vec3d origin = waterPoint(right, forward, f, age).subtract(forward.multiply(age * (.04 + .012 * (i % 3))));
            origin = origin.add(0, (.25 + i % 3 * .10) * Math.sin(age * .16 + i), 0);
            Vec3d streak = right.multiply(.094 + (i % 3) * .043).add(0, .035, 0);
            p.ribbon(origin, origin.subtract(forward.multiply(.27)), streak, Vec3d.ZERO,
                    0x99E9FF, 0x1775CB, alpha * 2 / 3, 0);
        }
    }

    private static Vec3d waterPoint(Vec3d right, Vec3d forward, double f, float age) {
        return right.multiply(f * (1.43 + age * .023))
                .add(forward.multiply(.45 - .70 * f * f))
                .add(0, .58 * f + .29 * (1 - f * f) + .07 * Math.sin(f * 9 + age * .55) * (1 - f * f), 0);
    }

    static void amethystFocus(Paint p, Vec3d meet, Vec3d forward, float time) {
        double open = clamp((time - 25) / 18), fade = clamp((100 - time) / 13);
        if (open <= 0 || fade <= 0) return;
        Vec3d right = UP.crossProduct(forward);
        int alpha = (int) (224 * open * fade);
        for (int i = 0; i < 7; i++) {
            double a = i * 2 * Math.PI / 7 + time * .067;
            Vec3d radial = right.multiply(Math.cos(a)).add(UP.multiply(Math.sin(a)));
            Vec3d tangent = forward.crossProduct(radial);
            double distance = 1.45 - .64 * clamp((time - 48) / 30);
            Vec3d center = meet.add(radial.multiply(distance * open)).add(forward.multiply(-.42 + Math.sin(a * 2) * .24));
            Vec3d root = center.subtract(radial.multiply(.26 * open));
            Vec3d tip = center.add(radial.multiply(.44 * open));
            Vec3d edgeA = center.add(tangent.multiply(.19 * open)), edgeB = center.subtract(tangent.multiply(.19 * open));
            Vec3d crest = center.add(forward.multiply(.12 * open));
            p.add(root, edgeA, tip, crest, 0x6C39BD, 0xE2B1FF, alpha / 2, alpha);
            p.add(root, crest, tip, edgeB, 0x5743AC, 0xBB82FB, alpha / 2, alpha * 3 / 4);
            p.ribbon(root, tip, tangent.multiply(.04), tangent.multiply(.012), 0xEDCCFF, 0x9951E6, alpha * 2 / 3, 0);
        }
    }

    static void solarImpact(Paint p, Vec3d camera, float age) {
        double flash = Math.exp(-age * .15);
        double fade = clamp(1 - age / 42);
        if (fade <= 0) return;
        Vec3d center = new Vec3d(0, 3.2 + age * .025, 0);
        Vec3d normal = camera.subtract(center).normalize();
        Vec3d right = UP.crossProduct(normal).normalize().multiply(4.0 + age * .18);
        if (right.lengthSquared() < .001) right = new Vec3d(4.0 + age * .18, 0, 0);
        Vec3d up = normal.crossProduct(right).multiply(.83);
        p.textureQuad(PLASMA, true, center.subtract(right).add(up), center.add(right).add(up),
                center.add(right).subtract(up), center.subtract(right).subtract(up),
                0, 0, 1, 1, 0xFFFFFF, (int) (255 * Math.max(flash, .81 * fade * fade)));
        double radius = .6 + age * .42;
        for (int i = 0; i < 44; i++) {
            double a = i * Math.PI / 22, b = (i + 1) * Math.PI / 22;
            Vec3d u = radial(a), v = radial(b);
            double ra = radius + Math.sin(a * 7 - age * .34) * .23;
            double rb = radius + Math.sin(b * 7 - age * .34) * .23;
            Vec3d edgeA = u.multiply(ra).add(0, .20 + .22 * fade, 0);
            Vec3d edgeB = v.multiply(rb).add(0, .20 + .22 * fade, 0);
            double width = .55 + 1.70 * fade;
            p.add(edgeA, edgeB, edgeB.subtract(v.multiply(width)).add(0, -.12, 0),
                    edgeA.subtract(u.multiply(width)).add(0, -.12, 0), 0xFFDB8C, 0xFF591A, (int) (250 * fade), 0);
        }
        for (int i = 0; i < 12; i++) {
            double size = (.68 + (i % 4) * .22) * fade;
            double a = i * 2.399 + age * .022;
            Vec3d out = radial(a);
            Vec3d side = UP.crossProduct(out);
            Vec3d at = out.multiply(.12 + age * (.19 + (i % 5) * .034)).add(0, .28, 0);
            Vec3d last = at;
            for (int k = 1; k <= 7; k++) {
                double f = k / 7.0;
                Vec3d next = at.add(out.multiply(f * (1.5 + .08 * age)))
                        .add(side.multiply(Math.sin(4 * f + age * .32 + i) * f * .56 * size))
                        .add(0, Math.sin(f * 1.9) * (2.6 + (i % 4) * .52) * size, 0);
                Vec3d width = next.subtract(last).crossProduct(camera.subtract(last)).normalize().multiply(size * (1 - f) * .68);
                p.ribbon(last, next, width.multiply(1.35), width,
                        Paint.mix(0xFFEB91, 0xFF481E, f), 0xCA2B24, (int) (181 * fade * (1.1 - f)), (int) (162 * fade * (1 - f)));
                last = next;
            }
        }
    }

    private static Vec3d radial(double a) { return new Vec3d(Math.cos(a), 0, Math.sin(a)); }
    private static double clamp(double value) { return Math.max(0, Math.min(1, value)); }
}
