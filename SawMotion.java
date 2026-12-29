package discman.client;

import discman.Discman;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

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

    public static void trail(MatrixStack matrices, VertexConsumerProvider buffers, long now, float equip) {
        Stroke active = local(now);
        if (active.phase < .36f || active.phase > .79f) return;
        Paint paint = new Paint(matrices, buffers);
        int color = RhythmHud.color(3);
        for (int i = 9; i > 0; i--) {
            Stroke from = local(now - i * 7), to = local(now - (i - 1) * 7);
            if (from.phase < .33f || from.phase > .69f || to.phase <= from.phase) continue;
            Pose a = firstPerson(from), b = firstPerson(to);
            int alpha = (int) (135 * (1 - i / 10f) * Math.min(1, (.80f - active.phase) * 8));
            Vec3d aTip = a.blade(.95, equip), bTip = b.blade(.95, equip);
            paint.add(aTip, bTip, b.blade(.28, equip), a.blade(.28, equip), 0xDDEEFF, color, alpha, 0);
            paint.add(aTip.add(0, .022, 0), bTip.add(0, .022, 0), bTip, aTip, color, 0xFFF0FA, 0, alpha);
        }
        paint.flush();
    }

}
