package discman.client;

import discman.Skills;
import discman.Skills2;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

final class SawDiscModels {
    private static final Vec3d FRONT = new Vec3d(0, 0, 1);

    // In registry order. Each blank has its own perimeter, relief and label artwork.
    private static final int[] SEGMENTS = {12, 8, 32, 24, 8, 24, 8};
    private static final int[] METAL = {0x63359F, 0x4596AD, 0x995033, 0xAE7128, 0x3C3446, 0x244D94, 0x268360};
    private static final int[] FACE = {0xB673F6, 0x89EFFF, 0xF5A269, 0xF9D568, 0x716075, 0x498FFF, 0x6CE1A0};
    private static final int[] MARK = {0xF3CCFF, 0xE2FFFF, 0x5D261B, 0x623319, 0xFF9850, 0xA7FAFF, 0xD5FFD3};
    private static final double RADIUS = .077;

    private SawDiscModels() {}

    static void renderItem(int disc, MatrixStack matrices, VertexConsumerProvider buffers, int light, int overlay,
                           boolean sideB) {
        matrices.push();
        matrices.translate(.5, .5, .5);
        matrices.scale(5.3f, 5.3f, 5.3f);
        var mesh = new DiscmanRenderer.Mesh(matrices, buffers.getBuffer(RenderLayer.getEntityCutoutNoCull(DiscmanRenderer.WHITE)),
                light, overlay);
        render(mesh, disc, Vec3d.ZERO, -1, 0, 0);
        render(mesh, disc, Vec3d.ZERO, 1, 0, 0);
        if (sideB) {
            for (int side : new int[]{-1, 1}) for (int mark = 0; mark < 6; mark++) {
                double angle = (mark + .5) * Math.PI / 3;
                Vec3d start = new Vec3d(Math.cos(angle) * .058, Math.sin(angle) * .058, .022 * side);
                Vec3d end = new Vec3d(Math.cos(angle) * .072, Math.sin(angle) * .072, .023 * side);
                mesh.pipe(start, end, .0028, .0021, 0xFFEABB, 0xFFF9E5, 5, true);
            }
        }
        matrices.pop();
    }

    /** Center lies on the midplane. A mounted disk shows one face at a time. */
    static void render(DiscmanRenderer.Mesh mesh, int disc, Vec3d center, int side, float rotation, float pulse) {
        if (disc < 0 || disc >= SEGMENTS.length) return;
        int segments = SEGMENTS[disc];
        Vec3d front = FRONT.multiply(side);
        Vec3d lip = center.add(0, 0, .009 * side);
        Vec3d panel = center.add(0, 0, .015 * side);
        Vec3d hub = center.add(0, 0, .019 * side);
        int metal = METAL[disc], paint = FACE[disc];
        for (int i = 0; i < segments; i++) {
            double a = i * Math.PI * 2 / segments + rotation, b = (i + 1) * Math.PI * 2 / segments + rotation;
            double ra = radius(disc, i), rb = radius(disc, (i + 1) % segments);
            Vec3d outerA = at(lip, a, ra), outerB = at(lip, b, rb);
            Vec3d bevelA = at(panel, a, ra * .84), bevelB = at(panel, b, rb * .84);
            Vec3d innerA = at(hub, a, .043), innerB = at(hub, b, .043);
            double flash = .27 + .34 * Math.max(0, Math.cos(a - .7)) + .16 * pulse;
            int edge = Paint.mix(metal, paint, flash), bright = Paint.mix(paint, 0xFFF2DC, flash * .32);
            mesh.face(at(center, a, ra), at(center, b, rb), outerB, outerA, radial(a + Math.PI / segments),
                    metal, metal, edge, edge, false);
            mesh.face(outerA, outerB, bevelB, bevelA, front, edge, edge, bright, bright, false);
            int enamel = Paint.mix(metal, paint, i % 2 == 0 ? .85 : .49);
            mesh.face(bevelA, bevelB, innerB, innerA, front, enamel, enamel, metal, metal, false);
            mesh.face(innerA, innerB, hub, hub, front, metal, metal, Paint.shade(metal, .55f), Paint.shade(metal, .55f), false);
            if (i % Math.max(1, segments / 8) == 0) {
                Vec3d from = at(panel, a, .048).add(front.multiply(.003));
                Vec3d to = at(panel, a, rb * .77).add(front.multiply(.003));
                mesh.pipe(from, to, .0022, .0013, bright, bright, 4, pulse > .45);
            }
        }
        // Keep the icon upright in the drive so its identity survives the spinning rim.
        mark(mesh, disc, hub.add(front.multiply(.002)), side);
    }

