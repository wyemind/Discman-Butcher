package discman.client;

import discman.Skills;
import discman.Skills2;
import net.minecraft.util.math.Vec3d;

final class SawFinishFx {
    private static final Vec3d UP = new Vec3d(0, 1, 0);
    private SawFinishFx() {}

    static void render(Paint p, Vec3d camera, int disc, float height, float age, int seed) {
        double t = Math.min(1, age / 26.0);
        double size = Math.max(.60, Math.min(1.7, height / 1.5));
        double push = 1 - (1 - t) * (1 - t) * (1 - t);
        int alpha = (int) (242 * (1 - t) * (1 - t * .6));
        if (alpha <= 0) return;
        switch (disc) {
            case Skills.AMETHYST -> prism(p, camera, size, t, push, alpha, seed);
            case Skills2.DIAMOND -> frost(p, camera, size, t, push, alpha, seed);
            case Skills.GOLD -> coins(p, camera, size, t, push, alpha, seed);
            case Skills2.NETHERITE -> flare(p, camera, size, t, push, alpha, seed);
            case Skills2.LAPIS -> wave(p, camera, size, t, push, alpha);
            case Skills2.EMERALD -> bloom(p, camera, size, t, push, alpha, seed);
        }
    }

    private static void prism(Paint p, Vec3d camera, double s, double t, double push, int a, int seed) {
        AbilityLight.disc(p, Vec3d.ZERO, camera, s * (1 + push), 0xA170FF, a / 3);
        for (int i = 0; i < 10; i++) {
            Vec3d direction = radial(i * 2.399 + seed * .34 + t * .95);
            Vec3d across = UP.crossProduct(direction);
            Vec3d center = direction.multiply(s * ((.18 + .115 * (i % 3)) + push * 1.25))
                    .add(0, s * (.20 + Math.sin(i * 2.3) * .52 + push * .34), 0);
            Vec3d rise = UP.multiply(s * (.23 + .035 * (i % 3))).add(direction.multiply(s * .23));
            Vec3d side = across.multiply(s * .14);
            p.add(center.subtract(rise), center.add(side), center.add(rise), center.subtract(side),
                    0x753CED, i % 2 == 0 ? 0xE2B1FF : 0xA994FF, a / 2, a);
            p.tube(center.subtract(rise), center.add(rise), s * .013, 0, 4, 0xDCBCFF, a, true);
            Vec3d origin = center.multiply(.43);
            p.ribbon(origin, center, across.multiply(.024), across.multiply(.05), 0x9C53FF, 0x5935AD, 0, a * 2 / 3);
        }
    }

    private static void frost(Paint p, Vec3d camera, double s, double t, double push, int a, int seed) {
        Vec3d ground = new Vec3d(0, -.43 * s, 0);
        for (int i = 0; i < 8; i++) {
            Vec3d radial = radial(i * Math.PI / 4 + seed * .17);
            Vec3d root = ground.add(radial.multiply(s * (.23 + .85 * push)));
            Vec3d tip = root.add(radial.multiply(s * (.22 + push * .59)))
                    .add(0, s * (.59 + (i % 3) * .26) * (.28 + Math.min(1, t * 9) * .72), 0);
            IceCrystal.draw(p, root, tip, s * (.10 + .032 * (i % 2)), seed + i, a * 5 / 6);
            Vec3d edge = root.add(radial.multiply(.39 * s)).add(UP.multiply(.15 * s));
            p.tube(root, edge, .024 * s, 0, 4, 0xBFF8FF, a / 2, true);
        }
        AbilityLight.disc(p, ground.add(0, .13, 0), camera, s * (1 + push * .66), 0x8DE4FF, a / 4);
    }

    private static void coins(Paint p, Vec3d camera, double s, double t, double push, int a, int seed) {
        for (int i = 0; i < 11; i++) {
            Vec3d out = radial(i * 2.399 + seed * .12 + t * .52);
            double distance = s * (.30 + push * (i % 3 * .32 + .75));
            Vec3d center = out.multiply(distance).add(0, s * (.4 + push * .85 - t * t * 1.1 + (i % 4) * .11), 0);
            Vec3d across = UP.crossProduct(radial(i * 1.9 + t * 11)).multiply(s * (.095 + .023 * (i % 2)));
            Vec3d up = UP.multiply(s * .123);
            Vec3d last = center.add(across);
            for (int k = 1; k <= 8; k++) {
                double angle = k * Math.PI / 4;
                Vec3d next = center.add(across.multiply(Math.cos(angle))).add(up.multiply(Math.sin(angle)));
                p.add(center, center, next, last, 0xB47318, k % 3 == 0 ? 0xFFF0A2 : 0xFFC845, a, a);
                p.tube(last, next, .012 * s, .012 * s, 4, 0xFFE59B, a, true);
                last = next;
            }
        }
        AbilityLight.disc(p, new Vec3d(0, s * .2, 0), camera, s * (1 + push), 0xFFCA61, a / 3);
    }

