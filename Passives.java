package discman.client;

import discman.GolemEntity;
import discman.Skills;
import discman.Skills2;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Движение на клиенте: ходьба по воде и лаве, двойной прыжок, прыжок голема. */
final class Passives {
    private static boolean wasJump, used;

    static void tick(MinecraftClient c) {
        ClientPlayerEntity p = c.player;
        if (p == null || c.world == null) return;
        int disc = Skills.disc(p);
        boolean jump = c.options.jumpKey.isPressed();
        boolean fresh = jump && !wasJump;
        wasJump = jump;
        if (disc != Skills2.DIAMOND && disc != Skills2.NETHERITE || p.hasVehicle() || p.getAbilities().flying) return;

        BlockPos below = new BlockPos(p.getX(), p.getY() - 0.1, p.getZ());
        var fluid = c.world.getFluidState(below);
        boolean can = fluid.isIn(FluidTags.WATER) && disc == Skills2.DIAMOND
                || fluid.isIn(FluidTags.LAVA) && disc == Skills2.NETHERITE;
        Vec3d v = p.getVelocity();
        if (can && !p.isSneaking() && v.y <= 0 && c.world.getFluidState(below.up()).isEmpty()) {
            double surface = below.getY() + 0.92;
            if (p.getY() <= surface + 0.12) {
                p.setPosition(p.getX(), surface, p.getZ());
                p.setVelocity(v.x, 0, v.z);
                p.setOnGround(true);
                p.fallDistance = 0;
                if (jump) p.setVelocity(v.x, 0.42, v.z);
                used = false;
                return;
            }
        }
        if (p.isOnGround()) used = false;
        else if (fresh && disc == Skills2.NETHERITE && !used && !p.isTouchingWater() && !p.isFallFlying()) {
            used = true; // второй прыжок в воздухе
            p.setVelocity(v.x, 0.6, v.z);
            DiscmanClient.send(6);
        }
    }

    static void golemJump(MinecraftClient c) {
        if (c.player == null || !(c.player.getVehicle() instanceof GolemEntity g) || !g.isOnGround()) return;
        g.setVelocity(g.getVelocity().x, 1.0, g.getVelocity().z);
        DiscmanClient.send(4);
    }
}
