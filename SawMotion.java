package discman.client;

import discman.Discman;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;
import net.minecraft.util.math.Vector4f;

public final class SawMotion {
    private static long began = -10000;
    private static int windup = 116;
    private static int direction = -1;
    private static boolean wasCutting;

    public record Stroke(float phase, int direction) {}

    public record Pose(float x, float y, float z, float yaw, float roll, float pitch) {
        Vec3d blade(double distance, double equip) {
            double length = distance * .84;
            double ay = Math.toRadians(yaw), az = Math.toRadians(roll);
            return new Vec3d(x + Math.cos(ay) * Math.cos(az) * length,
                    y - equip * .6 + Math.sin(az) * length, z - Math.sin(ay) * Math.cos(az) * length);
        }
    }

    private static final Pose READY = new Pose(.46f, -.43f, -.82f, 101, 21, 0);

    private SawMotion() {}

    static void update(MinecraftClient client) {
        boolean cutting = client.player != null && client.player.isAlive() && client.currentScreen == null
                && CineCamera.activeShot() == 0 && client.options.attackKey.isPressed()
                && client.player.getMainHandStack().isOf(Discman.ITEM);
        long now = Util.getMeasuringTimeMs();
        if (cutting) {
            long since = now - began;
            long beat = DiscPlayer.nextBeatDelay();
            boolean approachingBeat = beat >= 72 && beat <= 222;
            if ((!wasCutting && since >= 286) || (since >= windup + 210
                    && (approachingBeat || since >= (DiscPlayer.playing() ? 655 : 410)))) {
                began = now;
                windup = approachingBeat ? (int) beat - 52 : 116;
                direction = -direction;
                client.player.swingHand(Hand.MAIN_HAND);
            }
        }
        wasCutting = cutting;
    }

    public static Stroke local(long now) {
        float age = now - began;
        if (age < 0 || age > windup + 246) return new Stroke(1, direction);
        float phase = age < windup ? age / windup * .34f
                : age < windup + 100 ? .34f + (age - windup) / 100 * .28f
                : .62f + (age - windup - 100) / 146 * .38f;
        return new Stroke(phase, direction);
    }

    public static Stroke forEntity(LivingEntity entity, float delta) {
        if (entity == MinecraftClient.getInstance().player) return local(Util.getMeasuringTimeMs());
        float progress = entity.getHandSwingProgress(delta);
        return new Stroke(progress <= 0 ? 1 : progress, ((entity.age - entity.handSwingTicks) / 6 & 1) == 0 ? 1 : -1);
    }

    public static Pose firstPerson(Stroke stroke) {
        boolean forward = stroke.direction == 1;
        Pose back = forward ? new Pose(.68f, -.24f, -.86f, 38, 36, -14)
                : new Pose(-.21f, -.29f, -.88f, 154, 39, 19);
        Pose through = forward ? new Pose(-.31f, -.42f, -1.05f, 150, -13, -31)
                : new Pose(.47f, -.29f, -1.03f, 27, -10, 23);
        float phase = stroke.phase;
        if (phase < .34f) return mix(READY, back, ease(phase / .34f));
        if (phase < .62f) return mix(back, through, ease((phase - .34f) / .28f));
        return mix(through, READY, ease((phase - .62f) / .38f));
    }

    public static float armPitch(Stroke stroke) {
        return key(stroke.phase, -.55f, -1.53f, -.86f);
    }

    public static float armYaw(Stroke stroke) {
        return key(stroke.phase, -.1f, -.86f * stroke.direction, .93f * stroke.direction);
    }

    public static float armRoll(Stroke stroke) {
        return key(stroke.phase, 0, .74f * stroke.direction, -.52f * stroke.direction);
    }

    private static float key(float phase, float ready, float back, float through) {
        if (phase < .34f) return MathHelper.lerp(ease(phase / .34f), ready, back);
        if (phase < .62f) return MathHelper.lerp(ease((phase - .34f) / .28f), back, through);
        return MathHelper.lerp(ease((phase - .62f) / .38f), through, ready);
    }

    private static Pose mix(Pose a, Pose b, float t) {
        return new Pose(MathHelper.lerp(t, a.x, b.x), MathHelper.lerp(t, a.y, b.y), MathHelper.lerp(t, a.z, b.z),
                MathHelper.lerp(t, a.yaw, b.yaw), MathHelper.lerp(t, a.roll, b.roll), MathHelper.lerp(t, a.pitch, b.pitch));
    }

    private static float ease(float t) { return t * t * (3 - 2 * t); }

    public static void trail(MatrixStack matrices, VertexConsumerProvider buffers, long now, float equip, int disc) {
        renderTrail(matrices, buffers, disc, ms -> local(now - ms), stroke -> {
            Pose pose = firstPerson(stroke);
            return new SawStrokeFx.Edge(pose.blade(.95, equip), pose.blade(.28, equip));
        });
    }

    static void armTrail(MatrixStack matrices, VertexConsumerProvider buffers, LivingEntity player,
                         ModelPart arm, float delta, int disc) {
        Stroke active = forEntity(player, delta);
        long now = Util.getMeasuringTimeMs();
        boolean own = player == MinecraftClient.getInstance().player;
        renderTrail(matrices, buffers, disc,
                ms -> own ? local(now - ms) : new Stroke(active.phase - ms / 300f, active.direction),
                stroke -> {
                    MatrixStack pose = new MatrixStack();
                    pose.translate(arm.pivotX / 16f, arm.pivotY / 16f, arm.pivotZ / 16f);
                    pose.multiply(Vec3f.POSITIVE_Z.getRadialQuaternion(armRoll(stroke)));
                    pose.multiply(Vec3f.POSITIVE_Y.getRadialQuaternion(armYaw(stroke)));
                    pose.multiply(Vec3f.POSITIVE_X.getRadialQuaternion(armPitch(stroke)));
                    placeInHand(pose);
                    return new SawStrokeFx.Edge(blade(pose, .95f), blade(pose, .28f));
                });
    }

    static void placeInHand(MatrixStack matrices) {
        matrices.translate(.01, .59, -.035);
        matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(45));
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(99));
        matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(-12));
        matrices.scale(1.32f, 1.32f, 1.32f);
    }

    private static Vec3d blade(MatrixStack pose, float x) {
        Vector4f position = new Vector4f(x, -.063f, 0, 1);
        position.transform(pose.peek().getPositionMatrix());
        return new Vec3d(position.getX(), position.getY(), position.getZ());
    }

    private static void renderTrail(MatrixStack matrices, VertexConsumerProvider buffers, int disc,
                                    java.util.function.IntFunction<Stroke> sample,
                                    java.util.function.Function<Stroke, SawStrokeFx.Edge> edge) {
        Stroke active = sample.apply(0);
        if (active.phase < .36f || active.phase > .79f) return;
        Paint paint = new Paint(matrices, buffers);
        for (int i = 9; i > 0; i--) {
            Stroke from = sample.apply(i * 7), to = sample.apply((i - 1) * 7);
            if (from.phase < .33f || from.phase > .70f || to.phase <= from.phase) continue;
            int opacity = (int) (208 * (1 - i / 10f) * Math.min(1, (.80f - active.phase) * 8));
            SawStrokeFx.segment(paint, disc, edge.apply(from), edge.apply(to), i, opacity);
        }
        paint.flush();
    }
}
