package discman.client;

import discman.FxEntity;
import discman.SolarDive;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

final class HeatEffects {
    static void leap(Paint p, float time) {
        double f = MathHelper.clamp(time / 20.0, 0, 1);
        double fade = (1 - f) * (1 - f);
        double radius = .28 + 1.65 * (1 - (1 - f) * (1 - f));
        Vec3d center = new Vec3d(0, .1 - .34 * f, 0);
        p.ring(center, radius, .105 * (1 - f), 0, 0, 0xFF692A, (int) (242 * fade));
        p.ring(center.add(0, .025, 0), radius * .89, .04, 0, 0, 0xFFE1A0, (int) (248 * fade));
        for (int i = 0; i < 9; i++) {
            double angle = i * 2 * Math.PI / 9 + .55 * f;
            Vec3d radial = new Vec3d(Math.cos(angle), 0, Math.sin(angle));
            Vec3d edge = new Vec3d(-radial.z, 0, radial.x);
            Vec3d root = center.add(radial.multiply(radius * .42));
            Vec3d bend = center.add(radial.multiply(radius * .72)).add(edge.multiply(.15)).add(0, .24, 0);
            Vec3d tip = center.add(radial.multiply(radius)).add(edge.multiply(.29)).add(0, .55 * fade, 0);
            p.ribbon(root, bend, edge.multiply(.08), edge.multiply(.13), 0xFFF1B3, 0xFF4624,
                    (int) (220 * fade), (int) (160 * fade));
            p.ribbon(bend, tip, edge.multiply(.13), Vec3d.ZERO, 0xFFAA42, 0xEC3223, (int) (160 * fade), 0);
        }
    }

    private static final Identifier PLASMA = new Identifier("discman", "textures/atmosphere/solar_surface.png");
    private static final Vec3d UP = new Vec3d(0, 1, 0);
    private HeatEffects() {}

    static void magma(FxEntity e, Paint p, Vec3d camera, float time) {
        if (e.kind() == FxEntity.MAGMA_TRAIL) {
            flow(e, p, time);
            return;
        }
        boolean moving = e.kind() == FxEntity.MAGMA;
        double life = moving ? 1 : MathHelper.clamp((160 - time) / 28.0, 0, 1);
        if (life <= 0) return;
        double size = (moving ? 0.94 : 0.36) * (0.73 + 0.27 * life);
        pool(p, e.getId(), time, size, life, moving);
        if (!moving) return;
        for (int i = 0; i < 10; i++) {
            double phase = (time * (0.07 + (i % 3) * .012) + i * 0.618) % 1;
            double angle = i * 2.4 + time * .043;
            Vec3d radial = new Vec3d(Math.cos(angle), 0, Math.sin(angle));
            Vec3d base = radial.multiply(size * (.26 + .44 * phase)).add(0, .05 + phase * .34, 0);
            Vec3d bend = base.add(radial.multiply(.09 + .24 * phase)).add(0, .18 + .21 * phase, 0);
            Vec3d tip = bend.add(radial.multiply(.18 * phase)).add(0, .23 + phase * .21, 0);
            Vec3d blade = UP.crossProduct(camera.subtract(base)).normalize().multiply(.11 + phase * .12);
            int alpha = (int) (154 * Math.sin(Math.PI * phase));
            p.ribbon(base, bend, blade.multiply(.70), blade, 0xFFE284, 0xF35D29, alpha / 2, alpha);
            p.ribbon(bend, tip, blade, Vec3d.ZERO, 0xFFA84A, 0xCB3A27, alpha, 0);
        }
    }

    private static void pool(Paint p, int seed, float time, double radius, double life, boolean active) {
        double y = active ? .10 : .052;
        Vec3d center = new Vec3d(0, y, 0);
        for (int i = 0; i < 20; i++) {
            Vec3d a = poolEdge(i, radius, time, seed), b = poolEdge(i + 1, radius, time, seed);
            Vec3d rimA = center.add(a), rimB = center.add(b);
            Vec3d hotA = center.add(a.multiply(.79)).add(0, .01, 0), hotB = center.add(b.multiply(.79)).add(0, .01, 0);
            p.glow(center, center, rimB, rimA, 0x441F20, (int) (242 * life));
            Vec3d core = center.add(0, .02, 0);
            p.add(core, core, hotB, hotA, 0xFFC653, 0xC43F18, (int) (210 * life), (int) (169 * life));
            if ((i + seed) % 3 != 0)
                p.add(hotA, hotB, rimB, rimA, 0xFF962B, 0x71222A, (int) (183 * life), 0);
        }
        for (int i = 0; i < (active ? 14 : 4); i++) {
            double angle = i * 2.39996 + seed * .31 + time * .035;
            double spread = radius * (.15 + (i % 5) * .15);
            Vec3d near = center.add(Math.cos(angle) * spread * .49, .027, Math.sin(angle) * spread * .49);
            Vec3d far = center.add(Math.cos(angle + .22) * spread, .031, Math.sin(angle + .22) * spread);
            double beat = .45 + .55 * Math.sin(time * .15 + i * 2.2);
            p.tube(near, far, .037 * radius, 0, 6, 0xFFE196, (int) (life * (138 + beat * 74)), true);
        }
    }

    private static Vec3d poolEdge(int i, double radius, float time, int seed) {
        double angle = i * Math.PI / 10;
        double r = radius * (1 + .13 * Math.sin(angle * 3 - time * .12 + seed) + .11 * Math.sin(angle * 5 + time * .087));
        return new Vec3d(Math.cos(angle) * r, 0, Math.sin(angle) * r);
    }

