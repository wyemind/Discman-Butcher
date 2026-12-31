package discman.client;

import discman.FxEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;

final class RecordVisuals {
    private static final Vec3d UP = new Vec3d(0, 1, 0);
    private static final double TURN = Math.PI * 2;

    private RecordVisuals() {}

    static void copper(FxEntity entity, Paint p, float t) {
        Vec3d dir = Vec3d.fromPolar(entity.aimPitch(), entity.aimYaw()).multiply(entity.length());
        Vec3d side = dir.crossProduct(UP).normalize();
        int count = MathHelper.clamp((int) Math.ceil(entity.length() * 1.45), 10, 78);
        Vec3d old = Vec3d.ZERO;
        double life = MathHelper.clamp((entity.life + 12 - t) / 10.0, .26, 1);
        for (int i = 1; i <= count; i++) {
            double q = i / (double) count, bell = Math.sin(q * Math.PI);
            double bend = Math.sin(i * 3.13 + t * .52) * .19 * bell;
            Vec3d next = dir.multiply(q).add(side.multiply(bend)).add(0, bell * (1.13 + .21 * Math.cos(i * 2.35 + t * .51)), 0);
            p.ribbon(old, next, side.multiply(.14), side.multiply(.13), 0xD5F9FF, 0x466EFF,
                    (int) (233 * life), (int) (226 * life));
            if (i % 5 == 0) {
                Vec3d tip = next.add(side.multiply(.32 * Math.sin(i + t * .32))).add(0, .23 * bell, 0);
                p.ribbon(next, tip, UP.multiply(.035), Vec3d.ZERO, 0x9FE6FF, 0x5369FE, 147, 0);
            }
            old = next;
        }
    }

    static void gold(FxEntity effect, Paint p, float t) {
        Vec3d end = Vec3d.fromPolar(effect.aimPitch(), effect.aimYaw()).multiply(effect.length());
        Vec3d side = end.crossProduct(UP).normalize().multiply(.69);
        double move = MathHelper.clamp(t / 12.0, 0, 1);
        double fade = MathHelper.clamp((24 - t) / 10.0, 0, 1);
        Vec3d tip = end.multiply(move).add(0, .26, 0);
        Vec3d before = end.multiply(Math.max(0, move - .27)).add(0, .065, 0);
        p.ribbon(before, tip, side, side.multiply(.74), 0xFFEAB3, 0xFFA53E, (int) (160 * fade), (int) (229 * fade));
        for (int i = 0; i < 9; i++) {
            double u = (move - i * .041);
            if (u < 0) break;
            Vec3d pos = end.multiply(u).add(side.multiply(.77 * Math.sin(i * 1.9))).add(0, .09 + .08 * (i % 3), 0);
            p.tube(pos, pos.add(0, .29 * fade, 0), .044, .002, 4, 0xFFD567, (int) (186 * fade), true);
        }
    }

    static void seal(Paint p, float t) {
        double f = MathHelper.clamp(t / 8.0, 0, 1);
        double fade = MathHelper.clamp((100 - t) / 14.0, 0, 1);
        double radius = 4 * (f * f * (3 - 2 * f));
        if (radius < .05) return;
        for (int i = 0; i < 18; i++) {
            double a = i * TURN / 18 + t * .002, b = a + TURN / 18;
            double sin = Math.sin(t * .045 + i * .72);
            Vec3d x = polar(a, radius, -.14), z = polar(b, radius, -.14);
            Vec3d peakX = polar(a + .049, radius * .972, .83 + (i % 4) * .21 + sin * .21);
            Vec3d peakZ = polar(b - .037, radius * .968, .63 + ((i + 1) % 4) * .25);
            p.add(x, z, peakZ, peakX, 0x8ADFFE, 0x9CF6FF, (int) (151 * fade), 0);
            if (i % 3 == 0) {
                Vec3d blade = polar(a, radius, -1.02 - i % 4 * .10);
                p.add(z, x, blade, blade.add(polar(a, .12, 0)), 0xB5F7FF, 0x509BCD, (int) (136 * fade), 0);
            }
            if (i % 2 == 0) {
                double offset = .30 + .18 * Math.sin(i * .91 + t * .12);
                Vec3d gem = polar(a + t * .01, radius * (.57 + i % 3 * .10), offset + Math.sin(i * .7) * 1.46);
                p.tube(gem.add(0, -.18, 0), gem, .002, .069, 4, 0x93E9FF, (int) (198 * fade), false);
                p.tube(gem, gem.add(.035, .21, 0), .069, .001, 4, 0xE2FCFF, (int) (218 * fade), false);
            }
        }
        p.ring(Vec3d.ZERO, radius * .996, .071, 0, t * .003, 0xB2FAFF, (int) (190 * fade));
    }

