package discman.client;

import discman.DiscDevices;
import discman.Discman;
import discman.Skills;
import discman.Skills2;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RedstoneWireBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.tag.BlockTags;
import net.minecraft.tag.FluidTags;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;
import net.minecraft.world.RaycastContext;

final class DiscCompanions {
    private static ClientPlayerEntity owner;
    private static int active = -1;
    private static Vec3d target;

    private DiscCompanions() {}

    static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        int disc = player == null || !player.isAlive() || player.isSpectator() ? -1 : DiscDevices.companion(player);
        boolean changed = player != owner || disc != active;
        owner = player;
        active = disc;
        if (disc < 0) {
            target = null;
            return;
        }
        if (changed || player.age % 16 == 0) target = find(player, disc);
    }

    private static Vec3d find(ClientPlayerEntity player, int disc) {
        return switch (disc) {
            case Skills.GOLD -> player.world.getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(15),
                            item -> item.isAlive() && (item.getStack().isOf(Items.GOLD_INGOT)
                                    || item.getStack().isOf(Items.GOLD_NUGGET) || item.getStack().isOf(Items.RAW_GOLD)))
                    .stream().filter(item -> player.canSee(item))
                    .min(java.util.Comparator.comparingDouble(player::squaredDistanceTo)).map(ItemEntity::getPos).orElse(null);
            case Skills2.EMERALD -> player.world.getEntitiesByClass(VillagerEntity.class, player.getBoundingBox().expand(25),
                            VillagerEntity::isAlive).stream().min(java.util.Comparator.comparingDouble(player::squaredDistanceTo))
                    .map(VillagerEntity::getEyePos).orElse(null);
            case Skills2.LAPIS -> airAbove(player);
            default -> nearbyBlock(player, disc);
        };
    }

    private static Vec3d airAbove(PlayerEntity player) {
        if (!player.isSubmergedInWater()) return null;
        BlockPos head = new BlockPos(player.getEyePos());
        for (int dy = 1; dy <= 30; dy++) {
            BlockPos pos = head.up(dy);
            var state = player.world.getBlockState(pos);
            if (state.getFluidState().isIn(FluidTags.WATER)) continue;
            return state.isAir() ? Vec3d.ofCenter(pos) : null;
        }
        return null;
    }

    private static Vec3d nearbyBlock(PlayerEntity player, int disc) {
        var world = player.world;
        Vec3d eye = player.getEyePos();
        double nearest = disc == Skills.COPPER ? 80 : 132;
        Vec3d target = null;
        BlockPos start = player.getBlockPos();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int dx = -11; dx <= 11; dx++) for (int dz = -11; dz <= 11; dz++) {
            int horizontal = dx * dx + dz * dz;
            if (horizontal >= nearest || !world.isChunkLoaded((start.getX() + dx) >> 4, (start.getZ() + dz) >> 4)) continue;
            for (int dy = -5; dy <= 5; dy++) {
                if (horizontal + dy * dy >= nearest) continue;
                pos.set(start.getX() + dx, start.getY() + dy, start.getZ() + dz);
                BlockState state = world.getBlockState(pos);
                boolean match = switch (disc) {
                    case Skills.COPPER -> state.isOf(Blocks.REDSTONE_WIRE) && state.get(RedstoneWireBlock.POWER) == 0;
                    case Skills2.NETHERITE -> state.getFluidState().isIn(FluidTags.LAVA) && world.isAir(pos.up());
                    case Skills2.DIAMOND -> exposedOre(player, pos, state);
                    case Skills.AMETHYST -> state.isAir() && horizontal >= 9 && world.getLightLevel(pos) <= 7
                            && world.isAir(pos.up()) && world.getBlockState(pos.down()).isOpaque()
                            && ((world.getBlockState(pos.north()).isOpaque() && world.getBlockState(pos.south()).isOpaque())
                            || (world.getBlockState(pos.west()).isOpaque() && world.getBlockState(pos.east()).isOpaque()));
                    default -> false;
                };
                if (!match) continue;
                Vec3d aim = Vec3d.ofCenter(pos);
                BlockHitResult line = world.raycast(new RaycastContext(eye, aim, RaycastContext.ShapeType.COLLIDER,
                        RaycastContext.FluidHandling.NONE, player));
                if (line.getType() != HitResult.Type.MISS && !line.getBlockPos().equals(pos)) continue;
                nearest = horizontal + dy * dy;
                target = aim;
            }
        }
        return target;
    }

    private static boolean exposedOre(PlayerEntity player, BlockPos pos, BlockState state) {
        if (!state.isIn(BlockTags.COAL_ORES) && !state.isIn(BlockTags.COPPER_ORES) && !state.isIn(BlockTags.IRON_ORES)
                && !state.isIn(BlockTags.GOLD_ORES) && !state.isIn(BlockTags.DIAMOND_ORES)
                && !state.isIn(BlockTags.LAPIS_ORES) && !state.isIn(BlockTags.REDSTONE_ORES)
                && !state.isIn(BlockTags.EMERALD_ORES)) return false;
        for (Direction side : Direction.values()) if (player.world.isAir(pos.offset(side))) return true;
        return false;
    }

    static void world(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || context.consumers() == null) return;
        float delta = context.tickDelta();
        Vec3d camera = context.camera().getPos();
        MatrixStack matrices = context.matrixStack();
        Paint paint = new Paint(matrices, context.consumers());
        for (PlayerEntity player : client.world.getPlayers()) {
            int disc = DiscDevices.companion(player);
            if (disc < 0 || !player.isAlive() || player.isInvisible() || player.isSpectator()) continue;
            if (player == client.player && client.options.getPerspective().isFirstPerson()) continue;
            Vec3d center = player.getLerpedPos(delta);
            if (center.squaredDistanceTo(camera) > 1600) continue;
            float age = player.age + delta;
            double swing = Math.sin(age * .058), bob = Math.sin(age * .122);
            Vec3d forward = Vec3d.fromPolar(0, MathHelper.lerpAngleDegrees(delta, player.prevBodyYaw, player.bodyYaw));
            Vec3d side = point(forward.z, 0, -forward.x);
            if (player.getMainArm() == net.minecraft.util.Arm.LEFT) side = side.negate();
            Vec3d pos = center.add(0, player.getHeight() * .91 + .125 + bob * .09, 0)
                    .add(side.multiply(.61 + swing * .09)).subtract(forward.multiply(.16 + swing * .13)).subtract(camera);
            matrices.push();
            matrices.translate(pos.x, pos.y, pos.z);
            double yaw = player.bodyYaw + 20 * swing;
            if (player == owner && target != null) {
                Vec3d direction = target.subtract(center);
                yaw = Math.toDegrees(Math.atan2(-direction.x, direction.z));
            }
            matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion((float) -yaw));
            matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion((float) (swing * 13)));
            matrices.scale(.41f, .41f, .41f);
            familiar(paint, disc, age);
            matrices.pop();
        }
        paint.flush();
    }

    static void hud(MatrixStack matrices, float delta) {
        var client = MinecraftClient.getInstance();
        if (active < 0 || owner == null || target == null || client.currentScreen != null || client.options.hudHidden
                || CineCamera.activeShot() != 0) return;
        Vec3d offset = target.subtract(owner.getEyePos());
        double angle = Math.atan2(-offset.x, offset.z) - Math.toRadians(owner.getYaw());
        int width = client.getWindow().getScaledWidth();
        int color = 0xFF000000 | Discman.COLORS[active];
        int x = width - 18, y = 16;
        TranslatableText name = new TranslatableText("hud.discman.companion." + Discman.DISCS[active]);
        String text = name.getString() + "  " + Math.round(offset.length()) + " m";
        int label = x - 13 - client.textRenderer.getWidth(text);
        DrawableHelper.fill(matrices, label - 4, y - 6, x + 7, y + 7, 0xAB111C29);
        DrawableHelper.fill(matrices, label - 4, y + 6, x + 7, y + 7, color);
        client.textRenderer.drawWithShadow(matrices, text, label, y - 4, 0xEBF2FF);
        matrices.push();
        matrices.translate(x, y, 0);
        matrices.multiply(Vec3f.POSITIVE_Z.getRadialQuaternion((float) -angle));
        DrawableHelper.fill(matrices, -1, -6, 1, 4, color);
        DrawableHelper.fill(matrices, -4, -2, 4, 0, color);
        DrawableHelper.fill(matrices, -2, -4, 2, -2, color);
        matrices.pop();
    }

    private static void familiar(Paint p, int disc, float age) {
        switch (disc) {
            case Skills.COPPER -> firefly(p, age);
            case Skills.AMETHYST -> gemstone(p, .40, .37, 0x9F68E0, 0xE2B1FA, age);
            case Skills2.DIAMOND -> gemstone(p, .34, .29, 0x75CAE6, 0xC8F6FF, age * 1.18f);
            case Skills.GOLD -> scarab(p, age);
            case Skills2.LAPIS -> fish(p, age);
            case Skills2.NETHERITE -> ember(p, age);
            case Skills2.EMERALD -> sprout(p, age);
            default -> { }
        }
    }

    private static void firefly(Paint p, float age) {
        p.ball(Vec3d.ZERO, .22, .18, .35, 0xBD7547, 255, false);
        p.ball(point(0, .003, -.06), .16, .132, .15, 0xFF9D59, 255, false);
        double flutter = .25 * Math.sin(age * .75);
        for (int side : new int[]{-1, 1}) {
            Vec3d root = point(side * .10, .12, .09);
            p.add(root, root.add(0, 0, -.26), point(side * .64, .09 - flutter, -.25),
                    point(side * .48, .11 - flutter, .16), 0xB0F0FA, 0x83B4F4, 184, 141);
            p.ball(point(side * .088, .067, .28), .052, .052, .058, 0x8EE9EA, 255, true);
        }
    }

    private static void gemstone(Paint p, double height, double radius, int body, int tips, float age) {
        p.m.push();
        p.m.multiply(Vec3f.POSITIVE_Y.getRadialQuaternion(age * .055f));
        p.tube(point(0, -height, 0), Vec3d.ZERO, .008, radius, 5, body, 255, false);
        p.tube(Vec3d.ZERO, point(0, height, 0), radius, .008, 5, tips, 255, false);
        p.m.pop();
        p.ring(Vec3d.ZERO, radius * 1.42, .038, .56, age * .069, tips, 175);
    }

    private static void scarab(Paint p, float age) {
        p.ball(Vec3d.ZERO, .27, .18, .352, 0x855228, 255, false);
        for (int side : new int[]{-1, 1}) {
            double q = .074 * Math.sin(age * .21 + side);
            p.ball(point(side * .126, .105 + q, -.071), .14, .12, .237, 0xF5C568, 255, false);
            p.tube(point(side * .14, .02, .25), point(side * .25, -.04, .42), .076, .023, 5, 0xDC9E40, 255, false);
        }
        p.ball(point(0, .04, .25), .149, .105, .13, 0xF3BD55, 255, false);
    }

    private static void fish(Paint p, float age) {
        p.ball(point(0, 0, .14), .203, .199, .37, 0x4D9DD7, 255, false);
        p.ball(point(0, -.081, .15), .16, .107, .275, 0xAAD9E2, 255, false);
        Vec3d tail = point(.222 * Math.sin(age * .24), 0, -.61);
        p.tube(point(0, 0, -.14), tail, .128, .027, 5, 0x3D7FD2, 255, false);
        p.quad(tail.add(0, .26, -.185), tail.add(0, .068, 0), tail.add(0, -.068, 0),
                tail.add(0, -.24, -.20), 0x5DD2E7, 255);
        for (int side : new int[]{-1, 1}) {
            p.ball(point(side * .16, .059, .285), .04, .048, .052, 0x182F52, 255, false);
        }
    }

    private static void ember(Paint p, float age) {
        p.tube(point(0, -.38, 0), Vec3d.ZERO, .018, .27, 6, 0x493343, 255, false);
        p.tube(Vec3d.ZERO, point(0, .40, 0), .28, .03, 6, 0x523647, 255, false);
        int color = Paint.mix(0xE4472B, 0xFFD071, .5 + .5 * Math.sin(age * .14));
        p.ring(Vec3d.ZERO, .297, .061, .12, age * .054, color, 227);
        for (int i = 0; i < 3; i++) {
            double a = i * 2.094 + age * .06;
            Vec3d root = point(Math.cos(a) * .19, -.096, Math.sin(a) * .19);
            p.tube(root, root.add(Math.cos(a) * .14, -.24, Math.sin(a) * .14), .062, .008, 5, color, 206, true);
        }
    }

    private static void sprout(Paint p, float age) {
        p.tube(point(0, -.29, 0), point(0, .15, 0), .04, .062, 6, 0x56A471, 255, false);
        p.ball(point(0, -.082, 0), .249, .213, .219, 0x51B38F, 255, false);
        for (int s : new int[]{-1, 1}) {
            Vec3d root = point(0, .12, 0), tip = point(s * .43, .32 + .091 * Math.sin(age * .17 + s), -.06);
            p.tube(root, tip, .056, .005, 4, 0x69CB77, 255, false);
            p.quad(root, root.lerp(tip, .66).add(0, .088, .103), tip, root.lerp(tip, .61).add(0, -.03, -.126),
                    0x9EE98D, 255);
            p.ball(point(s * .09, -.049, .195), .029, .054, .03, 0x25535A, 255, false);
        }
    }

    private static Vec3d point(double x, double y, double z) { return new Vec3d(x, y, z); }
}
