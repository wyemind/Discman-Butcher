package discman.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

final class PassiveLegArmor {
    private static final double TAU = Math.PI * 2;
    private static final int[] OBSIDIAN = {0x292635, 0x343040, 0x242430, 0x181B25, 0x403745};
    private static final double[][] SCALE = {{0, -.59}, {.49, -.29}, {.52, .23}, {0, .58}, {-.49, .27}, {-.47, -.26}};

    private PassiveLegArmor() {}

    static void ice(Paint p, MatrixStack m, ModelPart leg, float frost, float age, int side) {
        m.push();
        leg.rotate(m);
        for (int layer = 0; layer < 4; layer++) {
            float grow = grow(frost, layer * .20f, .34f);
            if (grow <= 0) continue;
            double foot = .753 - layer * .162;
            double tip = foot - (.115 + .124 * grow);
            double radius = (layer == 0 ? .191 : .151) + grow * (.051 - layer * .003);
            double crest = radius + .053 * grow;
            for (int facet = 0; facet < 6; facet++) {
                double a = facet * TAU / 6 - Math.PI / 2 + side * (.09 + layer * .15);
                double spread = .40 + (facet % 3) * .055;
                Vec3d root = radial(a, foot + .012, radius - .022);
                Vec3d shoulderA = radial(a - spread, foot - .083 * grow, radius);
                Vec3d shoulderB = radial(a + spread, foot - .101 * grow, radius);
                Vec3d ridge = radial(a, foot - .058 * grow, crest);
                Vec3d point = radial(a + side * .11 * grow, tip - (facet % 3) * .029 * grow, radius + .071 * grow);
                double gleam = .5 + .5 * Math.sin(age * .112 - layer * 1.06 + facet * .84);
                int bright = Paint.mix(0x408ED9, 0xBFF7FF, .36 + .31 * gleam);
                int alpha = (int) (230 * grow);
                p.add(root, shoulderA, point, ridge, 0x15519B, bright, alpha, alpha);
                p.add(root, ridge, point, shoulderB, 0x174580, 0x71CFF9, alpha, alpha);
                p.add(shoulderA, shoulderB, point, point, 0x295FAE, 0xA9E9FF, alpha, alpha * 3 / 4);
                p.ribbon(root, point, radial(a - .7, 0, .013 * grow),
                        radial(a - .44, 0, .006 * grow), 0xD5F9FF, 0x4698E2, (int) (alpha * (.48 + gleam * .4)), alpha);
            }
            if (layer >= 1) {
                Vec3d root = new Vec3d(side * .14, foot - .047, -.075);
                Vec3d spike = root.add(side * grow * (.092 + layer * .023), -.217 * grow, -.063 * grow);
                p.crystal(root, spike, (.025 + .018 * grow) * grow, 0x84DDFF, (int) (212 * grow));
            }
        }
        m.pop();
    }

    static void lava(Paint p, MatrixStack m, ModelPart leg, float heat, float age, int side) {
        m.push();
        leg.rotate(m);
        for (int row = 0; row < 4; row++) {
            float grow = grow(heat, row * .208f, .37f);
            if (grow <= 0) continue;
            double y = .666 - row * .158;
            double radius = .124 + (.055 + (row == 0 ? .032 : 0)) * grow;
            for (int column = 0; column < 7; column++) {
                double azimuth = (column + row * .45) * TAU / 7 - Math.PI / 2 + side * .21;
                double jitter = grain(row, column);
                double center = y + (jitter - .5) * .037;
                double flare = .48 + .52 * Math.sin(age * .15 - row * .86 + column * 1.39);
                int lava = Paint.mix(0xEF4113, 0xFFDE65, .28 + .54 * flare);
                int dark = OBSIDIAN[(row * 3 + column) % OBSIDIAN.length];
                Vec3d[] edge = new Vec3d[SCALE.length], ridge = new Vec3d[SCALE.length];
                for (int i = 0; i < SCALE.length; i++) {
                    double asymmetry = .89 + .21 * grain(row + i, column + i);
                    double turn = azimuth + SCALE[i][0] * 1.06 * grow * asymmetry;
                    double height = center + SCALE[i][1] * (.187 + jitter * .035) * grow * asymmetry;
                    edge[i] = radial(turn, height, radius);
                    ridge[i] = radial(azimuth + (turn - azimuth) * .71, center + (height - center) * .72,
                            radius + (.026 + jitter * .023) * grow);
                }
                Vec3d knot = radial(azimuth + (jitter - .5) * .12, center - (jitter - .5) * .017,
                        radius + (.035 + jitter * .038) * grow);
                int rockAlpha = (int) (255 * Math.min(1, grow * 1.8));
                for (int i = 0; i < edge.length; i++) {
                    int next = (i + 1) % edge.length;
                    int face = Paint.shade(dark, 1.06f + (i % 3) * .21f);
                    p.quad4(edge[i], edge[next], ridge[next], ridge[i], 0x13121C, dark, face, face, rockAlpha);
                    p.quad4(ridge[i], ridge[next], knot, knot, face, Paint.shade(face, .89f), dark, dark, rockAlpha);
                    double flow = .52 + .48 * Math.sin(age * .21 + i * 1.4 - row * .9 + column * .67);
                    p.tube(edge[i], edge[next], (.006 + flow * .007) * grow, (.004 + flow * .004) * grow,
                            4, lava, (int) (245 * grow), true);
                }
                if ((row + column) % 3 == 0) {
                    Vec3d joint = edge[0].lerp(knot, .48);
                    p.tube(edge[0], joint, .008 * grow, .003 * grow, 4, lava, (int) (211 * grow), true);
                }
                if (row == 0 && column % 2 == 0) {
                    double fall = (age * .048 + column * .153 + side * .11) % 1;
                    Vec3d drip = edge[3].add(0, .26 * fall, 0);
                    p.crystal(drip, drip.add(0, .048 * grow, 0), .017 * grow, lava, (int) (228 * grow * (1 - fall)));
                }
            }
        }
        m.pop();
    }

    private static double grain(int row, int column) {
        return Math.floorMod((row + 3) * 73 * (column + 4) + column * column * 61, 127) / 126.0;
    }

    private static float grow(float amount, float start, float length) {
        float t = MathHelper.clamp((amount - start) / length, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static Vec3d radial(double angle, double y, double radius) {
        return new Vec3d(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
    }
}
