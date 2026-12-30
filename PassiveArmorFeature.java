package discman.client;

import discman.DiscArmor;
import discman.PassiveArmor;
import discman.Skills;
import discman.Skills2;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;
import net.minecraft.util.math.Vector4f;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;

public final class PassiveArmorFeature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    private static final Vec3d UP = new Vec3d(0, -1, 0);
    private static final Vec3d DEPTH = new Vec3d(0, 0, 1);
    private static final Identifier GOLD_CLOUD = new Identifier("discman", "textures/effect/gold_cloud.png");

    PassiveArmorFeature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
        super(context);
    }

    @Override public void render(MatrixStack matrices, VertexConsumerProvider buffers, int light, AbstractClientPlayerEntity player,
                                 float limbAngle, float limbDistance, float delta, float age, float yaw, float pitch) {
        if (player.isInvisible() || player.isSpectator() || !player.isAlive()) return;
        var model = getContextModel();
        var paint = new Paint(matrices, buffers);
        int state = PassiveArmor.visual(player);
        int hearts = (PassiveArmor.level(state, PassiveArmor.SHIELD) + 1) / 2;
        int gold = PassiveArmor.level(state, PassiveArmor.GOLD);
        float water = fraction(state, PassiveArmor.WATER), ice = fraction(state, PassiveArmor.ICE);
        float heat = fraction(state, PassiveArmor.HEAT), emerald = fraction(state, PassiveArmor.TRADE);
        int leap = PassiveArmor.level(state, PassiveArmor.JUMP);
        boolean charged = DiscArmor.hasPassive(player, Skills.COPPER) && player.world.isRaining()
                && DiscArmor.chest(player).isOf(DiscArmor.CHESTPLATE);
        float pulse = (player == MinecraftClient.getInstance().player
                ? DiscPlayer.localLights() : DiscPlayer.lights(player.getMainHandStack())).pulse();

        MinecraftClient client = MinecraftClient.getInstance();
        if (hearts > 0 && (player != client.player || !client.options.getPerspective().isFirstPerson())) {
            matrices.push();
            model.leftArm.rotate(matrices);
            matrices.translate(.09, .48, -.154);
            matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-22));
            shield(paint, hearts, age);
            matrices.pop();
        }
        if (gold > 0) clouds(paint, matrices, model.body, gold, age);
        if (gold >= 2) {
            cuff(paint, matrices, model.leftArm, .46, .14, gold);
            cuff(paint, matrices, model.rightArm, .46, .14, gold);
        }
        if (gold == 3) cuff(paint, matrices, model.body, .28, .235, gold);
        if (emerald > 0) {
            matrices.push();
            model.head.rotate(matrices);
            crown(paint, -.62, emerald, age, 0x41DF90, 0xA7FFD3, 5);
            matrices.pop();
        }
        if (ice > .02) {
            frost(paint, matrices, model.leftLeg, ice);
            frost(paint, matrices, model.rightLeg, ice);
            matrices.push();
            model.head.rotate(matrices);
            iceCrown(paint, ice);
            matrices.pop();
        }
        if (iceFloor(player)) floe(paint, ice);
        if (charged) {
            circuit(paint, matrices, model.head, -.45, -.04, .255, age, 1);
            circuit(paint, matrices, model.body, .04, .68, .25, age, 2);
            circuit(paint, matrices, model.leftArm, -.08, .55, .136, age, 3);
            circuit(paint, matrices, model.rightArm, -.08, .55, .136, age, 4);
            circuit(paint, matrices, model.leftLeg, .10, .70, .14, age, 5);
            circuit(paint, matrices, model.rightLeg, .10, .70, .14, age, 6);
        }
        if (water > 0) {
            tide(paint, matrices, model.leftLeg, .75, .1, .14, water * 3, age, pulse);
            tide(paint, matrices, model.rightLeg, .75, .1, .14, water * 3, age + 9, pulse);
            float torso = water * 3 - 1;
            tide(paint, matrices, model.body, .71, .02, .284, torso, age, pulse);
            tide(paint, matrices, model.leftArm, .58, -.05, .176, torso, age + 4, pulse);
            tide(paint, matrices, model.rightArm, .58, -.05, .176, torso, age + 12, pulse);
            tide(paint, matrices, model.head, 0, -.54, .285, water * 3 - 2, age, pulse);
        }
        if (heat > .02f) {
            magma(paint, matrices, model.body, .13, .68, .205, heat, age);
            magma(paint, matrices, model.leftArm, .02, .59, .15, heat, age + 8);
            magma(paint, matrices, model.rightArm, .02, .59, .15, heat, age + 14);
            magma(paint, matrices, model.leftLeg, .12, .70, .137, heat, age + 23);
            magma(paint, matrices, model.rightLeg, .12, .70, .137, heat, age + 29);
            matrices.push();
            model.head.rotate(matrices);
            horns(paint, heat);
            matrices.pop();
        }
        if (leap > 0) exhaust(paint, leap / 7f);
        paint.flush();
    }

    private static float fraction(int state, int field) { return PassiveArmor.level(state, field) / 31f; }

    private static boolean iceFloor(AbstractClientPlayerEntity player) {
        if (!DiscArmor.hasPassive(player, Skills2.DIAMOND) || player.isSneaking() || player.hasVehicle()) return false;
        var surface = player.world.getBlockState(new BlockPos(player.getX(), player.getY() - .18, player.getZ()));
        boolean onIce = player.isOnGround() && (surface.isOf(Blocks.ICE) || surface.isOf(Blocks.PACKED_ICE)
                || surface.isOf(Blocks.BLUE_ICE) || surface.isOf(Blocks.FROSTED_ICE));
        return onIce || PassiveArmor.atSurface(player, false);
    }

    static void firstPersonFloe(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        var player = client.player;
        if (player == null || !player.isAlive() || player.isSpectator() || !client.options.getPerspective().isFirstPerson()
                || CineCamera.activeShot() != 0 || !iceFloor(player) || context.consumers() == null) return;
        Vec3d camera = context.camera().getPos();
        float delta = context.tickDelta();
        MatrixStack matrices = context.matrixStack();
        matrices.push();
        matrices.translate(MathHelper.lerp(delta, player.lastRenderX, player.getX()) - camera.x,
                MathHelper.lerp(delta, player.lastRenderY, player.getY()) - camera.y + 1.5,
                MathHelper.lerp(delta, player.lastRenderZ, player.getZ()) - camera.z);
        matrices.scale(1, -1, 1);
        Paint paint = new Paint(matrices, context.consumers());
        floe(paint, fraction(PassiveArmor.visual(player), PassiveArmor.ICE));
        paint.flush();
        matrices.pop();
    }

    private static void shield(Paint p, int hearts, float age) {
        double radius = .144 + hearts * .026;
        int sides = 36;
        Vec3d center = new Vec3d(0, 0, -.048);
        for (int i = 0; i < sides; i++) {
            double a = i * Math.PI * 2 / sides, b = (i + 1) * Math.PI * 2 / sides;
            Vec3d rimA = polar(a, radius, -.008), rimB = polar(b, radius, -.008);
            Vec3d innerA = polar(a, radius * .916, -.022), innerB = polar(b, radius * .916, -.022);
            double sheen = .5 + .5 * Math.cos(a + age * .022 - .9);
            int glass = Paint.mix(0x9E48D8, 0xEC92DD, sheen * .68);
            p.add(center, center, innerB, innerA, 0xCE69DB, glass, 71 + hearts * 10, 125);
            p.add(innerA, innerB, rimB, rimA, 0xFECEF8, 0xB9AAEC, 248, 216);
            if (i % 6 == 0) p.add(center, polar(a, radius * .48, -.046), innerB, innerA,
                    0xC986F3, 0xF5C4EF, 29, 86);
        }
        shieldTrace(p, radius * .70, -.036, 0xFFCAFA, 143, .008);
        shieldTrace(p, radius * .28, -.057, 0xFEC6F7, 192, .012);
        if (hearts >= 3) shieldTrace(p, radius * .45, -.049, 0xDBC4FF, 102, .006);
        p.crystal(center.add(0, radius * .17, -.021), center.add(0, -radius * .19, -.025),
                radius * .115, 0xF9BAFF, 244);
        for (int i = 0; i < hearts - 1; i++) {
            double a = -Math.PI * .83 + i * .62;
            Vec3d start = polar(a, radius * .98, -.009);
            p.crystal(start, polar(a, radius * (1.065 + .015 * hearts), -.027),
                    .009 + hearts * .002, 0xDEB2F6, 219);
        }
    }

    private static void shieldTrace(Paint p, double radius, double z, int color, int alpha, double width) {
        for (int i = 0; i < 36; i++) {
            double a = i * Math.PI / 18, b = (i + 1) * Math.PI / 18;
            p.add(polar(a, radius, z), polar(b, radius, z), polar(b, radius - width, z),
                    polar(a, radius - width, z), color, color, alpha, alpha / 2);
        }
    }

    private static void clouds(Paint p, MatrixStack m, ModelPart body, int stage, float age) {
        m.push();
        body.rotate(m);
        var inverse = m.peek().getPositionMatrix().copy();
        var view = new Vector4f(0, 0, 0, 1);
        if (inverse.invert()) view.transform(inverse);
        Vec3d camera = new Vec3d(view.getX(), view.getY(), view.getZ());
        for (int i = 0; i < stage + 2; i++) {
            double angle = i * 2.399 + age * (.019 + i % 2 * .013);
            double breath = Math.sin(age * .079 + i * 2.16);
            double radius = .51 + .086 * breath + stage * .03;
            double height = .54 - i % 3 * .35 + Math.sin(age * .048 + i) * .16;
            Vec3d center = new Vec3d(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
            Vec3d facing = camera.subtract(center).normalize();
            Vec3d right = UP.crossProduct(facing).normalize().multiply(.228 + .063 * breath + stage * .028);
            Vec3d up = facing.crossProduct(right).multiply(.68);
            p.textureQuad(GOLD_CLOUD, true, center.subtract(right).add(up), center.add(right).add(up),
                    center.add(right).subtract(up), center.subtract(right).subtract(up), 0, 0, 1, 1,
                    0xFFFFFF, (int) (188 + 32 * breath));
        }
        m.pop();
    }

    private static void cuff(Paint p, MatrixStack m, ModelPart arm, double y, double radius, int stage) {
        m.push();
        arm.rotate(m);
        for (int i = 0; i < 2; i++)
            p.tube(new Vec3d(0, y + i * .102, 0), new Vec3d(0, y + i * .102 + .066, 0),
                    radius + .014, radius + .019, 8, i == 0 && stage == 3 ? 0xFFF2BD : 0xEAB04D, 223, false);
        m.pop();
    }

    private static void crown(Paint p, double y, float amount, float age, int shade, int shine, int spires) {
        double radius = .305 + .052 * amount;
        p.ring(new Vec3d(0, y, 0), radius, .022, 0, age * .013, shade, (int) (219 * amount));
        for (int i = 0; i < spires; i++) {
            double a = i * 2 * Math.PI / spires + age * .014;
            Vec3d base = new Vec3d(Math.cos(a) * radius, y + .014, Math.sin(a) * radius);
            p.crystal(base, base.add(Math.cos(a) * .043, -amount * (.044 + (i % 3) * .032),
                    Math.sin(a) * .043), .029 * amount, shine, (int) (219 * amount));
        }
    }

    private static void iceCrown(Paint p, float frost) {
        float band = clamp((frost - .13f) / .20f);
        if (band <= 0) return;
        Vec3d center = new Vec3d(0, -.497, 0);
        p.ring(center, .307, .034, 0, 0, 0x85CDF2, (int) (221 * band));
        p.ring(center.add(0, -.016, 0), .294, .015, 0, 0, 0xE0FCFF, (int) (193 * band));
        for (int i = 0; i < 13; i++) {
            double angle = Math.PI - .12 + i * Math.PI * 2 / 13;
            double style = .45 + .55 * Math.max(0, Math.cos(angle + Math.PI / 2));
            float start = .36f + (i % 4) * .074f;
            float grow = clamp((frost - start) / (1 - start));
            if (grow <= 0) continue;
            double height = (.23 + .20 * style + (i % 3) * .032) * grow;
            Vec3d radial = new Vec3d(Math.cos(angle), 0, Math.sin(angle));
            Vec3d base = center.add(radial.multiply(.291)).add(0, -.009, 0);
            Vec3d shoulder = base.add(radial.multiply(.043 * grow)).add(0, -height * .37, 0);
            Vec3d tip = base.add(radial.multiply(.112 * grow)).add(0, -height, 0);
            p.tube(base, shoulder, (.029 + i % 2 * .008) * grow, .018 * grow, 5, 0x83CFF2, 200, false);
            p.tube(shoulder, tip, .018 * grow, .001, 5, 0xD4F8FF, 208, true);
            Vec3d bevel = radial.multiply(.011);
            p.tube(shoulder.add(bevel), tip, .006 * grow, 0, 3, 0xF4FEFF, 238, true);
        }
    }

    private static float clamp(float value) { return MathHelper.clamp(value, 0, 1); }

    private static void frost(Paint p, MatrixStack m, ModelPart leg, float amount) {
        m.push();
        leg.rotate(m);
        Vec3d foot = new Vec3d(0, .74, 0);
        p.tube(foot, foot.add(0, -.04 - .36 * amount, 0), .179, .140, 7, 0xA9E9FF, (int) (164 * amount), true);
        for (int i = 0; i < 4; i++) {
            double a = i * 1.57 + .39;
            Vec3d root = foot.add(Math.cos(a) * .132, -.048, Math.sin(a) * .132);
            p.crystal(root, root.add(Math.cos(a) * .032, -amount * (.073 + .034 * i),
                    Math.sin(a) * .032), .022 + .019 * amount, 0xD6F8FF, (int) (191 * amount));
        }
        m.pop();
    }

    private static void floe(Paint p, float frost) {
        Vec3d core = new Vec3d(0, 1.470, 0);
        int sides = 13;
        for (int i = 0; i < sides; i++) {
            double a = Math.PI * 2 * i / sides, b = Math.PI * 2 * (i + 1) / sides;
            Vec3d v = iceEdge(a), w = iceEdge(b);
            p.add(core, core, w, v, i % 2 == 0 ? 0xA8E9FC : 0x82D4F1, 0x51B1E2, 182, 136);
            p.add(v, w, w.add(0, .046, 0), v.add(0, .046, 0), 0xCEFBFF, 0x3D89BF, 189, 51);
            if (i % 2 == 0) {
                Vec3d tip = core.lerp(v, .84), bend = core.lerp(v, .41).add(w.x * .09, -.004, w.z * .09);
                p.tube(core.add(0, -.003, 0), bend, .008, .012, 4, 0xE3FCFF, (int) (140 + frost * 84), true);
                p.tube(bend, tip, .011, 0, 4, 0xE3FCFF, 136, true);
            }
        }
    }

    private static Vec3d iceEdge(double angle) {
        double r = .55 + .085 * Math.sin(angle * 4 + .4) + .051 * Math.cos(angle * 7);
        return new Vec3d(Math.cos(angle) * r, 1.482, Math.sin(angle) * r);
    }

    private static void circuit(Paint p, MatrixStack m, ModelPart part, double top, double bottom, double width, float age, int seed) {
        m.push();
        part.rotate(m);
        for (int face : new int[]{-1, 1}) {
            float burst = .62f + .38f * (float) Math.sin(age * .73 + seed * 1.9 + face);
            double z = face * (width + .055);
            Vec3d a = new Vec3d(-width * .77, top, z);
            Vec3d b = new Vec3d(width * .86, bottom, z);
            Models.bolt(p, a, b, (int) age / 3 * 43 + seed * 7 + face, .008 + .009 * burst);
        }
        m.pop();
    }

    private static void tide(Paint p, MatrixStack m, ModelPart part, double bottom, double top, double r,
                             float rise, float age, float pulse) {
        if (rise <= 0) return;
        m.push();
        part.rotate(m);
        double y = bottom + (top - bottom) * Math.min(1, rise);
        int color = Paint.mix(0x288DF1, 0xA5F9FF, .37 + .56 * pulse);
        int alpha = (int) ((92 + pulse * 120) * Math.min(1, rise * 2));
        for (int i = 0; i < 3; i++) {
            double step = (age * .031 + i / 3f) % 1;
            double h = y + (bottom - y) * step;
            p.ring(new Vec3d(0, h, 0), r + .014 * i, .018 + pulse * .014, .12, age * .031,
                    color, (int) (alpha * (1 - .51 * step)));
        }
        p.tube(new Vec3d(0, bottom, 0), new Vec3d(0, y, 0), r, r, 8, color, alpha / 3, true);
        m.pop();
    }

    private static void magma(Paint p, MatrixStack m, ModelPart part, double top, double bottom, double w, float heat, float age) {
        m.push();
        part.rotate(m);
        for (int i = 0; i < 2; i++) {
            double x = w * (i == 0 ? -.66 : .66);
            double z = (i == 0 ? -1 : 1) * (w + .034);
            double f = (age * .043 + i * .51) % 1;
            int hot = Paint.mix(0xE03312, 0xFFBA46, .35 + .53 * Math.sin(f * Math.PI));
            Vec3d source = new Vec3d(x, top, z);
            Vec3d kink = new Vec3d(x * .42, top + (bottom - top) * .49, z);
            Vec3d target = new Vec3d(x * .84, bottom, z);
            p.tube(source, kink, .013, .021, 5, hot, (int) (223 * heat), true);
            p.tube(kink, target, .021, .002, 5, hot, (int) (223 * heat), true);
            Vec3d drop = target.add(0, f * .24, 0);
            p.ball(drop, .018, .035 + f * .021, .018, hot, (int) (196 * heat * (1 - f)), true);
        }
        m.pop();
    }

    private static void horns(Paint p, float heat) {
        for (int side : new int[]{-1, 1}) for (int pair = 0; pair < 2; pair++) {
            float growth = pair == 0 ? heat : clamp((heat - .26f) / .74f);
            if (growth < .025f) continue;
            double size = pair == 0 ? 1 : .68;
            Vec3d base = new Vec3d(side * (.195 + pair * .055), -.433 + pair * .038, .13 - pair * .269);
            Vec3d last = base;
            double lastWidth = .092 * size * growth;
            for (int segment = 1; segment <= 10; segment++) {
                double t = segment / 10.0;
                double spread = Math.sin(t * Math.PI * .86) * (.29 + pair * .051);
                double height = .535 * (t * .67 + Math.pow(t, 3) * .33);
                double sweep = .33 * Math.sin(t * Math.PI * .79) + .09 * t;
                Vec3d next = base.add(side * spread * size * growth, -height * size * growth, sweep * size * growth);
                double taper = Math.pow(1 - t, .85);
                double width = (.007 + .082 * taper) * (.91 + .12 * (segment % 2)) * size * growth;
                p.tube(last, next, lastWidth, width, 7, segment % 2 == 0 ? 0x27202F : 0x191724, 255, false);
                if (segment <= 7 && (segment + pair) % 3 != 0) {
                    Vec3d face = new Vec3d(-side * .032, -.01, -lastWidth * .76);
                    p.tube(last.add(face), next.add(face.multiply(.89)), lastWidth * .155, width * .13, 4,
                            segment % 2 == 0 ? 0xED541C : 0x962715, (int) (222 * growth), true);
                }
                last = next;
                lastWidth = width;
            }
        }
    }

    private static void exhaust(Paint p, float amount) {
        for (int i = 0; i < 7; i++) {
            double angle = i * Math.PI * 2 / 7;
            Vec3d at = new Vec3d(Math.cos(angle) * .18, 1.42, Math.sin(angle) * .18);
            Vec3d end = at.add(Math.cos(angle) * .47 * (1 - amount), 1.11 * amount, Math.sin(angle) * .47 * (1 - amount));
            p.ribbon(at, end, DEPTH.multiply(.052 * amount).add(UP.multiply(.04)), Vec3d.ZERO,
                    0xFFF2B0, 0xF75219, (int) (245 * amount), 0);
        }
    }

    private static Vec3d polar(double angle, double radius, double z) {
        return new Vec3d(Math.cos(angle) * radius, Math.sin(angle) * radius, z);
    }
}
