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
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;

public final class PassiveArmorFeature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    private static final Vec3d UP = new Vec3d(0, -1, 0);
    private static final Vec3d DEPTH = new Vec3d(0, 0, 1);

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

        if (hearts > 0) {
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
            if (ice > .4) {
                matrices.push();
                model.head.rotate(matrices);
                crown(paint, -.53, (ice - .4f) / .6f, age * .28f, 0x7FE1FF, 0xE2F8FF, 7);
                matrices.pop();
            }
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

    public static void firstPerson(AbstractClientPlayerEntity player, MatrixStack matrices, VertexConsumerProvider buffers,
                                   float age) {
        int state = PassiveArmor.visual(player);
        int hearts = (PassiveArmor.level(state, PassiveArmor.SHIELD) + 1) / 2;
        if (hearts == 0 || CineCamera.activeShot() != 0) return;
        matrices.push();
        matrices.translate(-.59, -.43, -.92);
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-26));
        matrices.scale(.85f, .85f, .85f);
        Paint paint = new Paint(matrices, buffers);
        shield(paint, hearts, age);
        paint.flush();
        matrices.pop();
    }

    private static void shield(Paint p, int hearts, float age) {
        double radius = .112 + hearts * .033;
        Vec3d center = new Vec3d(0, 0, -.031);
        int sides = 8 + (hearts - 1) * 2;
        for (int i = 0; i < sides; i++) {
            double a = i * Math.PI * 2 / sides, b = (i + 1) * Math.PI * 2 / sides;
            Vec3d edgeA = polar(a, radius, 0), edgeB = polar(b, radius, 0);
            Vec3d innerA = polar(a, radius * .79, -.021), innerB = polar(b, radius * .79, -.021);
            int tint = i % 2 == 0 ? 0x7842B9 : 0xA45EF5;
            p.add(center, center, innerB, innerA, 0xE5A7FF, tint, 151 + hearts * 8, 118);
            p.add(innerA, innerB, edgeB, edgeA, 0xE9BCFF, 0x7244BE, 239, 106);
            if (i % 3 == 0 && hearts >= 2) {
                Vec3d root = edgeA.lerp(innerA, .5);
                Vec3d tip = polar(a, radius * (1.10 + hearts * .035), -.024 - hearts * .005);
                p.crystal(root, tip, .012 + hearts * .003, 0xBA82F7, 186);
            }
        }
        for (int i = 0; i < hearts; i++) {
            double angle = (i + .5) * Math.PI * 2 / hearts + age * .016;
            Vec3d core = polar(angle, .047 + hearts * .004, -.039);
            p.crystal(core.add(0, .011, 0), core.add(0, -.021, -.016), .008, 0xF5D6FF, 242);
        }
    }

    private static void clouds(Paint p, MatrixStack m, ModelPart body, int stage, float age) {
        m.push();
        body.rotate(m);
        for (int i = 0; i < 2 + stage; i++) {
            double angle = i * 2.399 + age * .023;
            double radius = .57 + stage * .026;
            Vec3d at = new Vec3d(Math.cos(angle) * radius, .19 + Math.sin(age * .052 + i) * .17, Math.sin(angle) * radius);
            p.ball(at, .125, .058, .094, 0xFFCE79, 73, true);
            p.ball(at.add(.071, -.032, -.015), .10, .046, .078, 0xFFF2C8, 87, true);
            p.ball(at.add(-.076, .016, .009), .09, .041, .064, 0xECA84C, 57, true);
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
        for (int side : new int[]{-1, 1}) {
            Vec3d base = new Vec3d(side * .215, -.42, .11);
            Vec3d bend = base.add(side * .143 * heat, -.141 * heat, .101 * heat);
            Vec3d tip = bend.add(side * .128 * heat, -.14 * heat, .114 * heat);
            p.tube(base, bend, .092 * heat, .064 * heat, 6, 0x302339, 255, false);
            p.tube(bend, tip, .064 * heat, .005, 6, 0x221A28, 255, false);
            Vec3d mark = base.add(0, 0, -.053 * heat);
            p.tube(mark, bend.add(0, 0, -.054 * heat), .020 * heat, .014 * heat, 4, 0xFF6C27, 247, true);
            p.tube(bend.add(0, 0, -.054 * heat), tip.add(0, .043 * heat, -.031 * heat),
                    .014 * heat, 0, 4, 0xCE3119, 223, true);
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
