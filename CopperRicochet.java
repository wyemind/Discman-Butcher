package discman;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** The orb commits to one living target at a time and arcs to the next visible enemy on impact. */
public final class CopperRicochet {
    public static final int RELEASE = 52, DURATION = 140;
    private static final int MAX_HITS = 5;
    private final Set<UUID> struck = new HashSet<>();
    private LivingEntity target;
    private Vec3d launch, wake;
    private int legTime, legLength;

    CopperRicochet(ServerPlayerEntity player, Vec3d position, float yaw) {
        launch = wake = position;
        target = first(player, position, yaw);
        if (target != null) beginLeg(position);
    }

    private static LivingEntity first(ServerPlayerEntity player, Vec3d position, float yaw) {
        Vec3d forward = Vec3d.fromPolar(0, yaw);
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity enemy : Skills.targets(player, new Box(position, position).expand(30))) {
            if (!enemy(player, enemy) || !clear(player, position, center(enemy))) continue;
            Vec3d direction = center(enemy).subtract(position);
            Vec3d horizontal = new Vec3d(direction.x, 0, direction.z);
            double distance = direction.length();
            double aim = horizontal.lengthSquared() < 1 ? 1 : horizontal.normalize().dotProduct(forward);
            if (distance > 30 || aim < .15 || Math.abs(direction.y) > 13) continue;
            double score = distance + (1 - aim) * 17;
            if (score < bestScore) { bestScore = score; best = enemy; }
        }
        return best;
    }

    private LivingEntity next(ServerPlayerEntity player, Vec3d position) {
        LivingEntity nearest = null;
        double best = 16 * 16;
        for (LivingEntity enemy : Skills.targets(player, new Box(position, position).expand(16))) {
            if (struck.contains(enemy.getUuid()) || !enemy(player, enemy)) continue;
            double distance = center(enemy).squaredDistanceTo(position);
            if (distance < best && clear(player, position, center(enemy))) {
                nearest = enemy;
                best = distance;
            }
        }
        return nearest;
    }

    static boolean enemy(ServerPlayerEntity caster, LivingEntity entity) {
        if (!entity.isAlive() || entity.isSpectator() || caster.isTeammate(entity)) return false;
        if (entity instanceof ServerPlayerEntity player)
            return !player.isCreative() && caster.shouldDamagePlayer(player);
        return entity instanceof Monster || entity instanceof MobEntity mob && mob.getTarget() == caster;
    }

    private static Vec3d center(LivingEntity entity) { return entity.getBoundingBox().getCenter(); }

    private static boolean clear(ServerPlayerEntity caster, Vec3d a, Vec3d b) {
        return a.squaredDistanceTo(b) < 1e-4 || caster.world.raycast(new RaycastContext(a, b,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, caster)).getType() == HitResult.Type.MISS;
    }

    private void beginLeg(Vec3d at) {
        launch = wake = at;
        legTime = 0;
        legLength = Math.max(4, (int) Math.ceil(at.distanceTo(center(target)) / 1.48));
    }

    boolean hasTarget() { return target != null; }

    /** Returns false once the last valid bounce has resolved. */
    boolean tick(ServerPlayerEntity player, FxEntity orb, float power) {
        if (target == null) return false;
        Vec3d from = orb.getPos();
        if (target.world != player.world || !enemy(player, target)) {
            target = next(player, from);
            if (target == null) return false;
            beginLeg(from);
        }
        Vec3d goal = center(target);
        double t = ++legTime / (double) legLength;
        double lift = Math.min(1.7, launch.distanceTo(goal) * .13) * Math.sin(t * Math.PI);
        Vec3d at = launch.lerp(goal, t).add(0, lift, 0);
        if (!clear(player, from, at)) {
            struck.add(target.getUuid());
            target = next(player, from);
            if (target == null) return false;
            beginLeg(from);
            return true;
        }
        orb.setPosition(at.x, at.y, at.z);
        if ((legTime % 3 == 0 || t >= 1) && at.squaredDistanceTo(wake) > .05) {
            Vec3d direction = at.subtract(wake);
            double horizontal = Math.hypot(direction.x, direction.z);
            Skills.fx(player, FxEntity.COPPER_WAKE, wake, -1, 10).aim(
                    (float) Math.toDegrees(Math.atan2(-direction.x, direction.z)),
                    (float) -Math.toDegrees(Math.atan2(direction.y, horizontal)), (float) direction.length());
            wake = at;
        }
        if (t < 1) return true;
        struck.add(target.getUuid());
        Skills.hit(player, target, 14 * power);
        Skills.fx(player, FxEntity.COPPER_FINISH, at, -1, 13).aim(0, 0, Math.max(.60f, target.getHeight()));
        player.getWorld().playSound(null, at.x, at.y, at.z, SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT,
                player.getSoundCategory(), .8f, 1.25f + struck.size() * .1f);
        if (struck.size() >= MAX_HITS) return false;
        target = next(player, at);
        if (target == null) return false;
        beginLeg(at);
        return true;
    }
}
