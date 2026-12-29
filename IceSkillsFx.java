package discman.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

final class IceSkillsFx {
    private IceSkillsFx() {}

    static void wave(Paint paint, Vec3d forward, Vec3d camera, float time) {
        Vec3d across = new Vec3d(-forward.z, 0, forward.x);
        List<Spike> facets = new ArrayList<>();
        for (int row = 0; row < 5; row++) {
            double elapsed = time - row * 3.0 - 1;
            double rise = MathHelper.clamp(elapsed / 6, 0, 1);
            double fade = MathHelper.clamp((38 + row * 2 - time) / 13, 0, 1);
            if (rise <= 0.02 || fade <= 0) continue;
            rise = 1 - (1 - rise) * (1 - rise);
            double reach = row + 1.5;
            Vec3d center = forward.multiply(reach);
            for (int i = 0; i < 5; i++) {
                int seed = row * 5 + i;
                double lateral = (i - 2) * (0.32 + row * 0.05) + Math.sin(seed * 1.83) * 0.17;
                Vec3d foot = center.add(across.multiply(lateral))
                        .add(forward.multiply(Math.sin(seed * 2.44) * 0.26)).add(0, 0.024, 0);
                double height = (0.64 + row * 0.24 + (i % 3) * 0.35) * rise;
                Vec3d tip = foot.add(forward.multiply((0.20 + row * 0.12) * rise))
                        .add(across.multiply(lateral * 0.46 * rise)).add(0, height, 0);
                facets.add(new Spike(foot, tip, (0.16 + row * 0.025 + (i % 2) * 0.075) * rise,
                        seed, (int) (126 * fade)));
            }
            if (elapsed < 16) {
                double crack = MathHelper.clamp(elapsed / 9, 0, 1);
                int glow = (int) (130 * MathHelper.clamp((16 - elapsed) / 8, 0, 1));
                Vec3d root = center.add(0, 0.037, 0);
                for (int sign : new int[]{-1, 1}) {
                    Vec3d fork = root.add(across.multiply(sign * 0.45 * crack)).add(forward.multiply(-0.2 * crack));
                    Vec3d edge = root.add(across.multiply(sign * (0.85 + row * 0.2) * crack)).add(forward.multiply(0.23 * crack));
                    paint.tube(root, fork, 0.026, 0.018, 4, 0xD5F9FF, glow, true);
                    paint.tube(fork, edge, 0.018, 0, 4, 0x97D6FF, glow, true);
                }
            }
        }
        facets.sort(Comparator.comparingDouble((Spike spike) -> spike.base.squaredDistanceTo(camera)).reversed());
        for (Spike spike : facets)
            IceCrystal.draw(paint, spike.base, spike.tip, spike.width, spike.seed, spike.opacity);
    }

    static void projectile(Paint paint, Vec3d direction, Vec3d camera, float time, int seed) {
        Vec3d head = direction.multiply(0.25), base = direction.multiply(-0.23);
        IceCrystal.draw(paint, base, head, 0.091, seed, 171);
        Vec3d side = direction.crossProduct(camera).normalize();
        if (side.lengthSquared() < 0.01) {
            Vec3d axis = Math.abs(direction.y) > 0.92 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0);
            side = direction.crossProduct(axis).normalize();
        }
        Vec3d up = direction.crossProduct(side);
        double length = Math.min(1.75, time * 0.73);
        if (length <= 0.02) return;
        Vec3d tail = base.subtract(direction.multiply(length));
        Vec3d mid = base.lerp(tail, 0.46);
        paint.ribbon(tail, mid, side.multiply(0.014), side.multiply(0.102), 0xDEF4FF, 0x799FFF, 0, 125);
        paint.ribbon(mid, base, side.multiply(0.102), side.multiply(0.053), 0xFFFFFF, 0x76D9FF, 125, 193);
        paint.ribbon(mid, base, up.multiply(0.076), up.multiply(0.039), 0xE2F8FF, 0xA185FC, 74, 128);
        AbilityLight.disc(paint, head, camera, 0.175, 0x9DE6FF, 57);
    }

    private record Spike(Vec3d base, Vec3d tip, double width, int seed, int opacity) {}
}
