package discman.client;

import discman.GolemEntity;
import discman.DiscArmor;
import discman.PassiveArmor;
import discman.Skills2;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Движение на клиенте: ходьба по воде и лаве, двойной прыжок, прыжок голема. */
final class Passives {
    private static boolean wasJump, used;
    private static int airTicks;
    private static ClientPlayerEntity previous;

    static void tick(MinecraftClient c) {
        ClientPlayerEntity p = c.player;
        if (p == null || c.world == null) return;
        if (p != previous) {
            previous = p;
            used = false;
            airTicks = 0;
        }
        airTicks = p.isOnGround() ? 0 : Math.min(20, airTicks + 1);
        if (discman.RecordAbilities.inverted(p)) {
            wasJump = c.options.jumpKey.isPressed();
            used = false;
            return;
        }
        boolean water = DiscArmor.hasPassive(p, Skills2.DIAMOND);
        boolean lava = DiscArmor.hasPassive(p, Skills2.NETHERITE);
        boolean jump = c.options.jumpKey.isPressed();
        boolean fresh = jump && !wasJump;
        wasJump = jump;
        if ((!water && !lava) || p.hasVehicle() || p.getAbilities().flying || p.isSpectator() || !p.isAlive()) return;

        Vec3d v = p.getVelocity();
        if (water && !p.isSneaking()) {
            double surface = PassiveArmor.waterSurface(p, p.getX(), p.getZ()) + .002;
            if (p.getY() <= surface + .05 && v.y <= .05) {
                standOnFluid(p, v, surface, jump);
                return;
            }
        }
        if (lava && !p.isSneaking()) {
            for (double offset : new double[]{0.05, -0.2}) {
                BlockPos at = new BlockPos(p.getX(), p.getY() + offset, p.getZ());
                var fluid = c.world.getFluidState(at);
                if (!fluid.isIn(FluidTags.LAVA) || !c.world.getFluidState(at.up()).isEmpty()) continue;
                double surface = at.getY() + fluid.getHeight(c.world, at) + .002;
                if (p.getY() > surface + .05 || v.y > .05) continue;
                standOnFluid(p, v, surface, jump);
                return;
            }
        }
        // незерит: если всё же провалился в лаву, всплываем наверх
        if (lava && p.isInLava() && !p.isSneaking()) {
            p.setVelocity(v.x, 0.28, v.z);
            return;
        }
        if (p.isOnGround()) used = false;
        else if (fresh && lava && airTicks >= 3 && !used && !p.isTouchingWater() && !p.isFallFlying()) {
            used = true; // второй прыжок в воздухе
            p.setVelocity(v.x, discman.PassiveArmor.JUMP_SPEED, v.z);
            DiscmanClient.send(6);
        }
    }

    private static void standOnFluid(ClientPlayerEntity player, Vec3d velocity, double surface, boolean jump) {
        player.setPosition(player.getX(), surface, player.getZ());
        player.setVelocity(velocity.x, jump ? .42 : 0, velocity.z);
        player.setOnGround(true);
        player.fallDistance = 0;
        used = false;
    }

    static void golemJump(MinecraftClient c) {
        if (c.player == null || !(c.player.getVehicle() instanceof GolemEntity g) || !g.isOnGround()) return;
        g.setVelocity(g.getVelocity().x, 1.0, g.getVelocity().z);
        DiscmanClient.send(4);
    }
}
