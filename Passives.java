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

        Vec3d v = p.getVelocity();
        boolean water = disc == Skills2.DIAMOND;
        // ищем поверхность нужной жидкости у ног или чуть ниже
        for (double offset : new double[]{0.05, -0.2}) {
            BlockPos at = new BlockPos(p.getX(), p.getY() + offset, p.getZ());
            var fluid = c.world.getFluidState(at);
            if (p.isSneaking() || !fluid.isIn(water ? FluidTags.WATER : FluidTags.LAVA)) continue;
            if (!c.world.getFluidState(at.up()).isEmpty()) continue;
            double surface = at.getY() + fluid.getHeight(c.world, at) + 0.002;
            if (p.getY() > surface + 0.05 || v.y > 0.05) continue;
            p.setPosition(p.getX(), surface, p.getZ());
            p.setVelocity(v.x, jump ? 0.42 : 0, v.z);
            p.setOnGround(true);
            p.fallDistance = 0;
            used = false;
            return;
        }
        // незерит: если всё же провалился в лаву, всплываем наверх
        if (!water && p.isInLava() && !p.isSneaking()) {
            p.setVelocity(v.x, 0.28, v.z);
            return;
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
