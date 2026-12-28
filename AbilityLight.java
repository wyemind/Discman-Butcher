package discman.client;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

final class AbilityLight {
    private static final Vec3d UP = new Vec3d(0, 1, 0);
    private AbilityLight() {}

    static void lightningBall(Paint p, Vec3d center, Vec3d camera, double radius, float t) {
        double pulse = 1 + 0.045 * Math.sin(t * 0.83);
        double r = radius * pulse;
        p.ball(center, r * 0.60, r * 0.60, r * 0.60, 0xD6F4FF, 185, true);
        p.ball(center, r * 0.84, r * 0.84, r * 0.84, 0x75C9FF, 75, true);
        disc(p, center, camera, r * 1.74, 0x97DBFF, 105);
        disc(p, center, camera, r * 0.70, 0xF5FCFF, 195);
        for (int i = 0; i < 7; i++) {
            double phase = i * 2.4 + t * (i % 2 == 0 ? 0.11 : -0.10);
            Vec3d radial = new Vec3d(Math.cos(phase), 0.60 * Math.sin(i * 1.8 + t * 0.08), Math.sin(phase)).normalize();
            Vec3d tangent = radial.crossProduct(UP).normalize();
            Vec3d cross = tangent.crossProduct(radial);
            double span = 0.72 + 0.45 * Math.sin(i * 1.1 + t * 0.12);
            Vec3d last = null;
            for (int k = 0; k <= 9; k++) {
                double angle = (k / 9.0 - 0.5) * span * Math.PI;
                double jitter = Math.sin(k * 13.1 + i * 6.4 + t * 1.1) * 0.14;
                Vec3d arc = radial.multiply(Math.cos(angle)).add(tangent.multiply(Math.sin(angle))).add(cross.multiply(jitter));
                Vec3d point = center.add(arc.multiply(r * (0.86 + 0.10 * Math.sin(k * 1.9 + t * .9))));
                if (last != null) p.beam(last, point, r * 0.035, 0xEFFCFF, 0x388FFF);
                last = point;
            }
        }
    }

    static void disc(Paint p, Vec3d center, Vec3d camera, double radius, int color, int alpha) {
        Vec3d normal = camera.subtract(center).normalize();
        if (normal.lengthSquared() < 0.1) normal = new Vec3d(0, 0, 1);
        Vec3d side = perpendicular(normal), up = normal.crossProduct(side);
        for (int i = 0; i < 20; i++) {
            double a = i * Math.PI / 10, b = (i + 1) * Math.PI / 10;
            Vec3d left = side.multiply(Math.cos(a) * radius).add(up.multiply(Math.sin(a) * radius));
            Vec3d right = side.multiply(Math.cos(b) * radius).add(up.multiply(Math.sin(b) * radius));
            p.add(center, center, center.add(right.multiply(0.42)), center.add(left.multiply(0.42)),
                    color, color, alpha, alpha / 3);
            p.add(center.add(left.multiply(0.42)), center.add(right.multiply(0.42)),
                    center.add(right), center.add(left), color, color, alpha / 3, 0);
        }
    }

