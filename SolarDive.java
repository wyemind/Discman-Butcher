package discman;

import net.minecraft.util.math.Vec3d;

/** Общие координаты солнца для сервера, камеры и рендера. */
public final class SolarDive {
    public static final int JUMP = 77, IMPACT = 105, END = 151;
    public static final double RADIUS = 3.2;
    private SolarDive() {}

    public static Vec3d sun(Vec3d target, float yaw, double time) {
        double progress = clamp((time - 25) / (IMPACT - 25));
        double travel = progress * progress;
        return target.subtract(Vec3d.fromPolar(0, yaw).multiply(22 * (1 - travel)))
                .add(0, 25 * (1 - travel) + RADIUS * travel, 0);
    }

    public static Vec3d rider(Vec3d target, float yaw, double time) {
        if (time <= JUMP) return sun(target, yaw, time).add(0, RADIUS * 0.88, 0);
        Vec3d start = rider(target, yaw, JUMP);
        Vec3d forward = Vec3d.fromPolar(0, yaw);
        Vec3d landing = target.subtract(forward.multiply(6)).add(-forward.z * 4, 0, forward.x * 4);
        double progress = clamp((time - JUMP) / 26);
        return start.lerp(landing, progress).add(0, Math.sin(Math.PI * progress) * 4, 0);
    }

    private static double clamp(double value) { return Math.max(0, Math.min(1, value)); }
}