    static void current(FxEntity effect, Paint p, float t) {
        Vec3d dir = Vec3d.fromPolar(effect.aimPitch(), effect.aimYaw()).multiply(effect.length());
        Vec3d side = dir.crossProduct(UP).normalize();
        int waves = MathHelper.clamp((int) (effect.length() / 2.6), 3, 18);
        for (int i = 0; i < waves; i++) {
            double u = (t * .013 + i / (double) waves) % 1;
            double k = Math.min(1, Math.min(u * 15, (1 - u) * 12));
            Vec3d pos = dir.multiply(u).add(0, .18 + Math.sin(t * .11 + i) * .15, 0);
            Vec3d backward = dir.normalize().multiply(-Math.min(.95, effect.length() * u));
            for (int lane = -1; lane <= 1; lane++) {
                Vec3d root = pos.add(side.multiply(lane * .65 + Math.sin(i + t * .087) * .23));
                Vec3d middle = root.add(backward.multiply(.45)).add(side.multiply(.19));
                Vec3d end = root.add(backward).add(side.multiply(.33));
                p.ribbon(root, middle, side.multiply(.09), side.multiply(.30), 0x99F8EE, 0x257ED4,
                        (int) (128 * k), (int) (165 * k));
                p.ribbon(middle, end, side.multiply(.30), side.multiply(.14), 0x74DDF7, 0x2257B7,
                        (int) (165 * k), 0);
            }
        }
    }

    static void canopy(FxEntity effect, Paint p, float t) {
        boolean glide = effect.style() == 1;
        p.m.push();
        if (glide) {
            p.m.translate(0, 1.72 + Math.sin(t * .12) * .068, .05);
            p.m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-effect.aimYaw()));
            p.m.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(15 + effect.aimPitch() * -.17f));
            double deploy = MathHelper.clamp(t / 7.0, .12, 1);
            p.m.scale((float) deploy, 1, 1);
            for (int side : new int[]{-1, 1}) leaf(p, side, 1.58, .74, t);
        } else {
            double open = MathHelper.clamp(t / 6.0, 0, 1);
            double fade = MathHelper.clamp((26 - t) / 12.0, 0, 1);
            p.m.scale((float) (open * fade), 1, (float) (open * fade));
            p.m.translate(0, .14 + Math.sin(t * .26) * .14, 0);
            for (int i = 0; i < 3; i++) {
                p.m.push();
                p.m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(i * 120 + 19));
                leaf(p, 1, 1.39, .87, t);
                p.m.pop();
            }
        }
        p.m.pop();
    }

    private static void leaf(Paint p, int side, double length, double width, float t) {
        Vec3d spine = Vec3d.ZERO, front = Vec3d.ZERO, back = Vec3d.ZERO;
        for (int i = 1; i <= 11; i++) {
            double f = i / 11.0, spread = Math.pow(Math.sin(Math.PI * f), .77) * width;
            double wave = Math.sin(i * .93 + t * .15) * .05;
            Vec3d middle = new Vec3d(side * length * f, (.22 + wave) * Math.sin(f * Math.PI), -.12 * f);
            Vec3d rimFront = middle.add(0, -.12 * spread, spread), rimBack = middle.add(0, -.19 * spread, -spread * .8);
            int vein = i % 3 == 0 ? 0xA6EB7B : 0x85CB63;
            p.quad4(spine, middle, rimFront, front, 0x54AC5C, vein, 0x2F795D, 0x38976B, 255);
            p.quad4(back, rimBack, middle, spine, 0x3B8561, 0x63AD63, 0xA0D66C, 0x68B260, 255);
            if (i % 2 == 0) {
                p.tube(middle, rimFront.lerp(front, .28), .013, .003, 4, 0xB3E08B, 255, false);
                p.tube(middle, rimBack.lerp(back, .28), .013, .003, 4, 0xA9D788, 255, false);
            }
            p.tube(spine, middle, .024, .012, 5, 0xA1C65F, 255, false);
            spine = middle;
            front = rimFront;
            back = rimBack;
        }
    }

    static void gravity(Paint p, float t) {
        double fade = MathHelper.clamp((t + 1) / 11, 0, 1);
        for (int i = 0; i < 6; i++) {
            double phase = i * TURN / 6 + t * .075;
            double rise = (i / 6.0 + t * .045) % 1;
            double r = .41 + .11 * Math.sin(Math.PI * rise);
            Vec3d from = polar(phase, r, .17 + rise * 1.55);
            Vec3d to = polar(phase + .34, r * .93, .48 + rise * 1.52);
            Vec3d side = polar(phase + Math.PI / 2, .098, 0);
            p.ribbon(from, to, side, side.multiply(.62), 0xFFD298, 0xCB3A39,
                    (int) (183 * fade * (1 - rise)), (int) (172 * fade * (1 - rise)));
        }
        p.ring(new Vec3d(0, 1.76, 0), .39 + .05 * Math.sin(t * .16), .029, .15, t * .05,
                0xF47E50, (int) (191 * fade));
    }

    private static Vec3d polar(double a, double r, double y) {
        return new Vec3d(Math.cos(a) * r, y, Math.sin(a) * r);
    }
}
