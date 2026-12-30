package discman.client;

import discman.Skills;
import discman.Skills2;
import net.minecraft.util.math.Vec3d;

final class DiscScenes {
    private static final int[] NIGHT = {0x25183D, 0x142E52, 0x16243A, 0x6E452D, 0x542020, 0x182C48, 0x143948};
    private static final int[] HORIZON = {0x9F649A, 0x76BDE4, 0x597D9B, 0xF5C47F, 0xD85832, 0x596E91, 0x5DAB91};
    private static final double TURN = Math.PI * 2;

    private DiscScenes() {}

    static void render(Paint p, int disc, float time, boolean window) {
        if (window) sky(p, disc, time);
        switch (disc) {
            case Skills.AMETHYST -> geode(p, time);
            case Skills2.DIAMOND -> icePalace(p, time);
            case Skills.COPPER -> storm(p, time);
            case Skills.GOLD -> cloudPalace(p, time);
            case Skills2.NETHERITE -> volcano(p, time, window);
            case Skills2.LAPIS -> ship(p, time);
            case Skills2.EMERALD -> ruins(p, time);
            default -> { }
        }
    }

    private static void sky(Paint p, int disc, float time) {
        int dark = NIGHT[disc], haze = HORIZON[disc];
        p.quad4(point(-1, -.02, -.89), point(1, -.02, -.89), point(1, 1.48, -.89), point(-1, 1.48, -.89),
                haze, haze, dark, dark, 255);
        for (int i = 0; i < 3; i++) {
            int color = Paint.mix(dark, haze, .4 + i * .13);
            Vec3d previous = point(-1, .34 + i * .10, -.86 + i * .04);
            for (int j = 1; j <= 12; j++) {
                double x = -1 + j / 6.0;
                double y = .37 + i * .10 + Math.sin(j * 1.03 + i * 1.4) * .13
                        + Math.cos(j * .66 + i * 2.2) * .10;
                Vec3d next = point(x, y, previous.z);
                p.quad4(previous.add(0, -.58, 0), next.add(0, -.58, 0), next, previous, color, color, dark, haze, 255);
                previous = next;
            }
        }
        int orb = disc == Skills2.DIAMOND || disc == Skills2.LAPIS ? 0xCEDFFA : 0xFFE2A3;
        Vec3d center = point(.57, 1.08 + Math.sin(time * .006) * .045, -.81);
        p.ball(center, .11, .13, .037, orb, 255, true);
    }

    private static void terrain(Paint p, int dark, int light) {
        p.box(0, .019, 0, 1.96, .07, 1.64, dark);
        p.box(0, .06, -.08, 1.69, .04, 1.30, light);
    }

