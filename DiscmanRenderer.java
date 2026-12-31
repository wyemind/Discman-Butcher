package discman.client;

import discman.Discman;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Matrix3f;
import net.minecraft.util.math.Matrix4f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;

public final class DiscmanRenderer implements BuiltinItemRendererRegistry.DynamicItemRenderer {
    static final Identifier WHITE = new Identifier("discman", "textures/item/white.png");
    private static final int LIGHT = 15728880, GUNMETAL = 0x323845, STEEL = 0x738095, BLACK = 0x171C24;
    private static final Vec3d UP = new Vec3d(0, 1, 0), FRONT = new Vec3d(0, 0, 1);
    private static final float[] BLADE = {.204f,-.049f, .291f,-.071f, .791f,-.077f, .874f,-.052f,
            .920f,-.018f, .921f,.032f, .876f,.067f, .264f,.071f, .204f,.043f};
    private static final float[] ARMOR = {.281f,-.042f, .772f,-.054f, .865f,-.025f, .874f,.012f, .840f,.045f, .300f,.049f};
    private static final float[] CASE = {-.051f,-.077f, -.018f,-.121f, .193f,-.123f, .254f,-.063f,
            .245f,.074f, .187f,.125f, -.011f,.120f, -.051f,.071f};
    private static final float[] TOOTH = {-.021f,.005f, -.010f,-.012f, .018f,-.037f, .025f,-.038f,
            .019f,-.015f, .018f,.007f};

