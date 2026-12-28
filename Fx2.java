package discman.client;

import discman.FxEntity;
import java.util.Random;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;

/** Модели эффектов лазурита, изумруда, алмаза и незерита. */
final class Fx2 {
    private static void dome(Paint p, int sky) {
        MatrixStack m = p.m;
        for (int lat = -30; lat <= 75; lat += 15) for (int i = 0; i < 24; i++) {
            double ring = 2 * Math.PI * 40 * Math.cos(Math.toRadians(Math.max(0, Math.abs(lat) - 8))) / 24;
            m.push();
            m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(i * 15));
            m.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(-lat));
            p.box(0, 0, 40 + (i % 2) * 0.06, ring * 1.2, 12.4, 0.1, Paint.shade(sky, 1.25f - (lat + 30) / 140f + (i % 2) * 0.04f));
            m.pop();
        }
        p.box(0, 39, 0, 24, 0.1, 24, Paint.shade(sky, 0.6f));
    }
    private static void crystal(Paint p, double x, double y, double z, double w, double h, int color, float lean) {
        MatrixStack m = p.m;
        m.push();
        m.translate(x, y, z);
        m.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(lean));
        p.box(0, h / 2, 0, w, h, w, color);
        p.box(0, h + w * 0.25, 0, w * 0.6, w * 0.6, w * 0.6, 0xEFFFFF);
        p.box(w * 0.55, h * 0.3, 0, w * 0.5, h * 0.55, w * 0.5, Paint.shade(color, 0.85f));
        m.pop();
    }

    static void render(FxEntity e, Paint p, float t, float delta, Vec3d here) {
        MatrixStack m = p.m;
        int kind = e.kind();
        Vec3d look = Vec3d.fromPolar(e.aimPitch(), e.aimYaw()), side = new Vec3d(-look.z, 0, look.x);
        if (kind == FxEntity.SLASH) { // водяной полумесяц 4 блока шириной
            for (int i = -10; i <= 10; i++) {
                double k = i / 10.0;
                Vec3d c = side.multiply(k * 2.2).subtract(look.multiply(k * k * 1.3)).add(0, k * 0.35, 0);
                double thick = 1 - k * k * 0.8;
                p.box(c.x, c.y, c.z, 0.3, 0.7 * thick, 0.3, 0x2E8BFF);
                Vec3d f = c.add(look.multiply(0.25));
                p.box(f.x, f.y, f.z, 0.22, 0.25 * thick, 0.22, 0xDDF6FF);
                if (i % 3 == 0) { Vec3d d = c.subtract(look.multiply(0.6 + (t % 4) * 0.2)); p.box(d.x, d.y, d.z, 0.14, 0.14, 0.14, 0x7FD4FF); }
            }
        } else if (kind == FxEntity.SHARD) {
            p.link(look.multiply(-0.45), look.multiply(0.45), 0.14, 0x8FE8FF);
            p.link(look.multiply(-0.2), look.multiply(0.6), 0.06, 0xFFFFFF);
        } else if (kind == FxEntity.ICEWAVE) { // 5 рядов по 4 блока, растут к дальнему краю
            Random r = new Random(e.getId());
            for (int row = 0; row < 5; row++) {
                double grow = MathHelper.clamp((t - row * 3) / 4.0, 0, 1) * MathHelper.clamp((50 - t) / 10.0, 0, 1);
                if (grow <= 0) continue;
                for (int i = 0; i < 4; i++) {
                    Vec3d c = look.multiply(row + 1.2).add(side.multiply(i - 1.5 + r.nextGaussian() * 0.2));
                    crystal(p, c.x, 0, c.z, 0.45 + row * 0.07, (0.7 + row * 0.55 + r.nextDouble() * 0.4) * grow,
                            i % 2 == 0 ? 0x6FD8FF : 0xA8EEFF, (float) (r.nextGaussian() * 12));
                }
            }
        } else if (kind == FxEntity.CREEPER) { // мини-крипер
            double step = Math.sin(t * 0.9) * 0.08;
            p.box(0, 0.42, 0, 0.3, 0.46, 0.18, 0x3FB54A);
            p.box(0, 0.83, 0, 0.42, 0.4, 0.42, 0x54D860);
            for (int s : new int[]{-1, 1}) {
                p.box(s * 0.09, 0.9, 0.215, 0.09, 0.09, 0.02, 0x101510);
                p.box(s * 0.09, 0.1 + s * step, 0.12, 0.14, 0.2, 0.14, 0x2E8A38);
                p.box(s * 0.09, 0.1 - s * step, -0.12, 0.14, 0.2, 0.14, 0x2E8A38);
            }
            p.box(0, 0.74, 0.215, 0.1, 0.14, 0.02, 0x101510);
        } else if (kind == FxEntity.PUDDLE || kind == FxEntity.MAGMA) {
            double s = kind == FxEntity.MAGMA ? 1.5 : 1.2;
            p.box(0, 0.04, 0, s, 0.07, s * 0.7, 0x3A0E05);
            p.box(0, 0.05, 0, s * 0.7, 0.07, s, 0x5A1A08);
            for (int i = 0; i < 6; i++) p.box(Math.cos(i * 1.05) * s * 0.3, 0.1 + Math.max(0, Math.sin(t * 0.3 + i)) * 0.12,
                    Math.sin(i * 1.05) * s * 0.3, 0.22, 0.08, 0.22, i % 2 == 0 ? 0xFF7A10 : 0xFFD040);
        } else if (kind >= FxEntity.EMERALD_STAGE) stage(e, p, t, delta, here);
    }

    private static void stage(FxEntity e, Paint p, float t, float delta, Vec3d here) {
        MatrixStack m = p.m;
        int kind = e.kind();
        Vec3d look = Vec3d.fromPolar(0, e.aimYaw()), side = new Vec3d(-look.z, 0, look.x);
        dome(p, kind == FxEntity.EMERALD_STAGE ? 0x0C3A20 : kind == FxEntity.LAPIS_STAGE ? 0x0E1830
                : kind == FxEntity.DIAMOND_STAGE ? 0x1E4A6A : 0x3A0804);
        Random r = new Random(e.getId());
        Entity foe = e.world.getEntityById(e.targetId());
        Vec3d f = foe == null ? look.multiply(5) : new Vec3d(MathHelper.lerp(delta, foe.lastRenderX, foe.getX()),
                MathHelper.lerp(delta, foe.lastRenderY, foe.getY()), MathHelper.lerp(delta, foe.lastRenderZ, foe.getZ())).subtract(here);
        if (kind == FxEntity.EMERALD_STAGE) {
            for (int i = 0; i < 40; i++) { // листья на ветру
                double a = i * 0.63 + t * 0.04, d = 7 + i % 7 * 2.5;
                p.box(Math.cos(a) * d, 1 + i % 11 + Math.sin(t * 0.1 + i), Math.sin(a) * d, 0.5, 0.14, 0.3,
                        i % 2 == 0 ? 0x2FE06A : 0x9CFFB0);
            }
            Vec3d at = look.multiply(3);
            m.push();
            m.translate(at.x, 0, at.z);
            m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-e.aimYaw() + 180));
            golem(p, t, Math.min(1, t / 100f));
            m.pop();
        } else if (kind == FxEntity.LAPIS_STAGE) {
            double sea = 4, deck = 8;
            for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) { // волны
                double wave = Math.sin(x * 0.9 + t * 0.12) * 0.5 + Math.cos(z * 0.7 + t * 0.09) * 0.5;
                p.box(x * 4, sea - 0.6 + wave, z * 4, 4.05, 0.5, 4.05, (x + z) % 2 == 0 ? 0x123A7A : 0x184A92);
            }
            m.push();
            m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-e.aimYaw()));
            p.box(0, deck - 0.2, 1, 6, 0.4, 12, 0x6B4423);                    // палуба
            for (int i = -2; i <= 2; i++) p.box(i * 1.2, deck + 0.01, 1, 0.06, 0.02, 12, 0x3A240F);
            p.box(0, deck - 1.8, 0.5, 5, 3, 10, 0x4A2E17);                    // корпус
            for (int s : new int[]{-1, 1}) {
                for (int i = 0; i < 9; i++) p.box(s * 2.9, deck + 0.5, -4.5 + i * 1.3, 0.2, 1, 0.2, 0x8A5A30);
                p.box(s * 2.9, deck + 1.05, 0.7, 0.24, 0.16, 11, 0x8A5A30);
            }
            p.box(0, deck + 6, -3, 0.5, 12, 0.5, 0x5A3A1C);                   // мачта и паруса
            p.box(0, deck + 8.5, -2.7, 7, 4, 0.15, 0x1C1B22);
            p.box(0, deck + 8.7, -2.6, 1.6, 1.6, 0.1, 0xE8E8E8);
            p.box(0, deck + 12.6, -2.4, 1.8, 0.9, 0.1, 0xB01030);
            m.pop();
            Vec3d fall = look.multiply(13);
            for (int i = 0; i < 4; i++) { // акулы кружат
                double a = t * (t > 130 ? 0.16 : 0.05) + i * Math.PI / 2, d = t > 130 ? 2.2 : 3.5;
                Vec3d c = fall.add(Math.cos(a) * d, sea - 0.1 + (t > 130 ? Math.max(0, Math.sin(t * 0.3 + i * 2)) * 1.2 : 0), Math.sin(a) * d);
                Vec3d head = new Vec3d(-Math.sin(a), 0, Math.cos(a));
                p.link(c.subtract(head.multiply(1.1)), c.add(head.multiply(0.9)), 0.55, 0x6A7A8A);
                p.link(c.add(head.multiply(0.9)), c.add(head.multiply(1.5)), 0.32, 0x8A9AAA);
                p.link(c, c.add(0, 1, 0).subtract(head.multiply(0.5)), 0.16, 0x54626E);
                p.link(c.subtract(head.multiply(1.1)), c.subtract(head.multiply(1.6)).add(0, 0.7, 0), 0.14, 0x54626E);
            }
            for (int i = 0; i < 120; i++) // ливень
                p.box(r.nextGaussian() * 10, 18 - (t * 0.9 + i * 1.7) % 16, r.nextGaussian() * 10, 0.04, 0.8, 0.04, 0x9FC8FF);
            if ((int) t % 50 < 6) p.link(new Vec3d(-18, 34, 12), new Vec3d(-12, 8, 18), 0.5, 0xEAF6FF);
        } else if (kind == FxEntity.DIAMOND_STAGE) {
            for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++)
                p.box(x * 3, 0.01, z * 3, 3, 0.02, 3, (x + z) % 2 == 0 ? 0xBDEBFF : 0x8CD2F4);
            for (int i = 0; i < 24; i++) { // колонны и шпили дворца
                double a = i * Math.PI / 12, d = 17;
                double x = Math.cos(a) * d, z = Math.sin(a) * d;
                p.box(x, 5, z, 1.3, 10, 1.3, 0x9ADCF8);
                p.box(x, 10.4, z, 2, 0.8, 2, 0xE8FAFF);
                crystal(p, x, 10.8, z, 0.9, 3 + i % 3 * 1.5, 0x6FD8FF, 0);
            }
            for (int i = 0; i < 70; i++)
                p.box(r.nextGaussian() * 9, 14 - (t * 0.12 + i * 0.9) % 14, r.nextGaussian() * 9, 0.1, 0.1, 0.1, 0xFFFFFF);
            m.push(); // белый пластиковый стул
            m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-e.aimYaw() + 180));
            p.box(0, 0.52, 0, 0.75, 0.08, 0.7, 0xF2F2F2);
            p.box(0, 1.05, -0.34, 0.75, 0.95, 0.07, 0xF2F2F2);
            for (int i = 0; i < 4; i++) p.box(i < 2 ? -0.32 : 0.32, 0.26, i % 2 == 0 ? -0.3 : 0.3, 0.09, 0.52, 0.09, 0xD8D8D8);
            m.pop();
            if (t > 110 && t < 215) { // враг вмерзает в глыбу снизу вверх
                double k = Math.min(1, (t - 110) / 65.0);
                for (int i = 0; i < 4; i++) p.box(f.x + (i < 2 ? (i == 0 ? -0.8 : 0.8) : 0), f.y + 1.4 * k,
                        f.z + (i >= 2 ? (i == 2 ? -0.8 : 0.8) : 0), i < 2 ? 0.14 : 1.7, 2.8 * k, i < 2 ? 1.7 : 0.14,
                        i % 2 == 0 ? 0x9FE4FF : 0xC8F2FF);
                if (k >= 1) crystal(p, f.x, f.y + 2.8, f.z, 0.7, 1.2, 0x8FE0FF, 0);
                for (int i = 0; i < 8; i++) crystal(p, f.x + Math.cos(i * 0.8) * 1.3, f.y, f.z + Math.sin(i * 0.8) * 1.3,
                        0.3, 1.4 * k + 0.1, 0x7FD8FF, (float) (Math.cos(i * 0.8) * -25));
            }
            if (t >= 215) for (int i = 0; i < 30; i++) {
                double d = (t - 215) * 0.35;
                p.box(f.x + Math.cos(i) * d, f.y + 1 + Math.sin(i * 2.3) * d * 0.5, f.z + Math.sin(i) * d, 0.35, 0.35, 0.35, 0xBFF0FF);
            }
        } else {
            for (int i = 0; i < 36; i++) { // базальтовые шипы и лава
                double a = i * Math.PI / 18, d = 14 + i % 5 * 3, h = 3 + i % 7;
                p.box(Math.cos(a) * d, h / 2, Math.sin(a) * d, 1.6, h, 1.6, 0x1A1012);
                p.box(Math.cos(a) * d, h + 0.1, Math.sin(a) * d, 1.0, 0.25, 1.0, 0xFF5A10);
            }
            for (int i = 0; i < 80; i++) p.box(r.nextGaussian() * 11, (t * 0.15 + i * 0.6) % 16, r.nextGaussian() * 11,
                    0.14, 0.14, 0.14, i % 2 == 0 ? 0xFF8A20 : 0xFFD040);
            if (t < 182) { // солнце растёт в небе и падает
                double size = 1 + Math.min(1, t / 100.0) * 6, k = MathHelper.clamp((t - 130) / 50.0, 0, 1);
                double y = f.y + 24 - (24 - size / 2) * k * k;
                for (int i = 0; i < 3; i++) {
                    m.push();
                    m.translate(f.x, y, f.z);
                    m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(t * 3 + i * 30));
                    m.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(t * 2 + i * 30));
                    double s = size * (1 - i * 0.04);
                    p.box(0, 0, 0, s, s, s, i == 0 ? 0xFF6A00 : i == 1 ? 0xFFA010 : 0xFFD840);
                    m.pop();
                }
                for (int i = 0; i < 14; i++) {
                    double a = i * 0.45 + t * 0.07, b = i * 1.3;
                    Vec3d c = new Vec3d(f.x, y, f.z), dir = new Vec3d(Math.cos(a), Math.sin(b), Math.sin(a)).normalize();
                    p.link(c.add(dir.multiply(size * 0.6)), c.add(dir.multiply(size * (1 + 0.2 * Math.sin(t * 0.4 + i)))), 0.3, 0xFFB020);
                }
            } else for (int i = 0; i < 32; i++) {
                double a = i * Math.PI / 16, d = Math.min(9, (t - 182) * 0.6);
                p.box(f.x + Math.cos(a) * d, f.y + 1.5, f.z + Math.sin(a) * d, 1.2, 3 * Math.max(0.1, 1 - (t - 182) / 40), 1.2,
                        i % 2 == 0 ? 0xFF6A00 : 0xFFD840);
            }
        }
    }

    /** Голем ветра из железа и тыквы, с голубыми вставками. build 0..1: сборка. */
    static void golem(Paint p, float t, float build) {
        float[][] parts = { // x, y, z, w, h, d, цвет
            {-0.35f, 0.55f, 0, 0.45f, 1.1f, 0.5f, 0xC9C5BC}, {0.35f, 0.55f, 0, 0.45f, 1.1f, 0.5f, 0xC9C5BC},
            {0, 1.3f, 0, 0.9f, 0.4f, 0.6f, 0xA8A49A}, {0, 2.0f, 0, 1.7f, 1.0f, 1.0f, 0xD8D4CA},
            {0, 1.95f, 0.51f, 0.5f, 0.5f, 0.06f, 0x3AC8FF}, {-1.15f, 1.55f, 0, 0.5f, 1.9f, 0.55f, 0xC9C5BC},
            {1.15f, 1.55f, 0, 0.5f, 1.9f, 0.55f, 0xC9C5BC}, {-1.15f, 0.75f, 0, 0.58f, 0.35f, 0.64f, 0x3AC8FF},
            {1.15f, 0.75f, 0, 0.58f, 0.35f, 0.64f, 0x3AC8FF}, {0, 2.54f, 0, 1.8f, 0.14f, 1.1f, 0x2A9AD8},
            {0, 2.95f, 0.35f, 0.8f, 0.7f, 0.7f, 0xE08A1E}, {-0.18f, 3.02f, 0.71f, 0.18f, 0.12f, 0.03f, 0x66E8FF},
            {0.18f, 3.02f, 0.71f, 0.18f, 0.12f, 0.03f, 0x66E8FF}, {0, 2.78f, 0.71f, 0.44f, 0.1f, 0.03f, 0x66E8FF},
            {0, 3.38f, 0.35f, 0.16f, 0.18f, 0.16f, 0x4A7A20}};
        for (int i = 0; i < parts.length; i++) {
            float k = MathHelper.clamp(build * (parts.length + 2) - i, 0, 1); // детали слетаются по очереди
            if (k <= 0) continue;
            float[] q = parts[i];
            p.box(q[0] * (3 - 2 * k), q[1] + (1 - k) * 6, q[2], q[3], q[4], q[5], (int) q[6]);
        }
        if (build < 0.9f) return;
        for (int s : new int[]{-1, 1}) { // ветряки за спиной
            p.box(s * 0.6, 2.9, -0.55, 0.12, 1.2, 0.12, 0x77747A);
            for (int i = 0; i < 4; i++) {
                p.m.push();
                p.m.translate(s * 0.6, 3.55, -0.55);
                p.m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(t * 24 * s + i * 90));
                p.box(0.36, 0, 0, 0.56, 0.42, 0.05, 0x7FE8FF);
                p.m.pop();
            }
        }
    }
}