    private static void flow(FxEntity e, Paint p, float time) {
        double fade = MathHelper.clamp((160 - time) / 32.0, 0, 1);
        if (fade <= 0 || e.length() <= .1) return;
        Vec3d dir = Vec3d.fromPolar(e.aimPitch(), e.aimYaw());
        Vec3d side = new Vec3d(-dir.z, 0, dir.x).normalize();
        Vec3d start = new Vec3d(0, .075, 0).subtract(dir.multiply(.038));
        int seed = e.getId();
        int count = MathHelper.clamp((int) Math.ceil(e.length() * 5), 1, 8);
        for (int i = 0; i < count; i++) {
            double s = i / (double) count, f = (i + 1.0) / count;
            Vec3d a = start.add(dir.multiply(s * (e.length() + .076)));
            Vec3d b = start.add(dir.multiply(f * (e.length() + .076)));
            double width = .30 + .16 * fade;
            Vec3d bank1 = side.multiply(width * (1 + .15 * Math.sin(seed + i * 1.33)));
            Vec3d bank2 = side.multiply(width * (1 + .15 * Math.sin(seed + (i + 1) * 1.33)));
            p.glow(a.add(bank1), b.add(bank2), b.subtract(bank2), a.subtract(bank1),
                    0x551E22, (int) (228 * fade));
            p.ribbon(a.add(0, .028, 0), b.add(0, .028, 0), bank1.multiply(.78), bank2.multiply(.80),
                    Paint.mix(0xFA7632, 0xFFF098, .37 + .31 * Math.sin(time * .21 + i + seed)),
                    0xDF311A, (int) (202 * fade), (int) (202 * fade));
            Vec3d seam = side.multiply(.14 * Math.sin(time * .17 + seed + i * .66));
            p.tube(a.add(seam).add(0, .039, 0), b.add(seam).add(0, .042, 0),
                    .024, .018, 4, 0xFFCB67, (int) (130 * fade), true);
        }
    }

    static void sun(Paint p, Vec3d center, Vec3d camera, float yaw, float time) {
        double radius = SolarDive.RADIUS;
        float rotation = time * .0049f;
        for (int row = 0; row < 20; row++) for (int col = 0; col < 40; col++) {
            float u = col / 40f, v = row / 20f, nextU = (col + 1) / 40f, nextV = (row + 1) / 20f;
            p.textureQuad(PLASMA, false, sphere(center, radius, u, v), sphere(center, radius, nextU, v),
                    sphere(center, radius, nextU, nextV), sphere(center, radius, u, nextV),
                    u + rotation, v, nextU + rotation, nextV, 0xFFFFFF, 255);
        }
        AbilityLight.disc(p, center, camera, radius * 2.42, 0xFF6724, 67);
        for (int i = 0; i < 7; i++) {
            double phase = i * 2.39996 + time * (.018 + i % 3 * -.014);
            Vec3d radial = new Vec3d(Math.cos(phase), Math.sin(i * 2.1 + time * .014) * .7, Math.sin(phase)).normalize();
            Vec3d tangent = radial.crossProduct(UP).normalize();
            Vec3d last = null, lastWidth = null;
            int lastAlpha = 0;
            for (int j = 0; j <= 12; j++) {
                double f = j / 12.0, lift = Math.sin(Math.PI * f);
                Vec3d d = radial.multiply(.86 + lift * (.39 + i % 3 * .11)).add(tangent.multiply(f * 1.28 - .64));
                Vec3d next = center.add(d.multiply(radius));
                Vec3d width = camera.subtract(next).crossProduct(radial).normalize().multiply(radius * (.08 + .13 * lift));
                int alpha = (int) (196 * lift * (0.81 + Math.sin(time * .12 + i) * .19));
                if (last != null) p.ribbon(last, next, lastWidth, width, i % 2 == 0 ? 0xFFDD75 : 0xFF9A37,
                        0xC03E28, lastAlpha, alpha);
                last = next; lastWidth = width; lastAlpha = alpha;
            }
        }
        Vec3d back = SolarDive.sun(Vec3d.ZERO, yaw, Math.max(0, time - 8)).subtract(center);
        if (back.lengthSquared() < .03) return;
        Vec3d direction = back.normalize();
        Vec3d side = direction.crossProduct(UP).normalize();
        Vec3d up = direction.crossProduct(side);
        for (int i = 0; i < 8; i++) {
            double angle = i * 2.4 + time * .063;
            Vec3d offset = side.multiply(Math.cos(angle)).add(up.multiply(Math.sin(angle)));
            Vec3d a = center.add(offset.multiply(radius * .64));
            Vec3d b = a.add(back.multiply(1.05)).add(offset.multiply(.63));
            Vec3d c = b.add(back.multiply(1.6 + i % 3 * .66)).subtract(offset.multiply(.97));
            Vec3d width = camera.subtract(b).crossProduct(direction).normalize().multiply(.37 + i % 3 * .19);
            p.ribbon(a, b, width.multiply(.85), width, 0xFFCC6B, 0xE94417, 74, 139);
            p.ribbon(b, c, width, Vec3d.ZERO, 0xFF8F31, 0x942226, 139, 0);
        }
    }

    private static Vec3d sphere(Vec3d center, double radius, float u, float v) {
        double a = u * Math.PI * 2, b = (.5 - v) * Math.PI;
        return center.add(radius * Math.cos(b) * Math.cos(a), radius * Math.sin(b), radius * Math.cos(b) * Math.sin(a));
    }
}
