package discman.client;

import discman.FxEntity;
import discman.CopperRicochet;
import discman.SolarDive;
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
    private static Vec3d pos, look, origin, targetPosition;
    private static FxEntity ricochet;
    private static Perspective previous;
    private static net.minecraft.world.World world;
    private static float yaw;

    public static void start(int kind, int subject, int target, int ticks) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (kind == 0) { stop(c); return; }
        if (c.player == null) return;
        if (shot == 0) previous = c.options.getPerspective();
        world = c.world;
        shot = kind; subjectId = subject; targetId = target; length = ticks; time = 0;
        pos = look = origin = targetPosition = null;
        ricochet = null;
        yaw = c.player.getYaw();
        c.options.setPerspective(Perspective.THIRD_PERSON_BACK);
    }
    public static void tick(MinecraftClient c) {
        if (shot == 0 || c.isPaused()) return;
        if (c.world != world || c.player == null || !c.player.isAlive() || ++time >= length) stop(c);
    }

    private static void stop(MinecraftClient client) {
        if (shot != 0) client.options.setPerspective(previous);
        shot = 0;
        ricochet = null;
        world = null;
    }
    public static int shotOf(Entity e) { return shot != 0 && e.getId() == subjectId ? shot : 0; }
    public static int activeShot() { return shot; }
    public static float sceneYaw() { return yaw; }
    public static int time() { return time; }
    /** Во время ульты видны только герой и враг. */
    public static boolean hides(Entity e) {
        return shot != 0 && shot != FxEntity.MAGMA && shot != FxEntity.COPPER && e.getId() != subjectId
                && e.getId() != targetId && !(e instanceof FxEntity) && !(e instanceof discman.GolemEntity);
    }

    public static double fieldOfView(double base, float delta) {
        if (shot != FxEntity.NETHER_STAGE) return base;
        float t = time + delta;
        double speed = MathHelper.clamp((t - SolarDive.DIVE) / 27.0, 0, 1);
        double recoil = MathHelper.clamp(1 - (t - SolarDive.IMPACT) / 20.0, 0, 1);
        if (t < SolarDive.MOUNT) return Math.max(35, base - 14);
        if (t < SolarDive.IMPACT) return Math.min(105, base + speed * 15);
        return Math.min(105, base + recoil * 21);
    }

    private static Vec3d lerped(Entity e, float d) {
        return new Vec3d(MathHelper.lerp(d, e.lastRenderX, e.getX()), MathHelper.lerp(d, e.lastRenderY, e.getY()),
                MathHelper.lerp(d, e.lastRenderZ, e.getZ()));
    }

    public static Vec3d[] frame(float delta) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (shot == 0 || shot == FxEntity.MAGMA || c.world == null) return null;
        Entity s = c.world.getEntityById(subjectId);
        if (s == null) return null;
        Entity foe = c.world.getEntityById(targetId);
        float t = time + delta;
        Vec3d at = lerped(s, delta), want, to;
        if (origin == null) origin = at;
        Vec3d face = Vec3d.fromPolar(0, yaw), side = new Vec3d(-face.z, 0, face.x);
        int part;
        if (shot == FxEntity.COPPER) {
            part = t < CopperRicochet.RELEASE ? 0 : 1;
            if (part == 0) {
                want = at.add(face.multiply(6.5 - t * .03)).add(side.multiply(2)).add(0, .8, 0);
                to = at.add(0, 2.6, 0);
            } else {
                if (ricochet == null) {
                    ricochet = c.world.getEntitiesByClass(FxEntity.class, s.getBoundingBox().expand(44),
                            e -> e.kind() == FxEntity.ORB && e.ownerId() == subjectId && !e.isRemoved())
                            .stream().findFirst().orElse(null);
                }
                if (ricochet != null && !ricochet.isRemoved()) targetPosition = lerped(ricochet, delta);
                to = targetPosition == null ? at.add(0, 4.2, 0) : targetPosition;
                want = to.add(side.multiply(8)).subtract(face.multiply(4)).add(0, 3.6, 0);
            }
        } else if (shot == FxEntity.AMETHYST) {
            part = t < 30 ? 0 : t < 72 ? 1 : 2;
            if (part == 0) { want = at.add(face.multiply(2.6 - t * 0.02)).add(0, 1.8, 0); to = at.add(0, 1.6, 0); }
            else if (part == 1) {
                double a = Math.atan2(face.z, face.x) + 0.6 + (t - 30) * 0.035;
                want = at.add(Math.cos(a) * 10, 3.5, Math.sin(a) * 10); to = at.add(face.multiply(3)).add(0, 2.5, 0);
            } else { want = at.subtract(face.multiply(5)).add(side.multiply(2.2)).add(0, 3, 0); to = at.add(face.multiply(10)).add(0, 1.8, 0); }
        } else if (shot == FxEntity.NETHER_STAGE) {
            if (foe != null && targetPosition == null) targetPosition = lerped(foe, delta);
            Vec3d f = targetPosition == null ? origin.add(face.multiply(5)) : targetPosition;
            Vec3d sun = SolarDive.sun(f, yaw, t);
            if (t < SolarDive.MOUNT) {
                part = 0;
                want = f.add(side.multiply(3.2)).subtract(face.multiply(2.6)).add(0, 1.6, 0);
                to = f.add(0, 1.2, 0);
            } else if (t < SolarDive.DIVE) {
                part = 1;
                want = at.add(side.multiply(5.5)).add(face.multiply(4.5)).add(0, 1.5, 0);
                to = at.add(0, 0.45, 0).lerp(sun, 0.33);
            } else if (t < SolarDive.JUMP) {
                part = 2;
                want = sun.add(side.multiply(9)).subtract(face.multiply(5)).add(0, 5, 0);
                to = sun.lerp(f.add(0, 1, 0), 0.14);
            } else if (t < SolarDive.JUMP + 9) {
                part = 3;
                want = sun.add(side.multiply(10)).add(face.multiply(3)).add(0, 3.3, 0);
                to = at.lerp(sun, 0.52);
            } else if (t < SolarDive.IMPACT) {
                part = 4;
                want = f.subtract(side.multiply(13)).subtract(face.multiply(5)).add(0, 4.8, 0);
                to = sun.lerp(f.add(0, 1, 0), 0.46);
            } else {
                part = 5;
                double age = t - SolarDive.IMPACT;
                double shake = Math.max(0, 1 - age / 12) * 0.38;
                want = f.subtract(side.multiply(15 + age * 0.12)).subtract(face.multiply(9))
                        .add(Math.sin(t * 3.1) * shake, 8 + Math.cos(t * 2.4) * shake, 0);
                to = f.add(0, 2, 0);
            }
        } else if (shot == FxEntity.LAPIS_STAGE) {
            // Сервер поднимает героя на восемь блоков над началом сцены.
            Vec3d sea = at.add(face.multiply(13)).add(0, -3.60, 0);
            if (t < 90) {
                part = 0;
                want = at.add(side.multiply(7)).add(face.multiply(3)).add(0, 3.2, 0);
                to = at.add(face.multiply(2.4)).add(0, 1.2, 0);
            } else if (t < 130) {
                part = 1;
                want = sea.add(side.multiply(10)).subtract(face.multiply(3)).add(0, 6, 0);
                to = foe == null ? sea : lerped(foe, delta);
            } else {
                part = 2;
                want = sea.add(side.multiply(6.7)).add(face.multiply(3.35)).add(0, 2.5, 0);
                to = sea.add(0, 0.26, 0);
            }
        } else if (shot >= FxEntity.EMERALD_STAGE) {
            Vec3d f = foe != null ? lerped(foe, delta) : at.add(face.multiply(3));
            float k = t / length;
            part = k < 0.25 ? 0 : k < 0.45 ? 1 : k < 0.86 ? 2 : 3;
            if (shot == FxEntity.EMERALD_STAGE) {
                double a = Math.atan2(face.z, face.x) + 0.5 - t * 0.008;
                want = at.add(Math.cos(a) * 9, 2.5 + part * 0.5, Math.sin(a) * 9);
                to = at.add(face.multiply(3)).add(0, 2, 0);
                part = 0;
            } else if (part == 0) { want = at.add(side.multiply(11)).subtract(face.multiply(6)).add(0, 5, 0); to = at.add(face.multiply(5)).add(0, 1, 0); }
            else if (part == 1) {
                // крупный план лица: сидя в алмазной сцене герой смотрит назад
                Vec3d front = Vec3d.fromPolar(0, s.getYaw());
                want = at.add(front.multiply(3.2)).add(0, 1.7, 0); to = at.add(0, 1.4, 0);
            } else if (part == 2) {
                want = at.add(side.multiply(7)).subtract(face.multiply(5)).add(0, 4, 0);
                to = f.add(0, 1, 0);
            } else { want = at.add(side.multiply(13)).add(0, 6, 0); to = f.add(0, 1, 0); }
        } else {
            Vec3d f = foe != null ? lerped(foe, delta) : at.add(face.multiply(8));
            Vec3d d = new Vec3d(f.x - origin.x, 0.001, f.z - origin.z).normalize(), across = new Vec3d(-d.z, 0, d.x);
            part = t < 60 ? 0 : t < 95 ? 1 : t < 190 ? 2 : 3;
            if (part == 0) { want = origin.add(d.multiply(10)).add(across.multiply(5)).add(0, 1, 0); to = at.add(0, 0.5, 0); }
            else if (part == 1) { want = at.add(d.multiply(4.5 - (t - 60) * 0.03)).add(0, 1.6, 0); to = at.add(0, 1.2, 0); }
            else if (part == 2) {
                double k = MathHelper.clamp((t - 130) / 40.0, 0, 1);
                want = origin.add(across.multiply(14)).subtract(d.multiply(5)).add(0, 9, 0);
                to = at.add(f.subtract(at).multiply(0.85)).add(0, 12 - 10 * k, 0);
            } else { want = origin.add(across.multiply(9)).add(0, 5, 0); to = at.add(0, 1, 0); }
        }
        HitResult hit = c.world.raycast(new RaycastContext(to, want, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, s));
        if (hit.getType() != HitResult.Type.MISS) want = hit.getPos().add(to.subtract(hit.getPos()).normalize().multiply(0.3));
        // плавно внутри плана, резкая склейка между планами
        if (pos == null || part != lastPart) { pos = want; look = to; }
        else {
            pos = pos.add(want.subtract(pos).multiply(shot == FxEntity.COPPER && part == 1 ? .35 : .08));
            look = look.add(to.subtract(look).multiply(shot == FxEntity.COPPER && part == 1 ? .48 : .12));
        }
        lastPart = part;
        return new Vec3d[]{pos, look};
    }
    private static int lastPart;
}
