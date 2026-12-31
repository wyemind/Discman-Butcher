package discman.client;

import discman.FxEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

final class StageFloor {
    private static final Identifier AMETHYST_VEIL = new Identifier("discman", "textures/effect/amethyst_veil.png");

    private StageFloor() {}

    static void render(Paint p, int kind) {
        switch (kind) {
            case FxEntity.COPPER -> surface(p, 0x233640, 0x536D76, 0x789BA8, 24, 2.4, 17);
            case FxEntity.AMETHYST -> {
                double height = .027;
                p.textureQuad(AMETHYST_VEIL, true, new Vec3d(-25, height, -25), new Vec3d(-25, height, 25),
                        new Vec3d(25, height, 25), new Vec3d(25, height, -25), 0, 0, 1, 1, 0xFFFFFF, 255);
            }
            case FxEntity.GOLD -> surface(p, 0x946753, 0xDEA980, 0xF5CE9E, 27, 3.0, 29);
            case FxEntity.EMERALD_STAGE -> surface(p, 0x293F38, 0x647D63, 0xA1B086, 25, 2.5, 54);
            default -> { }
        }
    }

    private static void surface(Paint p, int shadow, int color, int highlight, double radius, double tile, int seed) {
        int count = (int) Math.ceil(radius / tile);
        for (int x = -count; x < count; x++) for (int z = -count; z < count; z++) {
            double d = Math.hypot((x + .5) * tile, (z + .5) * tile);
            if (d >= radius) continue;
            double pattern = .51 + .19 * Math.cos(x * .71 - z * .5 + seed) + .21 * Math.sin(x * 2.62 + z * 1.24);
            int near = Paint.mix(shadow, color, pattern);
            int far = Paint.mix(near, highlight, 0.11 + 0.12 * Math.sin(x * .41 + z * .39 + seed));
            Vec3d a = new Vec3d(x * tile, .026, z * tile);
            Vec3d b = a.add(tile, 0, 0), c = a.add(tile, 0, tile), e = a.add(0, 0, tile);
            int opacity = (int) (255 * Math.min(1, (radius - d) / (tile * 2)));
            if (opacity == 255) p.quad4(a, b, c, e, near, far, near, far, 255);
            else p.add(a, b, c, e, near, far, opacity, opacity);
            if (opacity < 100 || Math.floorMod(x * 71 + z * 31 + seed, 7) > 2) continue;
            Vec3d seam = a.add(tile * .13, .009, tile * .56);
            Vec3d end = a.add(tile * .82, .01, tile * .71);
            Vec3d ridge = seam.lerp(end, .47).add(0,0,tile * .16);
            p.tube(seam, ridge, .007, .019, 4, highlight, opacity / 3, true);
            p.tube(ridge, end, .019, 0, 4, highlight, opacity / 3, true);
        }
    }
}
