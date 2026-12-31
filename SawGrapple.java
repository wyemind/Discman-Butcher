package discman;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class SawGrapple {
    public static final int KEY = 7, WRAP_TICKS = 4, RETRACT_TICKS = 6;
    static final double REACH = 18;
    private static final int MAX_PULL_TICKS = 24;
    private final ItemStack saw;
    private final FxEntity effect;
    private final LivingEntity target;
    private final int flight;
    private int returnAt = -1;
    private boolean pulling;

    static boolean canStart(ServerPlayerEntity player) {
        return player.getMainHandStack().isOf(Discman.ITEM) && !player.hasVehicle() && !player.isFallFlying()
                && !player.getAbilities().flying && player.currentScreenHandler == player.playerScreenHandler;
    }

    SawGrapple(ServerPlayerEntity player, int disc) {
        saw = player.getMainHandStack();
        Vec3d eye = player.getEyePos();
        Vec3d limit = eye.add(player.getRotationVector().multiply(REACH));
        Vec3d end = player.getWorld().raycast(new RaycastContext(eye, limit, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, player)).getPos();
        LivingEntity hit = null;
        double closest = end.squaredDistanceTo(eye);
        for (LivingEntity entity : Skills.targets(player, new Box(eye, end).expand(.25))) {
            if (!validTarget(player, entity)) continue;
            Box body = entity.getBoundingBox();
            Vec3d point = body.contains(eye) ? eye : body.raycast(eye, end).orElse(null);
            if (point == null || point.squaredDistanceTo(eye) >= closest) continue;
            hit = entity;
            closest = point.squaredDistanceTo(eye);
        }
        target = hit;
        if (target != null) end = target.getBoundingBox().getCenter();
        flight = Math.max(2, (int) Math.ceil(eye.distanceTo(end) / 2.45));
        effect = Skills.fx(player, FxEntity.SAW_GRAPPLE, end, target == null ? -1 : target.getId(), 52);
        effect.style(disc);
        effect.aim(0, 0, flight);
        player.swingHand(Hand.MAIN_HAND, true);
        Skills.sound(player, SoundEvents.BLOCK_CHAIN_PLACE, 1.34f);
    }

    FxEntity effect() { return effect; }

    boolean tick(ServerPlayerEntity player, int t) {
        if (!player.isAlive() || player.isSpectator() || player.world != effect.world || effect.isRemoved()
                || player.getMainHandStack() != saw || !canStart(player) || GoldStatue.active(player)) {
            if (pulling && returnAt < 0 && player.isAlive() && player.world == effect.world && !player.hasVehicle())
                setVelocity(player, Vec3d.ZERO);
            return false;
        }
        if (returnAt >= 0) return t < returnAt + RETRACT_TICKS;
        if (target == null) {
            if (t >= flight) retract(player, t);
            return true;
        }
        if (!validTarget(player, target) || player.squaredDistanceTo(target) > (REACH + 3) * (REACH + 3)
                || !player.canSee(target)) {
            retract(player, t);
            return true;
        }

        Vec3d center = target.getBoundingBox().getCenter();
        effect.setPosition(center.x, center.y, center.z);
        if (t == flight) Skills.sound(player, SoundEvents.BLOCK_CHAIN_HIT, .82f);
        if (t < flight + WRAP_TICKS) return true;

        Vec3d toward = target.getPos().subtract(player.getPos());
        double distance = toward.length();
        double stop = Math.max(1.65, (target.getWidth() + player.getWidth()) * .5 + .65);
        if (distance <= stop + .18 || t >= flight + WRAP_TICKS + MAX_PULL_TICKS) {
            retract(player, t);
            return true;
        }
        double speed = Math.min(1.12, distance - stop);
        Vec3d step = toward.multiply(speed / distance);
        if (!player.getWorld().isSpaceEmpty(player, player.getBoundingBox().offset(step))) {
            // Give the normal step-up a chance at low ledges, while still stopping at walls.
            Vec3d lift = step.add(0, .48, 0);
            if (!player.isOnGround() || !player.getWorld().isSpaceEmpty(player, player.getBoundingBox().offset(lift))) {
                retract(player, t);
                return true;
            }
            step = lift;
        }
        setVelocity(player, step);
        pulling = true;
        return true;
    }

    private void retract(ServerPlayerEntity player, int t) {
        returnAt = t;
        effect.retractGrapple(t);
        if (pulling) setVelocity(player, Vec3d.ZERO);
        Skills.sound(player, SoundEvents.BLOCK_CHAIN_HIT, 1.48f);
    }

    private static boolean validTarget(ServerPlayerEntity player, LivingEntity entity) {
        if (!entity.isAlive() || entity.isSpectator() || entity.isRemoved() || entity.world != player.world
                || player.isTeammate(entity)) return false;
        return !(entity instanceof PlayerEntity other)
                || (!other.isCreative() && player.shouldDamagePlayer(other) && player.getServer().isPvpEnabled());
    }

    private static void setVelocity(ServerPlayerEntity player, Vec3d velocity) {
        player.setVelocity(velocity);
        player.fallDistance = 0;
        player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
    }
}