    static void laser(Paint p, Vec3d start, Vec3d end, Vec3d camera, double radius, float t) {
        double range = start.distanceTo(end);
        if (range < 0.1) return;
        Vec3d direction = end.subtract(start).normalize();
        double pulse = 1 + 0.09 * Math.sin(t * 1.4);
        p.beam(start, end, radius * pulse, 0xF8F5FF, 0xA97AFF);
        Vec3d side = direction.crossProduct(camera.subtract(start)).normalize();
        if (side.lengthSquared() < 0.1) side = perpendicular(direction);
        Vec3d face = direction.crossProduct(side);
        for (int strand = 0; strand < 4; strand++) {
            double offset = strand * Math.PI / 2 + t * 0.17;
            int color = strand % 2 == 0 ? 0x83E9FF : 0xF470EC;
            Vec3d last = start;
            for (int i = 1; i <= 18; i++) {
                double f = i / 18.0;
                double angle = f * 11 + offset;
                double spread = radius * (0.67 + 0.28 * Math.sin(Math.PI * f));
                Vec3d point = start.lerp(end, f)
                        .add(side.multiply(Math.cos(angle) * spread))
                        .add(face.multiply(Math.sin(angle) * spread));
                p.tube(last, point, radius * 0.08, radius * 0.08, 4, color, 150, true);
                last = point;
            }
        }
        for (int i = 0; i < 4; i++) {
            double head = ((t * 0.92 + i * range / 4) % range) / range;
            double tail = Math.max(0, head - (1.1 + radius) / range);
            Vec3d a = start.lerp(end, tail), b = start.lerp(end, head);
            Vec3d width = side.multiply(radius * 0.78);
            p.add(b.add(width), b.subtract(width), a.subtract(width), a.add(width), 0xFCFEFF, 0x9367F6, 185, 0);
        }
        disc(p, start, camera, radius * 3.3, 0xDAB1FF, 74);
    }

    static void breath(Paint p, Vec3d axis, Vec3d camera, double length, float t) {
        Vec3d side = perpendicular(axis), up = axis.crossProduct(side);
        Vec3d mouth = side.multiply(0.14).add(0, -0.17, 0);
        for (int i = 0; i < 28; i++) {
            double phase = (t * (0.067 + 0.008 * (i % 5)) + i * 0.618034) % 1;
            double angle = i * 2.399963 + Math.sin(t * 0.19 + i) * 0.49;
            Vec3d radial = side.multiply(Math.cos(angle)).add(up.multiply(Math.sin(angle)));
            double head = length * phase;
            double tail = Math.max(0, head - 0.7 - (0.38 + i % 4 * 0.23) * phase);
            int alpha = (int) (183 * MathHelper.clamp((1 - phase) * 4, 0, 1));
            if (head < 0.08 || alpha < 3) continue;
            int hot = i % 3 == 0 ? 0xFFE6A5 : 0xFFAD44;
            Vec3d lastPoint = null, lastWidth = null;
            int lastAlpha = 0;
            for (int sample = 0; sample <= 6; sample++) {
                double u = sample / 6.0;
                double distance = tail + (head - tail) * u;
                Vec3d point = mouth.add(flamePoint(axis, radial, distance, length, i, t));
                Vec3d blade = axis.crossProduct(camera.subtract(point)).normalize();
                if (blade.lengthSquared() < 0.1) blade = axis.crossProduct(radial);
                double envelope = Math.pow(Math.sin(Math.PI * u), 0.75);
                double width = (0.11 + phase * (0.20 + i % 4 * 0.044)) * envelope;
                Vec3d spread = blade.multiply(width);
                int opacity = (int) (alpha * envelope * (1 - 0.42 * u));
                if (lastPoint != null) {
                    int red = Paint.mix(0xFF902F, 0xC93624, u * 0.8 + phase * 0.2);
                    p.ribbon(lastPoint, point, lastWidth, spread, hot, red, lastAlpha, opacity);
                }
                lastPoint = point;
                lastWidth = spread;
                lastAlpha = opacity;
            }
        }
        disc(p, mouth.add(axis.multiply(0.40)), camera, 0.40, 0xFF8A28, 64);
    }

    private static Vec3d flamePoint(Vec3d axis, Vec3d radial, double distance, double length, int i, float t) {
        double phase = distance / length;
        double spread = phase * (0.72 + 0.18 * (i % 7))
                + Math.sin(distance * 1.65 - t * 0.51 + i) * 0.26 * phase;
        return axis.multiply(distance).add(radial.multiply(spread)).add(0, 0.28 * phase * phase, 0);
    }

    private static Vec3d perpendicular(Vec3d v) {
        return v.crossProduct(Math.abs(v.y) > 0.92 ? new Vec3d(1, 0, 0) : UP).normalize();
    }
}