    private static double radius(int disc, int i) {
        return RADIUS * switch (disc) {
            case Skills.AMETHYST -> i % 2 == 0 ? 1 : .86;
            case Skills2.DIAMOND -> i % 2 == 0 ? 1.04 : .84;
            case Skills.COPPER -> i % 4 == 0 || i % 4 == 1 ? 1.03 : .86;
            case Skills.GOLD -> i % 3 == 0 ? 1.01 : .965;
            case Skills2.NETHERITE -> i % 2 == 0 ? 1.06 : .93;
            case Skills2.LAPIS -> .95 + .058 * Math.sin(i * Math.PI / 3);
            default -> i % 4 == 0 ? 1.08 : .93;
        };
    }

    private static void mark(DiscmanRenderer.Mesh mesh, int disc, Vec3d c, int side) {
        Ink ink = new Ink(mesh, c, side, MARK[disc], METAL[disc]);
        switch (disc) {
            case Skills.AMETHYST -> {
                ink.gem(-.53, -.13, .33, .50);
                ink.gem(.48, -.10, .35, .57);
                ink.gem(-.04, .10, .42, .83);
            }
            case Skills2.DIAMOND -> {
                ink.poly(.00, .86, .79, .08, .00, -.86, -.79, .08);
                ink.stroke(-.72, .08, .72, .08, .10, 0x319FBC);
                ink.stroke(0, .73, 0, -.75, .10, 0x319FBC);
            }
            case Skills.COPPER -> {
                ink.poly(-.22, .89, .38, .89, .08, .24, -.77, -.05);
                ink.poly(-.77, -.05, .08, .24, .69, .25, .16, -.26);
                ink.poly(.69, .25, .16, -.26, -.44, -.87, -.22, -.26);
            }
            case Skills.GOLD -> {
                ink.poly(-.83, .52, -.29, .17, .0, .82, .33, .17);
                ink.poly(.0, .82, .33, .17, .83, .52, .59, -.35);
                ink.poly(-.83, .52, .0, .16, .59, -.35, -.59, -.35);
                ink.poly(-.60, -.50, .60, -.50, .54, -.67, -.54, -.67);
            }
            case Skills2.NETHERITE -> {
                ink.stroke(-.65, -.68, -.23, -.12, .17, 0xFF834C);
                ink.stroke(-.23, -.12, -.46, .10, .17, 0xFFDB80);
                ink.stroke(-.46, .10, .33, .80, .16, 0xFF834C);
                ink.stroke(-.23, -.12, .37, .04, .12, 0xFF9D50);
                ink.stroke(.37, .04, .70, .52, .11, 0xF36038);
                ink.stroke(.35, -.12, .56, -.62, .12, 0xDD5334);
            }
            case Skills2.LAPIS -> {
                double oldX = -.82, oldY = -.37;
                for (int i = 1; i <= 12; i++) {
                    double x = -.82 + i * .136;
                    double y = -.38 + .79 * Math.exp(-Math.pow((x + .10) * 2.8, 2)) - .18 * Math.sin(x * 3);
                    ink.stroke(oldX, oldY, x, y, .20, MARK[disc]);
                    oldX = x;
                    oldY = y;
                }
                ink.stroke(-.40, -.63, .54, -.55, .12, 0x70D9FF);
                ink.stroke(-.20, .61, .30, .49, .15, 0xCAFBFF);
            }
            case Skills2.EMERALD -> {
                ink.poly(-.63, -.57, -.67, .21, .00, .55, .78, .65);
                ink.poly(-.63, -.57, .78, .65, .56, -.05, .03, -.63);
                ink.stroke(-.74, -.79, .52, .37, .095, 0x378260);
                ink.stroke(-.11, -.22, -.18, .24, .085, 0x378260);
                ink.stroke(.05, -.13, .40, -.20, .085, 0x378260);
            }
        }
    }

    private record Ink(DiscmanRenderer.Mesh mesh, Vec3d center, int side, int paint, int shade) {
        Vec3d vertex(double x, double y) { return center.add(x * .045 * side, y * .045, 0); }

        void poly(double ax, double ay, double bx, double by, double cx, double cy, double dx, double dy) {
            face(vertex(ax, ay), vertex(bx, by), vertex(cx, cy), vertex(dx, dy), paint);
        }

        void gem(double x, double y, double w, double h) {
            poly(x, y + h, x + w, y + h * .14, x + w * .74, y - h * .74, x - w * .63, y - h * .74);
            stroke(x, y + h * .85, x + w * .16, y - h * .62, .09, shade);
        }

        void stroke(double ax, double ay, double bx, double by, double width, int color) {
            double length = Math.hypot(bx - ax, by - ay);
            double x = (by - ay) * width / (2 * length), y = (ax - bx) * width / (2 * length);
            face(vertex(ax + x, ay + y), vertex(bx + x, by + y), vertex(bx - x, by - y), vertex(ax - x, ay - y), color);
        }

        private void face(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int color) {
            mesh.face(a, b, c, d, FRONT.multiply(side), color, color, color, color, true);
        }
    }

    private static Vec3d at(Vec3d center, double angle, double radius) { return center.add(radial(angle).multiply(radius)); }
    private static Vec3d radial(double angle) { return new Vec3d(Math.cos(angle), Math.sin(angle), 0); }
}
