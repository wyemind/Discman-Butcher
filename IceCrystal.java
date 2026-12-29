package discman.client;

import net.minecraft.util.math.Vec3d;

final class IceCrystal {
    private static final int[] GLASS = {0x439BDB, 0x8DE2F0, 0xBDF5FF, 0x489FDC, 0x9679EE, 0x90DCF6};
    private IceCrystal() {}

    static void draw(Paint p, Vec3d base, Vec3d tip, double width, int seed, int opacity) {
        Vec3d axis = tip.subtract(base).normalize();
        if (axis.lengthSquared() < 0.01 || opacity <= 0) return;
        Vec3d u = axis.crossProduct(Math.abs(axis.y) > 0.9 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0)).normalize();
        Vec3d v = axis.crossProduct(u);
        Vec3d waist = base.lerp(tip, 0.54 + 0.045 * (seed % 4));
        Vec3d[] foot = new Vec3d[6], rim = new Vec3d[6];
        for (int i = 0; i < rim.length; i++) {
            double a = i * Math.PI / 3 + seed * 0.59;
            Vec3d offset = u.multiply(Math.cos(a) * width).add(v.multiply(Math.sin(a) * width));
            foot[i] = base.add(offset.multiply(0.55));
            rim[i] = waist.add(offset).add(axis.multiply((i % 3 - 1) * width * 0.38));
        }
        for (int i = 0; i < rim.length; i++) {
            int j = (i + 1) % rim.length;
            int color = GLASS[Math.floorMod(i + seed, GLASS.length)];
            p.add(foot[i], foot[j], rim[j], rim[i], 0x527FBA, color, opacity * 2 / 3, opacity);
            p.add(rim[i], rim[j], tip, tip, color, 0xDDFBFF, opacity, opacity * 4 / 5);
            if ((i + seed) % 3 == 0) {
                p.tube(foot[i], rim[i], width * 0.047, width * 0.035, 4, 0xADEEFF, opacity, true);
                p.tube(rim[i], tip, width * 0.04, 0, 4, 0xE5FCFF, opacity, true);
            }
        }
    }
}
