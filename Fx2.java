package discman.client;

import discman.FxEntity;
import discman.SolarDive;
import java.util.Random;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;

/** Эффекты лазурита, изумруда, алмаза и незерита. */
final class Fx2 {
    static void stage(FxEntity e, Paint p, float t, Vec3d camera) {
        int kind = e.kind();
        Vec3d look = Vec3d.fromPolar(0, e.aimYaw());
        Random r = new Random(e.getId());
        if (kind == FxEntity.EMERALD_STAGE) {
            StageFloor.render(p, kind);
            for (int i = 0; i < 60; i++) { // листья в вихре
                double a = i * 0.63 + t * 0.05, d = 4 + i % 9 * 2.2;
                Vec3d c = new Vec3d(Math.cos(a) * d, 0.5 + i % 13 + Math.sin(t * 0.1 + i), Math.sin(a) * d);
                Vec3d fwd = new Vec3d(-Math.sin(a), 0, Math.cos(a)).multiply(0.3);
                p.glow(c.add(fwd), c.add(0, 0.13, 0), c.subtract(fwd), c.add(0, -0.13, 0), i % 2 == 0 ? 0x3FE070 : 0xB0FFB8, 230);
            }

        } else if (kind == FxEntity.LAPIS_STAGE) {
            Models.sea(p, 4, t);
            p.m.push();
            p.m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-e.aimYaw()));
            p.m.translate(0, 8, 0);
            Models.hull(p);
            p.m.pop();
            Vec3d fall = look.multiply(13).add(0, 4.23, 0);
            if (t >= 139 && t < 177) {
                double wave = Math.max(0.15, (t - 139) * 0.16);
                p.ring(fall.add(0, 0.17, 0), wave, 0.13, 0, 0, 0xB9F5FF, 210);
                p.ring(fall.add(0, 0.19, 0), wave * 0.7, 0.07, 0, 0, 0x71BDFF, 170);
            }
            for (int i = 0; i < 220; i++) { // косой ливень
                Vec3d c = new Vec3d(r.nextGaussian() * 11, 24 - (t * 0.9 + i * 1.7) % 22, r.nextGaussian() * 11);
                p.tube(c, c.add(0.12, 0.7, 0), 0.012, 0.004, 3, 0xAFD0FF, 150, true);
            }
            if ((int) t % 50 < 6) Models.bolt(p, new Vec3d(-22, 34, 16), new Vec3d(-16, 3, 22), (int) t / 3, 0.35);
        } else if (kind == FxEntity.DIAMOND_STAGE) {
            IcePrison.render(p, look.multiply(5), camera, t);
            for (int x = -7; x < 7; x++) for (int z = -7; z < 7; z++) {
                double y = 0.035;
                Vec3d a = new Vec3d(x * 3, y, z * 3);
                Vec3d b = a.add(3, 0, 0), c = a.add(3, 0, 3), d = a.add(0, 0, 3);
                int tile = (x + z) % 2 == 0 ? 0x517E9D : 0x6091AC;
                p.quad4(a, b, c, d, tile, Paint.mix(tile, 0xC4F1FA, 0.14), tile, Paint.mix(tile, 0x203E60, 0.18), 255);
                if ((x * 37 + z * 11) % 5 == 0) {
                    Vec3d glint = a.add(0.65, 0.008, 1.1);
                    p.glow(glint, glint.add(0.44, 0, -0.5), glint.add(1.7, 0, 0.32), glint.add(1.2, 0, 0.42),
                            0xA3DFED, 255);
                }
            }
            for (int i = 0; i < 20; i++) { // колоннада с арками
                double a = i * Math.PI / 10, b = (i + 1) * Math.PI / 10;
                Vec3d c = new Vec3d(Math.cos(a) * 17, 0, Math.sin(a) * 17), n = new Vec3d(Math.cos(b) * 17, 0, Math.sin(b) * 17);
                p.tube(c, c.add(0, 0.8, 0), 1.3, 1.0, 6, 0xC8EEFF, 255, false);
                p.tube(c.add(0, 0.8, 0), c.add(0, 9, 0), 0.7, 0.55, 6, 0x8FD4F4, 235, false);
                p.tube(c.add(0, 9, 0), c.add(0, 10, 0), 0.6, 1.2, 6, 0xE8FAFF, 255, false);
                p.crystal(c.add(0, 10, 0), c.add(0, 14 + i % 3 * 2, 0), 0.6, 0x6FD8FF, 220);
                Vec3d last = c.add(0, 9.5, 0);
                for (int k = 1; k <= 8; k++) {
                    Vec3d q = c.add(n.subtract(c).multiply(k / 8.0)).add(0, 9.5 + Math.sin(k * Math.PI / 8) * 2.2, 0);
                    p.tube(last, q, 0.25, 0.25, 6, 0xBDE8FF, 235, false);
                    last = q;
                }
            }
            for (int i = 0; i < 90; i++) p.ball(new Vec3d(r.nextGaussian() * 9, 14 - (t * 0.1 + i * 0.9) % 14, r.nextGaussian() * 9),
                    0.05, 0.05, 0.05, 0xFFFFFF, 230, true);
        } else {
            basalt(p);
            for (int i = 0; i < 17; i++) {
                double a = i * 2.39996, distance = 21 + i % 4 * 3.7;
                double height = 4.9 + (i * 3 % 8) * 1.06, width = 2.8 + (i * 7 % 5) * 0.63;
                Vec3d foot = new Vec3d(Math.cos(a) * distance, -0.75, Math.sin(a) * distance);
                volcanicRidge(p, foot, a, height, width, i);
            }
            for (int i = 0; i < 100; i++) p.ball(new Vec3d(r.nextGaussian() * 11, (t * 0.14 + i * 0.6) % 16, r.nextGaussian() * 11),
                    0.06, 0.09, 0.06, i % 2 == 0 ? 0xFF8A20 : 0xFFD040, 230, true);
            Vec3d f = Vec3d.ZERO; // Сервер ставит сцену в точку попадания.
            for (int lane = 0; lane < 5; lane++) {
                double direction = lane * Math.PI * 0.4;
                Vec3d radial = new Vec3d(Math.cos(direction), 0, Math.sin(direction));
                Vec3d side = new Vec3d(-radial.z, 0, radial.x);
                Vec3d previous = radial.multiply(2).add(0, 0.045, 0);
                for (int i = 1; i < 13; i++) {
                    Vec3d point = radial.multiply(2 + i * 2.1).add(side.multiply(Math.sin(i * 0.68 + lane) * 1.9))
                            .add(0, 0.045, 0);
                    double heat = 0.5 + 0.5 * Math.sin(i * 0.75 - t * 0.21);
                    Vec3d bank = side.multiply(0.9 + i * 0.075);
                    p.glow(previous.add(bank), point.add(bank), point.subtract(bank), previous.subtract(bank),
                            Paint.mix(0x9A260B, 0xFF8827, heat), 238);
                    previous = point;
                }
            }
            if (t < SolarDive.IMPACT) {
                Vec3d center = SolarDive.sun(Vec3d.ZERO, e.aimYaw(), t);
                HeatEffects.sun(p, center, camera, e.aimYaw(), t);
            } else {
                double k = t - SolarDive.IMPACT, d = Math.min(13, 0.6 + k * 0.75), fade = Math.max(0.05, 1 - k / 45);
                p.ring(f.add(0, 0.16, 0), 1 + k * 0.72, 0.45 * fade, 0, 0, 0xFFF2AA, (int) (250 * fade));
                p.halo(f.add(0, 2, 0), d * 1.25, 0xFF7520, (int) (120 * fade));
                p.ball(f, d * 0.8, d * 0.6, d * 0.8, 0xFFD840, (int) (200 * fade), true);
                p.ball(f, d, d * 0.45, d, 0xFF5A00, (int) (150 * fade), true);
                p.ring(f.add(0, 0.6, 0), d, 0.5 * fade, 0, 0, 0xFFB020, 240);
                for (int i = 0; i < 16; i++) {
                    double a = i * Math.PI / 8;
                    Vec3d c = f.add(Math.cos(a) * d * 0.8, 0, Math.sin(a) * d * 0.8);
                    p.tube(c, c.add(0, 4 * fade, 0), 0.6 * fade, 0, 6, 0xFF7A10, 230, true);
                }
            }
        }
    }

    private static void volcanicRidge(Paint p, Vec3d base, double heading, double height, double width, int seed) {
        Vec3d crest = base.add(Math.cos(heading) * 1.3, height, Math.sin(heading) * .8);
        for (int i = 0; i < 8; i++) {
            double a = (i + seed * .17) * Math.PI / 4, b = a + Math.PI / 4;
            double w1 = width * (.72 + .26 * Math.sin(i * 3.1 + seed));
            double w2 = width * (.72 + .26 * Math.sin((i + 1) % 8 * 3.1 + seed));
            Vec3d footA = base.add(Math.cos(a) * w1, 0, Math.sin(a) * w1);
            Vec3d footB = base.add(Math.cos(b) * w2, 0, Math.sin(b) * w2);
            Vec3d shoulderA = crest.add(Math.cos(a) * w1 * .46, -height * (.32 + .11 * Math.sin(i * 1.7)), Math.sin(a) * w1 * .46);
            Vec3d shoulderB = crest.add(Math.cos(b) * w2 * .46, -height * (.32 + .11 * Math.sin(((i + 1) % 8) * 1.7)), Math.sin(b) * w2 * .46);
            Vec3d capA = crest.add(Math.cos(a) * .58, .2, Math.sin(a) * .58);
            Vec3d capB = crest.add(Math.cos(b) * .58, .2, Math.sin(b) * .58);
            int tone = Paint.mix(0x261B26, 0x67373A, i / 9.0);
            p.grad(footA, footB, shoulderB, shoulderA, 0x221922, tone, 255);
            p.grad(shoulderA, shoulderB, capB, capA, tone, 0x4C252E, 255);
            if ((i + seed) % 5 == 0) {
                Vec3d upper = capA.lerp(capB, .51);
                Vec3d middle = shoulderA.lerp(shoulderB, .38).add(0,.01,0);
                Vec3d end = footA.lerp(footB, .72).add(0,.04,0);
                p.tube(upper, middle, .075, .12, 4, 0xFF9A48, 225, true);
                p.tube(middle, end, .12, .062, 4, 0xBF4126, 185, true);
            }
        }
    }

    private static void basalt(Paint p) {
        double floor = 0.028;
        Vec3d center = new Vec3d(0, floor, 0);
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            double b = (i + 1) * Math.PI / 12;
            Vec3d near = new Vec3d(Math.cos(a) * 28, floor, Math.sin(a) * 28);
            Vec3d next = new Vec3d(Math.cos(b) * 28, floor, Math.sin(b) * 28);
            p.glow(center, near, next, center, i % 2 == 0 ? 0x211920 : 0x2C1A20, 255);
            Vec3d far = near.multiply(2.85, 1, 2.85);
            Vec3d farNext = next.multiply(2.85, 1, 2.85);
            p.grad(near, next, farNext, far, 0x251A22, 0x361B24, 255);
        }
        for (int i = 0; i < 42; i++) {
            double angle = i * 2.399963;
            double radius = 3 + Math.sqrt(i) * 4.5;
            Vec3d at = new Vec3d(Math.cos(angle) * radius, floor + 0.007, Math.sin(angle) * radius);
            Vec3d along = new Vec3d(Math.cos(angle + 1.2), 0, Math.sin(angle + 1.2)).multiply(0.7 + i % 5 * 0.35);
            Vec3d across = new Vec3d(-along.z, 0, along.x).multiply(0.18);
            p.glow(at.add(along), at.add(across), at.subtract(along), at.subtract(across),
                    i % 3 == 0 ? 0x5C2D2A : 0x42282C, 255);
        }
    }

}
