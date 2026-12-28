package discman;

import net.minecraft.util.math.Vec3d;

/** Общие координаты солнца для сервера, камеры и рендера. */
public final class SolarDive {
    public static final int MOUNT = 14, DIVE = 36, JUMP = 78, IMPACT = 105, END = 151;
    public static final double RADIUS = 3.2;
    private static final double DISTANCE = 28, ALTITUDE = 33;
    private SolarDive() {}

    public static Vec3d sun(Vec3d target, float yaw, double time) {
        double lead = clamp((time - MOUNT) / (DIVE - MOUNT));
        double dive = clamp((time - DIVE) / (IMPACT - DIVE));
        double forward = DISTANCE + 4 * (1 - lead) - DISTANCE * Math.pow(dive, 1.65);
        double height = ALTITUDE + Math.sin(lead * Math.PI) * 2 - (ALTITUDE - RADIUS) * dive * dive;
        return target.subtract(Vec3d.fromPolar(0, yaw).multiply(forward)).add(0, height, 0);
    }

    public static Vec3d rider(Vec3d target, float yaw, double time) {
        if (time <= JUMP) return sun(target, yaw, time).add(0, RADIUS * 0.96, 0);
        Vec3d start = rider(target, yaw, JUMP);
        Vec3d forward = Vec3d.fromPolar(0, yaw);
        Vec3d side = new Vec3d(-forward.z, 0, forward.x);
        Vec3d landing = target.subtract(forward.multiply(7)).add(side.multiply(7));
        double progress = clamp((time - JUMP) / 26);
        Vec3d horizontal = start.lerp(landing, 1 - (1 - progress) * (1 - progress));
        double y = start.y + (landing.y - start.y) * progress * progress + Math.sin(Math.PI * progress) * 6;
        return new Vec3d(horizontal.x, y, horizontal.z);
    }

    private static double clamp(double value) { return Math.max(0, Math.min(1, value)); }
}
