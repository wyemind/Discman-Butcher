package discman.client;

import discman.FxEntity;
import java.util.Random;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Эффекты лазурита, изумруда, алмаза и незерита. */
final class Fx2 {
    static void render(FxEntity e, Paint p, float t) {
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
        } else if (kind == FxEntity.EMERALD_STAGE) stage(e, p, t);
    }

    private static void stage(FxEntity e, Paint p, float t) {
        Vec3d look = Vec3d.fromPolar(0, e.aimYaw());
        p.sky(42, 0x3A9A5A, 0x06241A);
        p.stars(40, 90, t, 0x9CFFC0);
        p.rays(new Vec3d(0, 26, 0), 12, 30, 1.6, 0x3FE070, t);
        p.sparks(look.multiply(3), 2.6, 5, 70, t, 0x8CFFB0);
        for (int i = 0; i < 60; i++) { // листья в вихре
            double a = i * 0.63 + t * 0.05, d = 4 + i % 9 * 2.2;
            Vec3d c = new Vec3d(Math.cos(a) * d, 0.5 + i % 13 + Math.sin(t * 0.1 + i), Math.sin(a) * d);
            Vec3d fwd = new Vec3d(-Math.sin(a), 0, Math.cos(a)).multiply(0.3);
            p.glow(c.add(fwd), c.add(0, 0.13, 0), c.subtract(fwd), c.add(0, -0.13, 0), i % 2 == 0 ? 0x3FE070 : 0xB0FFB8, 230);
        }
        for (int i = 0; i < 3; i++) p.ring(look.multiply(3).add(0, 0.6 + i * 1.1, 0), 2.2 - i * 0.2, 0.025, 0.15, t * (0.08 + i * 0.03), 0xCFFFE0, 140);
    }
}
