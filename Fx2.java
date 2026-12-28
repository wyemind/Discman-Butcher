package discman.client;

import discman.FxEntity;
import java.util.Random;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;

/** Эффекты лазурита, изумруда, алмаза и незерита. */
final class Fx2 {
    static void render(FxEntity e, Paint p, float t, float delta, Vec3d here) {
        int kind = e.kind();
        Vec3d look = Vec3d.fromPolar(e.aimPitch(), e.aimYaw()), side = new Vec3d(-look.z, 0, look.x);
        if (kind == FxEntity.SLASH) { // водяной полумесяц лентой
            for (int i = -14; i < 14; i++) {
                Vec3d[] q = new Vec3d[2], in = new Vec3d[2];
                for (int n = 0; n < 2; n++) {
                    double k = (i + n) / 14.0;
                    q[n] = side.multiply(k * 2.4).subtract(look.multiply(k * k * 1.4)).add(0, k * 0.35, 0);
                    in[n] = q[n].subtract(look.multiply(1.1 * (1 - k * k)));
                }
                p.glow(q[0], q[1], in[1], in[0], 0x2E8BFF, 170);
                p.tube(q[0], q[1], 0.09, 0.09, 6, 0xEFFBFF, 255, true);
                p.glow(q[0].add(0, 0.3, 0), q[1].add(0, 0.3, 0), in[1], in[0], 0x7FD4FF, 80);
                p.glow(q[0].add(0, -0.3, 0), q[1].add(0, -0.3, 0), in[1], in[0], 0x7FD4FF, 80);
            }
            for (int i = 0; i < 12; i++) {
                Vec3d d = side.multiply(Math.sin(i * 7.1) * 2).subtract(look.multiply(0.8 + (t * 0.15 + i * 0.13) % 1.4))
                        .add(0, Math.sin(i * 3.3 + t) * 0.4, 0);
                p.ball(d, 0.07, 0.07, 0.07, 0xBFE8FF, 210, true);
            }
        } else if (kind == FxEntity.SHARD) {
            p.tube(look.multiply(-0.1), look.multiply(0.6), 0.11, 0, 6, 0xBFF4FF, 240, true);
            p.tube(look.multiply(-0.1), look.multiply(-0.45), 0.11, 0, 6, 0x5FC8FF, 240, true);
            p.tube(look.multiply(-0.3), look.multiply(-1.3), 0.06, 0, 5, 0x8FE8FF, 90, true);
        } else if (kind == FxEntity.ICEWAVE) {
            Random r = new Random(e.getId());
            for (int row = 0; row < 5; row++) {
                double grow = MathHelper.clamp((t - row * 3) / 4.0, 0, 1) * MathHelper.clamp((50 - t) / 10.0, 0, 1);
                for (int i = 0; i < 4; i++) {
                    Vec3d c = look.multiply(row + 1.2).add(side.multiply(i - 1.5 + r.nextGaussian() * 0.2));
                    double high = (0.8 + row * 0.6 + r.nextDouble() * 0.4) * grow;
                    Vec3d lean = look.multiply(high * 0.25).add(side.multiply(r.nextGaussian() * 0.25));
                    if (grow <= 0) continue;
                    p.crystal(c, c.add(lean).add(0, high, 0), 0.22 + row * 0.04, i % 2 == 0 ? 0x6FD8FF : 0xA8EEFF, 225);
                    p.crystal(c.add(side.multiply(0.3)), c.add(side.multiply(0.55)).add(0, high * 0.5, 0), 0.12, 0x8FE0FF, 225);
                }
            }
        } else if (kind == FxEntity.CREEPER) { // крипер в пикселях
            double step = Math.sin(t * 0.9) * 0.07;
            for (int s : new int[]{-1, 1}) {
                p.box(s * 0.1, 0.11 + s * step, 0.13, 0.17, 0.22, 0.16, 0x2E7A30);
                p.box(s * 0.1, 0.11 - s * step, -0.13, 0.17, 0.22, 0.16, 0x2E7A30);
            }
            p.box(0, 0.46, 0, 0.32, 0.48, 0.2, 0x46A83C);
            p.box(0, 0.91, 0, 0.44, 0.42, 0.44, 0x54C048);
            Random r = new Random(7);
            for (int i = 0; i < 34; i++) { // пятна
                double x = (r.nextInt(5) - 2) * 0.066, y = 0.27 + r.nextInt(7) * 0.064;
                int c = r.nextBoolean() ? 0x2F8A2C : 0x7ADA66;
                p.box(x, y, i % 2 == 0 ? 0.102 : -0.102, 0.062, 0.062, 0.006, c);
            }
            for (int s : new int[]{-1, 1}) p.box(s * 0.1, 0.98, 0.222, 0.11, 0.11, 0.01, 0x0A100A);
            p.box(0, 0.87, 0.222, 0.1, 0.11, 0.01, 0x0A100A);
            for (int s : new int[]{-1, 1}) p.box(s * 0.075, 0.8, 0.222, 0.07, 0.13, 0.01, 0x0A100A);
            if (((int) t / 4) % 2 == 0) p.ball(new Vec3d(0, 0.6, 0), 0.45, 0.65, 0.45, 0xFFFFFF, 35, true);
        } else if (kind == FxEntity.BREATH) {
            // A layered dragon-fire cone: bright core, ember stream and spiralling flame ribbons.
            Vec3d up = side.crossProduct(look).normalize();
            for (int row = 1; row <= 8; row++) {
                double distance = row * 0.72;
                double radius = 0.10 + distance * 0.095;
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI * 2 / 10 + t * 0.08 - row * 0.23;
                    Vec3d offset = side.multiply(Math.cos(a) * radius).add(up.multiply(Math.sin(a) * radius * 0.7));
                    Vec3d at = look.multiply(distance).add(offset);
                    double size = 0.10 + row * 0.012 + 0.025 * Math.sin(t * 0.4 + i);
                    int color = i % 3 == 0 ? 0xFFF4A0 : i % 3 == 1 ? 0xFF7A18 : 0xD91F08;
                    p.ball(at, size, size * 1.15, size, color, 225, true);
                }
            }
            for (int ribbon = 0; ribbon < 5; ribbon++) {
                Vec3d last = look.multiply(0.35);
                for (int k = 1; k <= 18; k++) {
                    double u = k / 18.0;
                    double distance = 6.1 * u;
                    double a = ribbon * Math.PI * 2 / 5 + t * 0.12 + u * 5.2;
                    double radius = 0.08 + u * 0.62;
                    Vec3d next = look.multiply(distance)
                            .add(side.multiply(Math.cos(a) * radius))
                            .add(up.multiply(Math.sin(a) * radius * 0.7));
                    p.tube(last, next, 0.055 * (1 - u * 0.55), 0.025, 5,
                            ribbon % 2 == 0 ? 0xFFF0A0 : 0xFF4A08, 210, true);
                    last = next;
                }
            }
        } else if (kind == FxEntity.PUDDLE || kind == FxEntity.MAGMA) {
            double s = kind == FxEntity.MAGMA ? 1.1 : 0.85;
            for (int i = 0; i < 16; i++) { // неровная лужа
                double a = i * Math.PI / 8, b = (i + 1) * Math.PI / 8;
                double ra = s * (1 + 0.25 * Math.sin(i * 2.7)), rb = s * (1 + 0.25 * Math.sin((i + 1) % 16 * 2.7));
                Vec3d pa = new Vec3d(Math.cos(a) * ra, 0.04, Math.sin(a) * ra), pb = new Vec3d(Math.cos(b) * rb, 0.04, Math.sin(b) * rb);
                Vec3d mid = new Vec3d(0, 0.09, 0);
                p.grad(pa, pb, mid, mid, 0x3A0A02, 0xFF7A10, 255);
                p.tube(pa, pb, 0.07, 0.07, 5, 0x24100A, 255, false);
            }
            for (int i = 0; i < 7; i++) {
                double up = (t * 0.04 + i * 0.31) % 1;
                double size = 0.16 * Math.sin(up * Math.PI);
                p.ball(new Vec3d(Math.cos(i * 2.4) * s * 0.55, 0.08 + up * 0.15, Math.sin(i * 2.4) * s * 0.55), size, size, size, 0xFFB020, 255, true);
            }
            if (kind == FxEntity.MAGMA) p.ball(new Vec3d(0, 0.15, 0), 0.6, 0.4, 0.6, 0xFF5A08, 150, true);
        } else if (kind >= FxEntity.EMERALD_STAGE) stage(e, p, t, delta, here);
        enhanceSpecialDisc(e, p, t, delta, here, look);
    }

    /** Extra signature geometry for the three discs being visually upgraded. */
    private static void enhanceSpecialDisc(FxEntity e, Paint p, float t, float delta, Vec3d here, Vec3d look) {
        int kind = e.kind();
        if (kind == FxEntity.MAGMA) {
            p.ring(new Vec3d(0, 0.12, 0), 1.28, 0.075, 0, t * 0.035, 0xFF6810, 230);
            p.ring(new Vec3d(0, 0.14, 0), 0.92, 0.035, 0, -t * 0.052, 0xFFD04A, 180);
            for (int i = 0; i < 10; i++) {
                double a = i * Math.PI * 2 / 10 + t * 0.025;
                Vec3d base = new Vec3d(Math.cos(a) * 0.76, 0.10, Math.sin(a) * 0.76);
                Vec3d tip = base.add(Math.cos(a) * 0.22, 0.28 + 0.11 * Math.sin(t * 0.18 + i), Math.sin(a) * 0.22);
                p.crystal(base, tip, 0.11, i % 2 == 0 ? 0xFFB32A : 0xFFE36A, 230);
            }
        } else if (kind == FxEntity.CREEPER) {
            Vec3d center = new Vec3d(0, 0.72, 0);
            p.halo(center, 0.64, 0x45FF72, 45);
            p.ring(new Vec3d(0, 0.08, 0), 0.78, 0.035, 0, t * 0.095, 0x8EFF70, 220);
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 - t * 0.07;
                Vec3d base = center.add(Math.cos(a) * 0.48, Math.sin(t * 0.12 + i) * 0.16, Math.sin(a) * 0.48);
                Vec3d tip = base.add(Math.cos(a) * 0.27, 0.34 + 0.07 * Math.sin(t * 0.2 + i), Math.sin(a) * 0.27);
                p.crystal(base, tip, 0.075, i % 2 == 0 ? 0xB4FF7A : 0x30E86A, 220);
            }
        } else if (kind == FxEntity.EMERALD_STAGE) {
            p.ring(new Vec3d(0, 0.08, 0), 3.2, 0.06, 0, t * 0.018, 0x6CFF9B, 185);
            p.ring(new Vec3d(0, 0.11, 0), 2.45, 0.035, 0, -t * 0.026, 0xD1FFD8, 160);
            p.halo(new Vec3d(0, 1.7, 0), 2.1, 0x39E878, 28);
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6 + t * 0.018;
                Vec3d base = new Vec3d(Math.cos(a) * 2.5, 0.12 + Math.sin(t * 0.06 + i) * 0.18, Math.sin(a) * 2.5);
                Vec3d tip = base.add(Math.cos(a) * 0.55, 0.55 + (i % 3) * 0.12, Math.sin(a) * 0.55);
                p.crystal(base, tip, 0.14, i % 2 == 0 ? 0xA4FF9B : 0x35D86E, 220);
            }
        } else if (kind == FxEntity.NETHER_STAGE) {
            Entity target = e.world.getEntityById(e.targetId());
            Vec3d center = target == null ? look.multiply(8).add(0, 4, 0)
                    : new Vec3d(MathHelper.lerp(delta, target.lastRenderX, target.getX()),
                    MathHelper.lerp(delta, target.lastRenderY, target.getY()),
                    MathHelper.lerp(delta, target.lastRenderZ, target.getZ())).subtract(here).add(0, 1.8, 0);
            p.halo(center, 2.7 + 0.25 * Math.sin(t * 0.12), 0xFF4A08, 72);
            p.ring(center, 2.4, 0.095, 0.28, t * 0.045, 0xFF7A18, 230);
            p.ring(center, 3.1, 0.045, -0.22, -t * 0.035, 0xFFD84A, 185);
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6 + t * 0.055;
                Vec3d base = center.add(Math.cos(a) * 2.1, Math.sin(t * 0.1 + i) * 0.45, Math.sin(a) * 2.1);
                Vec3d tip = base.add(Math.cos(a) * 0.48, 0.42 + 0.16 * Math.sin(t * 0.17 + i), Math.sin(a) * 0.48);
                p.crystal(base, tip, 0.13, i % 2 == 0 ? 0xFFB020 : 0xFFF09A, 235);
            }
        }
    }

    private static void stage(FxEntity e, Paint p, float t, float delta, Vec3d here) {
        MatrixStack m = p.m;
        int kind = e.kind();
        Vec3d look = Vec3d.fromPolar(0, e.aimYaw());
        if (kind == FxEntity.EMERALD_STAGE) {
            // Push the sky shell far outside the camera so the forest scene has no close spherical wall.
            p.sky(150, 0x08251D, 0x123B2B);
            p.stars(144, 90, t, 0xA7EBC0);
        } else if (kind == FxEntity.LAPIS_STAGE) p.sky(46, 0x41557A, 0x070C1E);
        else if (kind == FxEntity.DIAMOND_STAGE) p.sky(42, 0x9ADCF8, 0x0E2A4A);
        else {
            // A distant ember-black backdrop, not a red bubble around the target.
            p.sky(150, 0x14090E, 0x2D1212);
            p.stars(144, 78, t, 0xE6A477);
        }
        if (kind == FxEntity.EMERALD_STAGE) {
            p.stars(140, 110, t, 0x9CFFC0);
            p.rays(new Vec3d(0, 26, 0), 12, 30, 1.6, 0x3FE070, t);
            p.sparks(look.multiply(3), 2.6, 5, 105, t, 0x8CFFB0);
            // Ancient jade sanctuary: twelve columns, luminous caps and connected canopy arches.
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI * 2.0 / 12.0;
                double radius = 18.0 + (i % 3) * 1.6;
                Vec3d base = new Vec3d(Math.cos(a) * radius, -0.8, Math.sin(a) * radius);
                Vec3d top = base.add(0, 8.5 + (i % 4) * 0.8, 0);
                p.tube(base, base.add(0, 0.85, 0), 1.8, 1.55, 8, 0x143B2D, 255, false);
                p.tube(base.add(0, 0.85, 0), top.add(0, -0.55, 0), 0.82, 0.60, 8,
                        i % 2 == 0 ? 0x236849 : 0x1B513D, 255, false);
                p.tube(top.add(0, -0.55, 0), top, 1.18, 1.12, 8, 0x8DD7A0, 255, false);
                p.crystal(top, top.add(Math.cos(a) * 0.55, 1.75, Math.sin(a) * 0.55),
                        0.42, i % 2 == 0 ? 0x50E58D : 0xB9F7C9, 235);
                Vec3d next = new Vec3d(Math.cos(a + Math.PI / 6) * (radius + 1.2), 7.6, 
                        Math.sin(a + Math.PI / 6) * (radius + 1.2));
                p.tube(top.add(0, -0.4, 0), next, 0.13, 0.10, 6, 0x72C998, 165, true);
            }
            p.ring(new Vec3d(0, 0.10, 0), 10.5, 0.12, 0, t * 0.016, 0x45E38C, 220);
            p.ring(new Vec3d(0, 0.13, 0), 8.2, 0.06, 0, -t * 0.021, 0xD5FFE1, 180);
        } else if (kind == FxEntity.LAPIS_STAGE) {
            p.ball(new Vec3d(-20, 27, 26), 2.6, 2.6, 2.6, 0xE8F0FF, 255, true);
            p.halo(new Vec3d(-20, 27, 26), 4.5, 0x6080C0, 50);
            if ((int) t % 50 < 3) p.sky(44.5, 0x8FA8D8, 0x223058);
        } else if (kind == FxEntity.DIAMOND_STAGE) {
            p.stars(40, 160, t, 0xFFFFFF);
            p.aurora(37, t, 0x30FFB0, 0x6070FF);
            p.sparks(Vec3d.ZERO, 7, 6, 90, t, 0xBFF4FF);
        } else {
            p.sparks(Vec3d.ZERO, 12, 9, 160, t, 0xFF8A20);
            p.aurora(38, t, 0xFF3000, 0xFFA000);
        }
        Random r = new Random(e.getId());
        Entity foe = e.world.getEntityById(e.targetId());
        Vec3d f = foe == null ? look.multiply(5) : new Vec3d(MathHelper.lerp(delta, foe.lastRenderX, foe.getX()),
                MathHelper.lerp(delta, foe.lastRenderY, foe.getY()), MathHelper.lerp(delta, foe.lastRenderZ, foe.getZ())).subtract(here);
        if (kind == FxEntity.EMERALD_STAGE) {
            for (int i = 0; i < 60; i++) { // листья в вихре
                double a = i * 0.63 + t * 0.05, d = 4 + i % 9 * 2.2;
                Vec3d c = new Vec3d(Math.cos(a) * d, 0.5 + i % 13 + Math.sin(t * 0.1 + i), Math.sin(a) * d);
                Vec3d fwd = new Vec3d(-Math.sin(a), 0, Math.cos(a)).multiply(0.3);
                p.glow(c.add(fwd), c.add(0, 0.13, 0), c.subtract(fwd), c.add(0, -0.13, 0), i % 2 == 0 ? 0x3FE070 : 0xB0FFB8, 230);
            }
            for (int i = 0; i < 3; i++) p.ring(look.multiply(3).add(0, 0.6 + i * 1.1, 0), 2.2 - i * 0.2, 0.025, 0.15, t * (0.08 + i * 0.03), 0xCFFFE0, 140);
            m.push();
            m.translate(look.x * 3, 0, look.z * 3);
            m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-e.aimYaw() + 180));
            Models.golem(p, t, Math.min(1, t / 100f), 0);
            m.pop();
        } else if (kind == FxEntity.LAPIS_STAGE) {
            Models.sea(p, 4, t);
            m.push();
            m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-e.aimYaw()));
            m.translate(0, 8, 0);
            Models.ship(p, t);
            m.pop();
            Vec3d fall = look.multiply(13);
            for (int i = 0; i < 4; i++) {
                double a = t * (t > 130 ? 0.14 : 0.05) + i * Math.PI / 2, d = t > 130 ? 2.4 : 3.8;
                double jump = t > 130 ? Math.max(0, Math.sin(t * 0.22 + i * 2)) * 1.4 : 0;
                Models.shark(p, fall.add(Math.cos(a) * d, 4.1 + jump, Math.sin(a) * d),
                        new Vec3d(-Math.sin(a), jump * 0.3, Math.cos(a)), t * 0.5 + i, t > 130 ? Math.abs(Math.sin(t * 0.4 + i)) : 0.1);
            }
            for (int i = 0; i < 220; i++) { // косой ливень
                Vec3d c = new Vec3d(r.nextGaussian() * 11, 24 - (t * 0.9 + i * 1.7) % 22, r.nextGaussian() * 11);
                p.tube(c, c.add(0.12, 0.7, 0), 0.012, 0.004, 3, 0xAFD0FF, 150, true);
            }
            if ((int) t % 50 < 6) Models.bolt(p, new Vec3d(-22, 34, 16), new Vec3d(-16, 3, 22), (int) t / 3, 0.35);
        } else if (kind == FxEntity.DIAMOND_STAGE) {
            for (int x = -6; x < 6; x++) for (int z = -6; z < 6; z++) p.glow(new Vec3d(x * 3, 0.02, z * 3),
                    new Vec3d(x * 3 + 3, 0.02, z * 3), new Vec3d(x * 3 + 3, 0.02, z * 3 + 3), new Vec3d(x * 3, 0.02, z * 3 + 3),
                    (x + z) % 2 == 0 ? 0xC8EEFF : 0x8ACBEC, 200);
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
            m.push(); // белый пластиковый стул
            m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-e.aimYaw() + 180));
            p.tube(Models.v(0, 0.6, 0), Models.v(0, 0.69, 0), 0.46, 0.48, 12, 0xF4F4F4, 255, false);
            for (int i = 0; i < 4; i++) {
                double x = i < 2 ? -1 : 1, z = i % 2 == 0 ? -1 : 1;
                p.tube(Models.v(x * 0.4, 0, z * 0.4), Models.v(x * 0.28, 0.62, z * 0.28), 0.04, 0.06, 8, 0xE2E2E2, 255, false);
            }
            for (int s : new int[]{-1, 1}) p.tube(Models.v(s * 0.36, 0.68, -0.28), Models.v(s * 0.36, 1.65, -0.45), 0.05, 0.05, 8, 0xF0F0F0, 255, false);
            for (int i = 0; i < 3; i++) p.tube(Models.v(-0.38, 1.1 + i * 0.25, -0.36 - i * 0.04), Models.v(0.38, 1.1 + i * 0.25, -0.36 - i * 0.04),
                    0.07, 0.07, 8, 0xF4F4F4, 255, false);
            m.pop();
            if (t > 110 && t < 215) {
                double k = Math.min(1, (t - 110) / 65.0);
                p.tube(f, f.add(0, 2.7 * k, 0), 1.15, 0.85, 7, 0xAFE4FF, 120, false);
                for (int i = 0; i < 9; i++) {
                    double a = i * 0.7;
                    p.crystal(f.add(Math.cos(a), 0, Math.sin(a)), f.add(Math.cos(a) * 1.7, (1 + i % 3 * 0.7) * k + 0.1, Math.sin(a) * 1.7),
                            0.25, 0x7FD8FF, 200);
                }
                if (k >= 1) p.crystal(f.add(0, 2.5, 0), f.add(0, 4.1, 0), 0.55, 0x8FE0FF, 180);
            }
            if (t >= 215) for (int i = 0; i < 40; i++) {
                Vec3d dir = new Vec3d(Math.cos(i), Math.sin(i * 2.3), Math.sin(i)).normalize();
                Vec3d c = f.add(0, 1.2, 0).add(dir.multiply((t - 215) * 0.35));
                p.crystal(c, c.add(dir.multiply(0.6)), 0.14, 0xBFF0FF, 210);
            }
        } else {
            // A broken obsidian fortress gate frames the target before the descending nether sun.
            Vec3d gateSide = new Vec3d(-look.z, 0, look.x);
            Vec3d gateBack = f.subtract(look.multiply(5));
            Vec3d leftFoot = gateBack.subtract(gateSide.multiply(7)).add(0, -1, 0);
            Vec3d rightFoot = gateBack.add(gateSide.multiply(7)).add(0, -1, 0);
            for (int s : new int[]{-1, 1}) {
                Vec3d foot = s < 0 ? leftFoot : rightFoot;
                Vec3d cap = foot.add(0, 11, 0);
                p.tube(foot, foot.add(0, 1.1, 0), 2.2, 1.8, 8, 0x17121B, 255, false);
                p.tube(foot.add(0, 1.1, 0), cap.add(0, -0.7, 0), 1.05, 0.78, 8, 0x30232D, 255, false);
                p.tube(cap.add(0, -0.7, 0), cap, 1.45, 1.2, 8, 0x623039, 255, false);
                p.crystal(cap, cap.add(gateSide.multiply(s * 0.35)).add(0, 2.0, 0),
                        0.48, 0xF07842, 235);
                p.tube(foot.add(0, 2.0, 0), foot.add(0, 8.5, 0),
                        0.08, 0.045, 5, 0xFF5A24, 230, true);
            }
            Vec3d archLeft = leftFoot.add(0, 10.2, 0);
            Vec3d archRight = rightFoot.add(0, 10.2, 0);
            Vec3d archTop = gateBack.add(0, 14.0, 0);
            p.tube(archLeft, archTop, 0.52, 0.38, 8, 0x51232D, 255, false);
            p.tube(archTop, archRight, 0.52, 0.38, 8, 0x51232D, 255, false);
            p.tube(archLeft.add(0, 0.22, 0), archTop.add(0, 0.22, 0), 0.12, 0.08, 6, 0xD87946, 220, true);
            p.tube(archTop.add(0, 0.22, 0), archRight.add(0, 0.22, 0), 0.12, 0.08, 6, 0xD87946, 220, true);

            for (int i = 0; i < 34; i++) { // скалы и лавопады
                double a = i * Math.PI / 17, d = 15 + i % 5 * 3, h = 4 + i % 7 * 1.4;
                Vec3d c = new Vec3d(Math.cos(a) * d, -1, Math.sin(a) * d);
                p.tube(c, c.add(0, h, 0), 2.0, 0.5, 6, 0x24161A, 255, false);
                if (i % 3 == 0) p.tube(c.add(0, h, 0).multiply(1), c.add(-Math.cos(a) * 1.9, 0.6, -Math.sin(a) * 1.9), 0.16, 0.45, 6, 0xFF6A10, 230, true);
                p.ball(c.add(0, h + 0.1, 0), 0.55, 0.2, 0.55, 0xFF7A18, 255, true);
            }
            for (int i = 0; i < 100; i++) p.ball(new Vec3d(r.nextGaussian() * 11, (t * 0.14 + i * 0.6) % 16, r.nextGaussian() * 11),
                    0.06, 0.09, 0.06, i % 2 == 0 ? 0xFF8A20 : 0xFFD040, 230, true);
            if (t < 182) {
                double size = 0.7 + Math.min(1, t / 100.0) * 3.3, k = MathHelper.clamp((t - 130) / 50.0, 0, 1);
                Vec3d c = new Vec3d(f.x, f.y + 24 - (24 - size * 0.6) * k * k, f.z);
                p.ball(c, size, size, size, 0xFFB018, 255, true);
                double pulse = 1 + 0.04 * Math.sin(t * 0.5);
                p.ball(c, size * 1.12 * pulse, size * 1.12 * pulse, size * 1.12 * pulse, 0xFF7A08, 120, true);
                p.halo(c, size * 1.5 * pulse, 0xFF4A00, 50);
                p.rays(c, 14, size * 3.5, size * 0.16, 0xFFA020, t * 3);
                for (int i = 0; i < 24; i++) { // пятна на поверхности
                    Vec3d dir = new Vec3d(Math.cos(i * 2.4 + t * 0.02), Math.sin(i * 1.7), Math.sin(i * 2.4 + t * 0.02)).normalize();
                    double s = size * (0.16 + 0.06 * Math.sin(t * 0.2 + i));
                    p.ball(c.add(dir.multiply(size * 0.93)), s, s, s, i % 2 == 0 ? 0xFFE860 : 0xE04800, 255, true);
                }
                for (int i = 0; i < 6; i++) { // протуберанцы дугой
                    double a = i * 1.05 + t * 0.03;
                    Vec3d dir = new Vec3d(Math.cos(a), Math.sin(i * 2.0), Math.sin(a)).normalize();
                    Vec3d across = dir.crossProduct(new Vec3d(0, 1, 0)).normalize();
                    Vec3d last = null;
                    for (int n = 0; n <= 10; n++) {
                        double u = n / 10.0;
                        Vec3d q = c.add(dir.multiply(size * (0.95 + 0.55 * Math.sin(u * Math.PI)))).add(across.multiply((u - 0.5) * size));
                        if (last != null) p.tube(last, q, 0.11, 0.11, 5, 0xFFC030, 210, true);
                        last = q;
                    }
                }
            } else {
                double k = t - 182, d = Math.min(9, k * 0.6), fade = Math.max(0.05, 1 - k / 45);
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
}