    @Override
    public void render(ItemStack stack, ModelTransformation.Mode mode, MatrixStack matrices,
                       VertexConsumerProvider consumers, int light, int overlay) {
        MinecraftClient client = MinecraftClient.getInstance();
        DiscPlayer.DriveLights signal = DiscPlayer.lights(stack);
        int disc = Discman.inserted(stack);
        int accent = disc < 0 ? 0xD91F46 : Discman.COLORS[disc];
        boolean cutting = client.player != null && client.player.getMainHandStack() == stack && client.options.attackKey.isPressed();
        float time = (Util.getMeasuringTimeMs() % 600_000L) / 1000f;
        matrices.push();
        matrices.translate(.5, .5, .5);
        Mesh mesh = new Mesh(matrices, consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE)), light, overlay);
        grip(mesh);
        blade(mesh, time, accent, cutting, signal,
                mode == ModelTransformation.Mode.NONE && SawGrappleFx.chainOut(stack));
        drive(mesh, disc, time, accent, signal, DiscPlayer.controls(stack));
        matrices.pop();
    }

    private static void grip(Mesh mesh) {
        mesh.pipe(p(-.336,0,0), p(-.044,0,0), .043, .048, 0x221E22, 0x47424C, 10, false);
        for (int wrap = 0; wrap < 8; wrap++) {
            double x = -.326 + wrap * .034;
            for (int segment = 0; segment < 6; segment++) {
                double a = segment * Math.PI / 3, b = a + Math.PI / 3;
                mesh.pipe(p(x + a * .0049, .044 * Math.cos(a), .044 * Math.sin(a)),
                        p(x + b * .0049, .044 * Math.cos(b), .044 * Math.sin(b)),
                        .0057, .0057, 0x504750, 0x342E35, 4, false);
            }
        }
        mesh.pipe(p(-.352,0,0), p(-.325,0,0), .053, .049, STEEL, GUNMETAL, 10, false);
        mesh.pipe(p(-.062,0,0), p(-.026,0,0), .051, .059, GUNMETAL, STEEL, 10, false);
        Vec3d[] guard = {p(-.322,-.029,0), p(-.329,-.089,0), p(-.306,-.129,0), p(-.261,-.144,0),
                p(-.052,-.140,0), p(-.016,-.108,0), p(.002,-.073,0)};
        for (int i = 1; i < guard.length; i++)
            mesh.pipe(guard[i - 1], guard[i], .014, .014, GUNMETAL, STEEL, 8, false);
        mesh.pipe(p(-.061,-.062,0), p(-.09,-.105,0), .015, .009, GUNMETAL, BLACK, 6, false);
        pommelRose(mesh);
    }

    private static void blade(Mesh mesh, float time, int accent, boolean cutting, DiscPlayer.DriveLights signal,
                              boolean chainOut) {
        mesh.plate(0, 0, 0, BLADE, .024, .97, GUNMETAL);
        for (int side : new int[]{-1, 1}) {
            mesh.plate(0, 0, .024 * side, ARMOR, .008, .93, BLACK);
            Vec3d last = p(.405, -.014, .033 * side);
            for (int i = 1; i <= 14; i++) {
                double x = .404 + .027 * i;
                Vec3d next = p(x, .015 * Math.sin(i * .61) - .010, .034 * side);
                mesh.pipe(last, next, .0032, .0032, 0x542B3D, 0x8B4259, 4, false);
                if (i % 3 == 2) {
                    double up = i % 2 == 0 ? .022 : -.018;
                    mesh.pipe(next, next.add(.014, up, .001 * side), .0038, .0008, 0x794050, 0xAB566A, 4, false);
                }
                last = next;
            }
            engravedRose(mesh, .805, -.012, .034 * side, .037, side);
            for (int i = 0; i < 7; i++) {
                double x = .309 + i * .080;
                mesh.pipe(p(x, -.044, .032 * side), p(x, -.044, .038 * side), .0058, .0045, GUNMETAL, STEEL, 6, false);
            }
        }

        // Continuous glass tube with metal retaining bands.
        float hue = signal.playing() ? signal.hue() : time * -.31f;
        for (int i = 0; i < 22; i++) {
            float a = i / 22f, b = (i + 1) / 22f;
            Vec3d from = p(.244 + a * .630, .078, 0), to = p(.244 + b * .630, .078, 0);
            mesh.pipe(from, to, .0165, .0165, hsv(hue + a * .94f), hsv(hue + b * .94f), 12, true);
            mesh.pipe(from.add(0, .010, .009), to.add(0, .010, .009), .0045, .0045,
                    Paint.mix(0xFFF9F2, hsv(hue + a * .94f), .37), Paint.mix(0xFFF9F2, hsv(hue + b * .94f), .37), 6, true);
        }
        for (double x : new double[]{.241, .434, .638, .866}) {
            mesh.pipe(p(x - .011, .078, 0), p(x + .011, .078, 0), .022, .022, STEEL, GUNMETAL, 12, false);
        }

        mesh.pipe(p(.257, -.067, 0), p(.844, -.067, 0), .021, .021, BLACK, GUNMETAL, 8, false);
        for (int i = 0; i < 10; i++) {
            double from = .25 + i * .061, to = from + .061;
            mesh.pipe(p(from, -.074, 0), p(to, -.074, 0), .015, .015,
                    neon(signal, accent, i / 10f, .52), neon(signal, accent, (i + 1) / 10f, .52), 7, true);
        }
        if (chainOut) return;
        double speed = cutting ? .94 : signal.playing() ? .37 + .15 * signal.pulse() : .075;
        double spacing = .047;
        double offset = time * speed % spacing;
        for (int i = 0; i < 14; i++) {
            double distance = i * spacing + offset;
            double x = .250 + Math.min(.60, distance);
            double bend = Math.max(0, distance - .60);
            mesh.matrices.push();
            mesh.matrices.translate(x + bend * .76, -.074 + bend * .44, 0);
            mesh.matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion((float) (bend * 1000)));
            int tooth = neon(signal, accent, (float) (distance / .68), cutting ? 1 : .82);
            int edge = Paint.mix(tooth, 0xFFF3EF, .43 + .26 * signal.pulse());
            mesh.plate(0, 0, 0, TOOTH, .013, .80, tooth, true);
            for (int side : new int[]{-1, 1}) {
                mesh.pipe(p(-.009, -.012, .011 * side), p(.019, -.035, .010 * side), .0033, .0030,
                        tooth, edge, 5, true);
                mesh.pipe(p(.019, -.035, .010 * side), p(.015, -.020, .011 * side), .003, .0018,
                        edge, tooth, 5, true);
            }
            mesh.matrices.pop();
        }
        if (cutting) for (int i = 0; i < 9; i++) {
            double f = (time * (1.7 + i % 3 * .32) + i * .173) % 1;
            double x = .29 + i * .062 - .14 * f, y = -.101 - f * .16, z = .10 * f * Math.sin(i * 1.75);
            mesh.pipe(p(x, y, z), p(x + .020 * (1 - f), y + .009, z), .003 * (1 - f), .0004,
                    neon(signal, accent, i / 9f, .85), 0xFFF2C4, 4, true);
        }
    }

    private static int neon(DiscPlayer.DriveLights signal, int accent, float position, double strength) {
        float frequency = signal.band(Math.min(4, (int) (position * 5)));
        int wave = hsv(signal.hue() + position * .37f + frequency * .14f);
        double blend = signal.playing() ? .36 + .58 * signal.pulse() + .12 * frequency : .05;
        int color = Paint.mix(accent, wave, blend);
        return Paint.mix(Paint.shade(color, (float) (.64 + strength * .36)), 0xFFF5E7,
                strength * (.08 + .32 * signal.pulse() + .10 * frequency));
    }

    private static void drive(Mesh mesh, int disc, float time, int accent, DiscPlayer.DriveLights signal, boolean own) {
        mesh.plate(0, 0, 0, CASE, .060, .87, GUNMETAL);
        mesh.pipe(p(.019,.120,0), p(.172,.127,0), .012, .010, STEEL, GUNMETAL, 8, false);
        float change = own ? MathHelper.clamp((Util.getMeasuringTimeMs() - DiscPlayer.changedAt) / 700f, 0, 1) : 1;
        double eject = Math.sin(change * Math.PI) * .049;
        for (int side : new int[]{-1, 1}) {
            Vec3d deck = p(.096, .001, .061 * side);
            mesh.ring(deck, side, 0, .104, .002, (a, outer) -> outer ? STEEL : BLACK, false);
            mesh.ring(deck.add(0, 0, .004 * side), side, .087, .102, -.002,
                    (a, outer) -> outer ? GUNMETAL : STEEL, false);
            mesh.ring(deck.add(0, 0, .006 * side), side, .083, .100, 0,
                    (a, outer) -> neon(signal, accent, (float) (a / (Math.PI * 2)), outer ? .54 : 1), true);
            if (disc >= 0) {
                Vec3d disk = deck.add(0, 0, (.008 + eject) * side);
                float turn = signal.playing() ? (float) ((time * 2.8) % (Math.PI * 2)) : 0;
                SawDiscModels.render(mesh, disc, disk, side, turn, signal.pulse());
            }
            for (double x : new double[]{-.005, .209}) for (double y : new double[]{-.084, .085}) {
                mesh.pipe(p(x,y,.056 * side), p(x,y,.065 * side), .0068, .0054, GUNMETAL, STEEL, 6, false);
            }
            for (int i = 0; i < 5; i++) {
                double y = -.044 + i * .017;
                double amount = Math.min(1, signal.band(i) * .88 + signal.pulse() * (.60 - i * .067));
                int color = neon(signal, accent, i / 5f, .72 + .28 * amount);
                mesh.pipe(p(.199,y,.061 * side), p(.238,y,.061 * side), .0045, .0045, BLACK, BLACK, 5, false);
                mesh.pipe(p(.199,y,.066 * side), p(.205 + amount * .032,y,.066 * side), .0038, .0032,
                        Paint.shade(color, .76f), color, 5, true);
            }
        }
    }

    private static void pommelRose(Mesh mesh) {
        mesh.pipe(p(-.355,0,0), p(-.396,0,0), .034, .057, 0x522333, 0x7F293D, 12, false);
        mesh.pipe(p(-.396,0,0), p(-.458,0,0), .050, .015, 0x6C2034, 0x992C49, 12, false);
        for (int layer = 0; layer < 4; layer++) {
            double radius = .069 - layer * .014;
            double heel = -.352 - layer * .024, lip = heel - .035 + layer * .001;
            int petals = 7 - layer;
            for (int i = 0; i < petals; i++) {
                double angle = i * 2 * Math.PI / petals + layer * .73;
                double width = 2 * Math.PI / petals * .67;
                Vec3d oldRoot = null, oldFold = null, oldLip = null;
                for (int k = 0; k <= 6; k++) {
                    double f = k / 6.0;
                    double arch = Math.sin(f * Math.PI);
                    double a = angle + (2 * f - 1) * width;
                    Vec3d root = rosePoint(heel - .014 * f, a - .16, radius * (.39 + .22 * arch));
                    Vec3d fold = rosePoint(lip + .012 - .018 * arch, a, radius * (.68 + .40 * arch));
                    Vec3d edge = rosePoint(lip - .006 * arch, a + .18, radius * (.53 + .34 * arch));
                    if (oldRoot != null) {
                        Vec3d normal = p(-.48, Math.cos(a), Math.sin(a)).normalize();
                        mesh.face(oldRoot, root, fold, oldFold, normal, 0x521F31, 0x6D2237, 0xC24159, 0xA7334A, false);
                        mesh.face(oldFold, fold, edge, oldLip, normal, 0xA7334A, 0xC44861, 0x742339, 0x6D2237, false);
                    }
                    oldRoot = root;
                    oldFold = fold;
                    oldLip = edge;
                }
            }
        }
    }

    private static Vec3d rosePoint(double x, double angle, double radius) {
        return p(x, .011 + Math.cos(angle) * radius, Math.sin(angle) * radius);
    }

    private static void engravedRose(Mesh mesh, double x, double y, double z, double size, int side) {
        for (int band = 0; band < 3; band++) {
            int petals = 7 - band;
            double radius = size * (1 - band * .245);
            double base = z + side * size * band * .043;
            double relief = size * .095;
            for (int i = 0; i < petals; i++) {
                double angle = 2 * Math.PI * i / petals + band * .86;
                Vec3d a = polar(x, y, base, angle - .35, radius * .72);
                Vec3d b = polar(x, y, base + side * relief * .54, angle, radius * 1.05);
                Vec3d c = polar(x, y, base + side * relief, angle + .45, radius * .91);
                Vec3d d = polar(x, y, base + side * relief * .32, angle + .9, radius * .42);
                mesh.face(a, b, c, d, FRONT.multiply(side), 0x471925, 0x803148, 0xB9586B, 0x651F34, false);
            }
        }
    }

    private static Vec3d polar(double x, double y, double z, double angle, double radius) {
        return p(x + Math.cos(angle) * radius, y + Math.sin(angle) * radius, z);
    }

    private static Vec3d p(double x, double y, double z) { return new Vec3d(x, y, z); }

    private static int hsv(float hue) { return MathHelper.hsvToRgb(hue - MathHelper.floor(hue), .86f, 1); }

    private interface Finish { int color(double angle, boolean outer); }

    record Mesh(MatrixStack matrices, VertexConsumer out, int light, int overlay) {
        void plate(double x, double y, double z, float[] shape, double depth, double inset, int color) {
            plate(x, y, z, shape, depth, inset, color, false);
        }

        void plate(double x, double y, double z, float[] shape, double depth, double inset, int color, boolean luminous) {
            double cx = 0, cy = 0;
            for (int i = 0; i < shape.length; i += 2) { cx += shape[i]; cy += shape[i + 1]; }
            cx /= shape.length / 2.0;
            cy /= shape.length / 2.0;
            for (int i = 0; i < shape.length; i += 2) {
                int j = (i + 2) % shape.length;
                Vec3d a = p(x + shape[i], y + shape[i + 1], z);
                Vec3d b = p(x + shape[j], y + shape[j + 1], z);
                Vec3d center = p(x + cx, y + cy, z);
                Vec3d edge = b.subtract(a).crossProduct(FRONT).normalize();
                int wall = Paint.shade(color, (float) (.67 + .39 * Math.max(0, edge.y)));
                face(a.add(0,0,-depth * .62), b.add(0,0,-depth * .62),
                        b.add(0,0,depth * .62), a.add(0,0,depth * .62), edge, wall, wall, wall, wall, luminous);
                for (int side : new int[]{-1, 1}) {
                    Vec3d fa = center.lerp(a, inset).add(0, 0, depth * side);
                    Vec3d fb = center.lerp(b, inset).add(0, 0, depth * side);
                    Vec3d mid = center.add(0, 0, depth * side);
                    int bevel = Paint.mix(color, STEEL, .20 + .37 * Math.max(0, edge.y));
                    face(a.add(0,0,depth * .62 * side), b.add(0,0,depth * .62 * side), fb, fa,
                            edge.add(FRONT.multiply(.72 * side)).normalize(), bevel, bevel, color, color, luminous);
                    int ca = Paint.shade(color, (float) (1 + (a.y - center.y) * 2));
                    int cb = Paint.shade(color, (float) (1 + (b.y - center.y) * 2));
                    face(mid, fa, fb, mid, FRONT.multiply(side), color, ca, cb, color, luminous);
                }
            }
        }

        void ring(Vec3d center, int side, double inside, double outside, double slope, Finish finish, boolean luminous) {
            for (int i = 0; i < 32; i++) {
                double a = i * Math.PI / 16, b = (i + 1) * Math.PI / 16;
                face(polar(center.x, center.y, center.z, a, inside), polar(center.x, center.y, center.z, b, inside),
                        polar(center.x, center.y, center.z + slope * side, b, outside),
                        polar(center.x, center.y, center.z + slope * side, a, outside), FRONT.multiply(side),
                        finish.color(a, false), finish.color(b, false), finish.color(b, true), finish.color(a, true), luminous);
            }
        }

        void pipe(Vec3d from, Vec3d to, double radiusFrom, double radiusTo, int start, int end, int sides, boolean luminous) {
            Vec3d axis = to.subtract(from).normalize();
            Vec3d tangent = axis.crossProduct(Math.abs(axis.y) > .94 ? FRONT : UP).normalize();
            Vec3d normal = axis.crossProduct(tangent);
            for (int i = 0; i < sides; i++) {
                double a = i * Math.PI * 2 / sides, b = (i + 1) * Math.PI * 2 / sides;
                Vec3d u = tangent.multiply(Math.cos(a)).add(normal.multiply(Math.sin(a)));
                Vec3d v = tangent.multiply(Math.cos(b)).add(normal.multiply(Math.sin(b)));
                Vec3d outward = u.add(v).normalize();
                float shade = (float) (.72 + .28 * Math.max(0, outward.y));
                face(from.add(u.multiply(radiusFrom)), from.add(v.multiply(radiusFrom)), to.add(v.multiply(radiusTo)),
                        to.add(u.multiply(radiusTo)), outward, Paint.shade(start, shade), Paint.shade(start, shade),
                        Paint.shade(end, shade), Paint.shade(end, shade), luminous);
            }
        }

        void face(Vec3d a, Vec3d b, Vec3d c, Vec3d d, Vec3d normal, int ca, int cb, int cc, int cd, boolean luminous) {
            Matrix4f position = matrices.peek().getPositionMatrix();
            Matrix3f orientation = matrices.peek().getNormalMatrix();
            int illumination = luminous ? LIGHT : light;
            vertex(a, ca, normal, position, orientation, illumination);
            vertex(b, cb, normal, position, orientation, illumination);
            vertex(c, cc, normal, position, orientation, illumination);
            vertex(d, cd, normal, position, orientation, illumination);
        }

        private void vertex(Vec3d p, int color, Vec3d normal, Matrix4f position, Matrix3f orientation, int illumination) {
            out.vertex(position, (float) p.x, (float) p.y, (float) p.z)
                    .color(color >> 16 & 255, color >> 8 & 255, color & 255, 255)
                    .texture(0, 0).overlay(overlay).light(illumination)
                    .normal(orientation, (float) normal.x, (float) normal.y, (float) normal.z).next();
        }
    }
}