    private static void flare(Paint p, Vec3d camera, double s, double t, double push, int a, int seed) {
        for (int i = 0; i < 9; i++) {
            Vec3d outward = radial(i * 2.4 + seed * .11 + t * .85);
            Vec3d sideways = UP.crossProduct(outward);
            Vec3d root = outward.multiply(s * (.14 + push * .62)).add(0, -.45 * s, 0);
            Vec3d last = root;
            for (int k = 1; k <= 7; k++) {
                double f = k / 7.0;
                Vec3d next = root.add(outward.multiply(s * f * (.22 + push * .48)))
                        .add(sideways.multiply(Math.sin(f * 3.6 + i + t * 10) * f * s * .35))
                        .add(0, f * (1.1 + (i % 3) * .21) * s, 0);
                Vec3d side = next.subtract(last).crossProduct(camera.subtract(last)).normalize();
                double width = s * .26 * (1 - f * .93);
                int heat = Paint.mix(0xFFD570, 0xFF5826, f);
                p.ribbon(last, next, side.multiply(width * 1.22), side.multiply(width), heat, 0xCB2031,
                        (int) (a * (1 - f * .83)), (int) (a * (1 - f * .96)));
                last = next;
            }
        }
        AbilityLight.disc(p, Vec3d.ZERO, camera, s * (1 + push), 0xFF632B, a / 3);
    }

    private static void wave(Paint p, Vec3d camera, double s, double t, double push, int a) {
        for (int i = 0; i < 3; i++) {
            double radius = s * (.29 + push * 1.49 - i * .12);
            double start = i * 2.11 + t * .76;
            Vec3d last = radial(start).multiply(radius).add(0, -.42 * s, 0);
            for (int k = 1; k <= 13; k++) {
                double f = k / 13.0;
                double arch = Math.sin(Math.PI * f);
                Vec3d radial = radial(start + f * 2.23);
                Vec3d at = radial.multiply(radius + s * .24 * arch)
                        .add(0, s * (-.42 + arch * (.34 + .55 * push)), 0);
                Vec3d curl = radial.multiply(-.20 * s * arch).add(0, .28 * s * arch, 0);
                p.ribbon(last, at, curl, curl, 0x5DD9FF, 0x1762B7, a * 2 / 3, (int) (a * arch));
                if (k % 3 == 1) p.tube(at, at.add(curl.multiply(.78)), .024 * s, 0, 4, 0xADEFFF, a / 2, true);
                last = at;
            }
        }
        AbilityLight.disc(p, Vec3d.ZERO, camera, s * (1.1 + push * 1.2), 0x42DBFF, a / 4);
    }

    private static void bloom(Paint p, Vec3d camera, double s, double t, double push, int a, int seed) {
        for (int i = 0; i < 6; i++) {
            Vec3d last = new Vec3d(0, -.48 * s, 0);
            double phase = i * Math.PI / 3 + seed * .18;
            for (int k = 1; k <= 9; k++) {
                double f = k / 9.0;
                Vec3d direction = radial(phase + f * 1.26 + t);
                Vec3d at = direction.multiply(s * f * (.48 + push * 1.13))
                        .add(0, s * (-.48 + Math.sin(f * 1.43) * (1 + i % 2 * .21) * push), 0);
                p.tube(last, at, s * (.038 - .018 * f), s * (.032 - .018 * f), 5, 0x439747, a * 3 / 4, true);
                if (k % 2 == 0 || k == 9) {
                    Vec3d axis = UP.crossProduct(direction).multiply(s * .21);
                    Vec3d leaf = direction.multiply(s * .34).add(0, s * .19, 0);
                    if (k % 3 == 0) axis = axis.negate();
                    p.add(at, at.add(leaf.multiply(.42)).add(axis), at.add(leaf), at.add(leaf.multiply(.44)).subtract(axis),
                            0x427B49, 0x9BFFC5, a / 2, a);
                }
                last = at;
            }
        }
        AbilityLight.disc(p, new Vec3d(0, .2 * s, 0), camera, s * (1.1 + push), 0x56E78F, a / 4);
    }

    private static Vec3d radial(double angle) { return new Vec3d(Math.cos(angle), 0, Math.sin(angle)); }
}
