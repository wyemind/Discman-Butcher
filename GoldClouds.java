package discman.client;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;

final class GoldClouds {
    private static final int COLS = 28, ROWS = 14;
    private static final double TURN = Math.PI * 2;
    private static final Vec3d LIGHT = new Vec3d(-.47, .82, -.34).normalize();
    private static final int AMBER = 0xAD5F33, GOLD = 0xFFD379, CREAM = 0xFFF2C4;
    private static final double[][] PUFFS = {
            {1.1, .49, .15, .12, .46}, {-.15, .34, .18, .24, .69},
            {2.55, .46, .10, .20, .58}, {3.8, .26, .21, .17, .50}, {5.14, .52, .13, .12, .53}
    };
    private record Vertex(Vec3d point, int color) {}
    private static final Vertex[][][] MESHES = {mesh(0), mesh(1.7), mesh(3.35)};

    private GoldClouds() {}

    static void pocket(Paint paint, Vec3d position, double size, double angle, int index, float time) {
        double breath = Math.sin(time * .078 + index * 2.1);
        double spread = size * (1 + .13 * breath);
        Vec3d along = new Vec3d(Math.cos(angle), 0, -Math.sin(angle));
        draw(paint, position.add(0, -.06 * spread, 0), spread, 1.07, .82,
                angle, (float) (breath * 9), index, true);
        draw(paint, position.add(along.multiply(spread * .61)).add(0, -spread * .29, 0),
                spread * .68, 1.22, .95, angle + .65, 0, index + 1, true);
        draw(paint, position.subtract(along.multiply(spread * .57)).add(0, spread * .11, 0),
                spread * .55, 1.05, .91, angle - .51, 0, index + 2, true);
    }

    static void canopy(Paint paint, float time) {
        double grow = ease((time - 2) / 22);
        double fade = ease((134 - time) / 18);
        if (grow <= 0 || fade <= 0) return;
        for (int i = 0; i < 10; i++) {
            double phase = i * 2.399;
            double angle = phase + time * (.005 + .002 * (i % 3));
            double pulse = Math.sin(time * .063 + phase);
            double distance = (2.65 + i % 4 * .54) + (1 - grow) * 2.6 + (1 - fade) * 1.9;
            double size = (1.35 + i % 5 * .21 + pulse * .16) * grow * fade;
            double y = 18.6 + i % 3 * .58 + Math.cos(time * .04 + phase) * .32;
            Vec3d center = new Vec3d(Math.cos(angle) * distance, y, Math.sin(angle) * distance);
            draw(paint, center, size, .7 + i % 3 * .12, .94,
                    angle - Math.PI / 3, (float) (pulse * 6), i, false);
        }
        for (int i = 0; i < 5; i++) {
            double angle = i * TURN / 5 + time * -.009;
            double distance = 4.8 + (1 - grow * fade) * 3.2;
            Vec3d center = new Vec3d(Math.cos(angle) * distance, 17.65 + .49 * Math.cos(angle * 2),
                    Math.sin(angle) * distance);
            draw(paint, center, (1.35 + i % 3 * .27) * grow * fade, .34, 1.05, angle, 0, i + 2, false);
        }
    }

    private static double ease(double f) {
        double t = MathHelper.clamp(f, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static void draw(Paint paint, Vec3d center, double size, double height, double depth,
                             double angle, float roll, int index, boolean inverted) {
        MatrixStack matrix = paint.m;
        matrix.push();
        matrix.translate(center.x, center.y, center.z);
        matrix.multiply(Vec3f.POSITIVE_Y.getRadialQuaternion((float) angle));
        matrix.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(roll));
        if (inverted) matrix.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(180));
        matrix.scale((float) size, (float) (size * height), (float) (size * depth));

        Vertex[][] mesh = MESHES[index % MESHES.length];
        for (int row = 0; row < ROWS; row++) for (int col = 0; col < COLS; col++) {
            int next = (col + 1) % COLS;
            Vertex a = mesh[row][col], b = mesh[row][next], c = mesh[row + 1][next], d = mesh[row + 1][col];
            paint.quad4(a.point, b.point, c.point, d.point, a.color, b.color, c.color, d.color, 255);
        }
        matrix.pop();
    }

    private static Vertex[][] mesh(double seed) {
        Vertex[][] rows = new Vertex[ROWS + 1][COLS];
        double step = .004;
        for (int i = 0; i <= ROWS; i++) for (int j = 0; j < COLS; j++) {
            double lat = -Math.PI / 2 + i * Math.PI / ROWS;
            double lon = j * TURN / COLS;
            Vec3d point = surface(lat, lon, seed);
            Vec3d across = surface(lat, lon + step, seed).subtract(surface(lat, lon - step, seed));
            Vec3d along = surface(lat + step, lon, seed).subtract(surface(lat - step, lon, seed));
            Vec3d n = along.crossProduct(across).normalize();
            if (i == 0 || i == ROWS) n = new Vec3d(0, Math.signum(lat), 0);
            double sun = MathHelper.clamp(n.dotProduct(LIGHT) * .72 + .28, 0, 1);
            double top = MathHelper.clamp((point.y + .57) / 1.56, 0, 1);
            int color = Paint.mix(Paint.mix(AMBER, GOLD, .44 + .56 * top), CREAM, sun * (.34 + .61 * top));
            rows[i][j] = new Vertex(point, color);
        }
        return rows;
    }

    private static Vec3d surface(double lat, double lon, double seed) {
        Vec3d direction = direction(lat, lon);
        double bulge = 0;
        for (double[] lobe : PUFFS) {
            double dot = direction.dotProduct(direction(lobe[1], lobe[0] + seed));
            bulge += lobe[4] * Math.exp((dot - 1) / lobe[3]);
            Vec3d upper = direction(lobe[1] + .56, lobe[0] + seed + .32);
            bulge += .22 * Math.exp((direction.dotProduct(upper) - 1) / lobe[2]);
        }
        double ripples = .055 * Math.cos(9 * lon + 2.3 * Math.sin(lat + seed)) * Math.pow(Math.cos(lat), 2);
        double radius = .72 + bulge * .82 + ripples;
        return new Vec3d(direction.x * radius * 1.22, direction.y * radius * .57, direction.z * radius);
    }

    private static Vec3d direction(double lat, double lon) {
        return new Vec3d(Math.cos(lat) * Math.cos(lon), Math.sin(lat), Math.cos(lat) * Math.sin(lon));
    }
}