    private static void geode(Paint p, float time) {
        terrain(p, 0x30293E, 0x504460);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            double pulse = .5 + .5 * Math.sin(time * .055 + i * 1.47);
            Vec3d foot = point(Math.cos(a) * .62, .095, Math.sin(a) * .49);
            Vec3d middle = foot.add(Math.cos(a) * -.16, .37 + i % 3 * .19, Math.sin(a) * -.12);
            Vec3d tip = middle.add(Math.cos(a) * -.075, .19, Math.sin(a) * -.065);
            int shade = Paint.mix(0x64398F, 0xBA6FF0, pulse * .74);
            p.tube(foot, middle, .15, .12, 6, shade, 255, false);
            p.tube(middle, tip, .12, .002, 6, Paint.mix(shade, 0xF2CBFF, .48), 255, false);
        }
        double y = .68 + Math.sin(time * .073) * .07;
        Vec3d gem = point(0, y, .06);
        p.tube(gem.add(0, -.24, 0), gem, .002, .202, 5, 0xB279F4, 255, false);
        p.tube(gem, gem.add(0, .29, 0), .202, .002, 5, 0xE0B8FF, 255, false);
        p.ring(gem, .33, .021, .55, time * .034, 0xC19BFF, 110);
    }

    private static void icePalace(Paint p, float time) {
        terrain(p, 0x295177, 0x4D8AAB);
        p.box(0, .16, -.11, 1.48, .17, .9, 0x84C3DD);
        for (int i = 0; i < 3; i++) {
            double x = (i - 1) * .49, z = i == 1 ? -.22 : 0;
            double top = i == 1 ? .99 : .73;
            p.box(x, (.23 + top) * .5, z, i == 1 ? .32 : .26, top - .23, .36, 0x72BADB);
            p.tube(point(x, top, z), point(x, top + .29, z), .23, .007, 4, 0xC9EEFA, 255, false);
            p.box(x, top - .19, z + .181, .09, .27, .019, 0x325886);
        }
        for (int i = 0; i < 3; i++) {
            double angle = time * .032 + i * 2.1, x = Math.cos(angle) * .72, z = Math.sin(angle) * .51;
            Vec3d center = point(x, .41 + .11 * Math.sin(angle * 2), z);
            p.tube(center.add(0, -.12, 0), center, .004, .076, 4, 0x55C6F1, 194, false);
            p.tube(center, center.add(0, .145, 0), .076, .005, 4, 0xCBF8FF, 217, false);
        }
    }

    private static void storm(Paint p, float time) {
        terrain(p, 0x333C4E, 0x5C6D79);
        Vec3d left = point(-.57, .92, .13), right = point(.57, .92, -.17);
        for (Vec3d end : new Vec3d[]{left, right}) {
            Vec3d foot = point(end.x, .08, end.z);
            p.tube(foot, end.add(0, -.17, 0), .12, .055, 4, 0x9A5F44, 255, false);
            for (int s = 0; s < 3; s++) {
                double y = .32 + .16 * s;
                p.box(end.x, y, end.z, .245 - s * .03, .055, .19, 0xC68A59);
            }
            p.ball(end, .15, .106, .15, 0x92CED7, 255, false);
            p.tube(end.add(0, .04, 0), end.add(0, .25, 0), .055, .015, 6, 0xE4E6A3, 255, false);
        }
        Vec3d previous = left;
        int color = (Math.sin(time * .24) > .62) ? 0xD5F9FF : 0x55A4DE;
        for (int j = 1; j <= 9; j++) {
            double f = j / 9.0;
            Vec3d next = left.lerp(right, f).add(0, Math.sin(f * Math.PI) *
                    (.16 * Math.sin(j * 2.7 + time * .42) + .21), .10 * Math.sin(j * Math.PI / 9) * Math.sin(time * .16 + j));
            p.link(previous, next, .028, color);
            previous = next;
        }
    }

    private static void cloudPalace(Paint p, float time) {
        for (int i = 0; i < 5; i++) {
            double x = (i - 2) * .31 + .076 * Math.sin(time * .043 + i);
            double y = .18 + .085 * (i % 2), z = -.19 + (i % 3) * .24;
            p.ball(point(x, y, z), .24, .12, .30, 0xFFE4B4, 255, false);
            p.ball(point(x - .115, y + .09, z + .12), .17, .14, .18, 0xFFF1D2, 255, false);
        }
        p.box(0, .36, -.04, 1.11, .095, .79, 0xD39948);
        p.box(0, .46, -.02, .86, .115, .62, 0xF3C96F);
        p.box(0, .85, -.21, .53, .78, .135, 0xA95E2D);
        p.box(0, .69, .005, .55, .10, .45, 0xB65344);
        p.box(0, 1.17, -.28, .63, .13, .19, 0xFFD883);
        for (double x : new double[]{-.38, .38}) {
            p.tube(point(x, .44, .03), point(x, .88, .03), .074, .059, 6, 0xE4B057, 255, false);
            p.ball(point(x, .92, .03), .067, .071, .067, 0xFFF0BB, 255, false);
        }
        p.ring(point(0, 1.30 + .03 * Math.sin(time * .04), -.18), .24, .019, .40, time * .018, 0xF8D984, 150);
    }

    private static void volcano(Paint p, float time, boolean window) {
        terrain(p, 0x282233, 0x4D3642);
        Vec3d base = point(-.19, .09, -.12), summit = point(-.19, .94, -.12);
        p.tube(base, summit, .68, .234, 8, 0x4C3543, 255, false);
        p.tube(summit.add(0, -.055, 0), summit, .182, .187, 10, 0xFF742B, 255, true);
        Vec3d previous = summit.add(.064, .011, .16);
        for (int i = 1; i <= 8; i++) {
            double f = i / 8.0, x = -.12 + .68 * f + .073 * Math.sin(i * 1.1 + time * .07);
            double y = Math.max(.102, .97 - .94 * f), z = .10 + .52 * f;
            Vec3d next = point(x, y, z);
            double h = .5 + .5 * Math.sin(time * .18 - i * .67);
            if (i > 4) next = next.add(0, -.08 * Math.sin(Math.PI * f), 0);
            p.tube(previous, next, .051, .067, 6, Paint.mix(0xEE421E, 0xFFBD55, h), 255, true);
            previous = next;
        }
        if (!window) {
            float pulse = (float) (.5 + .5 * Math.sin(time * .12));
            p.halo(summit, .22, 0xFF6D24, (int) (21 + pulse * 34));
        }
    }

    private static void ship(Paint p, float time) {
        double clock = time * .071;
        for (int row = 0; row < 7; row++) {
            double start = -.77 + row * .22, end = start + .225;
            for (int i = 0; i < 9; i++) {
                double x = -.978 + i * .217, next = x + .219;
                Vec3d a = point(x, swell(x, start, clock), start), b = point(next, swell(next, start, clock), start);
                Vec3d c = point(next, swell(next, end, clock), end), d = point(x, swell(x, end, clock), end);
                int deep = 0x204F7E, light = 0x62BED5;
                p.quad4(a, b, c, d, Paint.mix(deep, light, a.y * 2.8), Paint.mix(deep, light, b.y * 2.8),
                        Paint.mix(deep, light, c.y * 2.8), Paint.mix(deep, light, d.y * 2.8), 255);
            }
        }
        p.m.push();
        p.m.translate(.043 * Math.sin(clock), .223 + .056 * Math.sin(clock * .79), .045);
        p.m.multiply(net.minecraft.util.math.Vec3f.POSITIVE_Z.getDegreesQuaternion((float) (8.5 * Math.sin(clock))));
        p.m.multiply(net.minecraft.util.math.Vec3f.POSITIVE_Y.getDegreesQuaternion(-13));
        p.box(0, .163, 0, 1.03, .177, .461, 0x725441);
        p.tube(point(-.49, .163, 0), point(-.71, .21, 0), .234, .010, 4, 0x825741, 255, false);
        p.tube(point(.49, .161, 0), point(.68, .22, 0), .23, .023, 4, 0x8B654C, 255, false);
        p.box(0, .25, 0, .91, .062, .40, 0xBC9969);
        mast(p, -.29, .64, .52, clock);
        mast(p, .22, .97, .68, clock + 1);
        p.m.pop();
    }

    private static double swell(double x, double z, double clock) {
        return .145 + .052 * Math.sin(clock + x * 4.7 + z * 4) + .035 * Math.sin(clock * 1.3 - z * 8 + x * 2.1);
    }

    private static void mast(Paint p, double x, double height, double sail, double clock) {
        p.tube(point(x, .24, 0), point(x, height + .15, 0), .039, .017, 6, 0x78523C, 255, false);
        p.tube(point(x, height + .03, -sail * .5), point(x, height + .03, sail * .5), .021, .014, 5, 0xAB8157, 255, false);
        Vec3d oldTop = point(x, height, -sail * .48), oldBottom = point(x + .028, height - .32, -sail * .43);
        for (int i = 1; i <= 6; i++) {
            double f = i / 6.0, down = .31 + .078 * Math.sin(f * Math.PI);
            double bulge = (.104 + .039 * Math.sin(clock + f * 4)) * Math.sin(f * Math.PI);
            Vec3d top = point(x + bulge * .43, height, (f - .5) * sail * .96);
            Vec3d bottom = point(x + .028 + bulge, height - down, (f - .5) * sail * .86);
            int sailColor = i % 3 == 2 ? 0xA8BECD : 0xD1DCDF;
            p.quad(oldTop, top, bottom, oldBottom, sailColor, 255);
            oldTop = top;
            oldBottom = bottom;
        }
    }

    private static void ruins(Paint p, float time) {
        terrain(p, 0x354C3D, 0x4D7557);
        p.box(0, .139, -.04, 1.40, .15, .79, 0x57796A);
        for (int i = 0; i < 2; i++) {
            double x = i == 0 ? -.48 : .48;
            for (int j = 0; j < 5; j++) {
                p.box(x + Math.sin(j * 1.12) * .024, .28 + j * .172, -.13, .26, .154, .32,
                        Paint.mix(0x596C63, 0xB5C39F, j * .13));
            }
            for (int j = 0; j < 5; j++) {
                double drift = .043 * Math.sin(j * 1.08 + time * .055);
                p.ball(point(x + Math.sin(j * 1.07) * .14 + drift, .38 + j * .132, .04), .106, .077, .081,
                        j % 2 == 0 ? 0x316F51 : 0x659865, 255, false);
            }
        }
        p.box(0, 1.086, -.13, 1.31, .155, .30, 0x809B82);
        Vec3d gem = point(0, .62 + .064 * Math.sin(time * .059), .075);
        p.tube(gem.add(0, -.25, 0), gem, .003, .18, 4, 0x28B788, 255, false);
        p.tube(gem, gem.add(0, .21, 0), .18, .002, 4, 0x9AEDBA, 255, false);
        for (int i = 0; i < 3; i++) {
            double angle = time * .044 + i * TURN / 3;
            Vec3d glow = gem.add(Math.cos(angle) * .28, Math.sin(angle * 2) * .058, Math.sin(angle) * .21);
            p.ball(glow, .037, .048, .035, 0x9EFAD8, 255, true);
        }
    }

    private static Vec3d point(double x, double y, double z) { return new Vec3d(x, y, z); }
}
