package discman.client;

import discman.FxEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Кинокамера для ульт. */
public final class CineCamera {
    private static int shot, subjectId, targetId, length, time;
    private static Vec3d pos, look;
    private static float yaw;
    private static Vec3d anchor;
    private static Perspective previousPerspective;

    public static void start(int kind, int subject, int target, int ticks, Vec3d center) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (c.player == null) return;
        if (shot == 0) previousPerspective = c.options.getPerspective();
        anchor = center;
        shot = kind; subjectId = subject; targetId = target; length = ticks; time = 0;
        pos = look = null;
        yaw = c.player.getYaw();
        c.options.setPerspective(Perspective.THIRD_PERSON_BACK);
    }
    public static void tick(MinecraftClient c) {
        if (shot == 0 || c.isPaused()) return;
        if (c.world == null || ++time >= length) {
            shot = 0;
            c.options.setPerspective(previousPerspective);
        }
    }
    public static int shotOf(Entity e) { return shot != 0 && e.getId() == subjectId ? shot : 0; }
    public static int time() { return time; }
    /** Во время ульты видны только герой и враг. */
    public static boolean hides(Entity e) {
        return shot != 0 && e.getId() != subjectId && e.getId() != targetId && !(e instanceof FxEntity) && !(e instanceof discman.GolemEntity);
    }

    private static Vec3d lerped(Entity e, float d) {
        return new Vec3d(MathHelper.lerp(d, e.lastRenderX, e.getX()), MathHelper.lerp(d, e.lastRenderY, e.getY()),
                MathHelper.lerp(d, e.lastRenderZ, e.getZ()));
    }

    public static Vec3d[] frame(float delta) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (shot == 0 || c.world == null) return null;
        Entity s = c.world.getEntityById(subjectId);
        if (s == null) return null;
        float t = time + delta;
        Vec3d at = lerped(s, delta), want, to;
        Vec3d face = Vec3d.fromPolar(0, yaw), side = new Vec3d(-face.z, 0, face.x);
        int part;
        if (shot == FxEntity.COPPER) {
            part = t < 46 ? 0 : 1;
            if (part == 0) { want = at.add(face.multiply(6.5 - t * 0.03)).add(side.multiply(2)).add(0, 0.8, 0); to = at.add(0, 2.6, 0); }
            else { want = at.add(side.multiply(9)).subtract(face.multiply(4)).add(0, 4, 0); to = at.add(face.multiply((t - 46) * 0.3)).add(0, 1.5, 0); }
        } else if (shot == FxEntity.AMETHYST) {
            part = t < 30 ? 0 : t < 72 ? 1 : 2;
            if (part == 0) { want = at.add(face.multiply(2.6 - t * 0.02)).add(0, 1.8, 0); to = at.add(0, 1.6, 0); }
            else if (part == 1) {
                double a = Math.atan2(face.z, face.x) + 0.6 + (t - 30) * 0.035;
                want = at.add(Math.cos(a) * 10, 3.5, Math.sin(a) * 10); to = at.add(face.multiply(3)).add(0, 2.5, 0);
            } else { want = at.subtract(face.multiply(5)).add(side.multiply(2.2)).add(0, 3, 0); to = at.add(face.multiply(10)).add(0, 1.8, 0); }
        } else if (anchor != null) {
            discman.Ultimate ultimate = discman.Ultimate.fromKind(shot);
            part = t < 18 ? 0 : t < ultimate.impact - 8 ? 1 : 2;
            if (part == 0) {
                want = at.subtract(face.multiply(3)).add(side.multiply(2.8)).add(0, 2.5, 0);
                to = at.lerp(anchor, 0.4).add(0, 1.5, 0);
            } else {
                double angle = Math.atan2(side.z, side.x) + t * 0.014;
                double radius = part == 1 ? 10 : 13;
                want = anchor.add(Math.cos(angle) * radius, part == 1 ? 4 : 7, Math.sin(angle) * radius);
                to = anchor.add(0, part == 1 ? 2.6 : 1.4, 0);
            }
        } else {
            double a = Math.atan2(face.z, face.x) + 0.5 - t * 0.008;
            want = at.add(Math.cos(a) * 9, 2.5 + (t / length < 0.25 ? 0 : t / length < 0.45 ? 0.5 : t / length < 0.86 ? 1 : 1.5), Math.sin(a) * 9);
            to = at.add(face.multiply(3)).add(0, 2, 0);
            part = 0;
        }
        HitResult hit = c.world.raycast(new RaycastContext(to, want, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, s));
        if (hit.getType() != HitResult.Type.MISS) want = hit.getPos().add(to.subtract(hit.getPos()).normalize().multiply(0.3));
        // плавно внутри плана, резкая склейка между планами
        if (pos == null || part != lastPart) { pos = want; look = to; }
        else {
            pos = pos.add(want.subtract(pos).multiply(0.08));
            look = look.add(to.subtract(look).multiply(0.12));
        }
        lastPart = part;
        return new Vec3d[]{pos, look};
    }
    private static int lastPart;
}
