package discman;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.AbstractPressurePlateBlock;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

final class RecordMovement {
    private static final String ECHO = "RecordEcho";
    private static final int ECHO_TICKS = 160, SAMPLE_STEP = 2, PRECISION = 32;

    private RecordMovement() {}

    static boolean ride(ServerPlayerEntity player, ItemStack stack, RecordAbilities.Performance state) {
        if (state.movement != null || player.hasVehicle() || player.isFallFlying() || RecordAbilities.inverted(player)) return false;
        List<BlockPos> anchors = RecordAbilities.anchors(player, stack);
        var world = player.getWorld();
        int at = -1;
        double best = 12.25;
        for (int i = 0; i < anchors.size(); i++) {
            double distance = Vec3d.ofCenter(anchors.get(i)).squaredDistanceTo(player.getPos());
            if (distance < best) { at = i; best = distance; }
        }
        if (at < 0 || anchors.size() < 2) {
            RecordAbilities.say(player, "copper_ready");
            return false;
        }
        BlockPos first = anchors.get(at);
        Vec3d look = player.getRotationVector();
        int next = at + 1 == anchors.size() ? at - 1 : at + 1;
        if (at > 0 && at + 1 < anchors.size()) {
            Vec3d center = Vec3d.ofCenter(first);
            if (Vec3d.ofCenter(anchors.get(at - 1)).subtract(center).normalize().dotProduct(look)
                    > Vec3d.ofCenter(anchors.get(at + 1)).subtract(center).normalize().dotProduct(look)) next = at - 1;
        }
        BlockPos last = anchors.get(next);
        if (!world.isChunkLoaded(last) || !world.getBlockState(first).isOf(Blocks.LIGHTNING_ROD)
                || !world.getBlockState(last).isOf(Blocks.LIGHTNING_ROD) || !first.isWithinDistance(last, 65)) {
            RecordAbilities.say(player, "copper_broken");
            return false;
        }
        Vec3d from = player.getPos(), to = Vec3d.ofBottomCenter(last.up()).add(0, .04, 0);
        Vec3d direction = to.subtract(from);
        double length = direction.length();
        if (length < 2) return false;
        Box original = player.getBoundingBox();
        int checks = (int) Math.ceil(length * 5) + 8;
        for (int step = 1; step <= checks; step++) {
            Vec3d location = arc(from, to, step / (double) checks);
            if (!world.isChunkLoaded(new BlockPos(location))
                    || !world.isSpaceEmpty(player, original.offset(location.subtract(from)))) {
                RecordAbilities.say(player, "copper_blocked");
                return false;
            }
        }
        int duration = MathHelper.clamp((int) Math.ceil(length / 1.45), 10, 48);
        FxEntity effect = Skills.fx(player, FxEntity.RECORD_COPPER, from.add(0, .56, 0), -1, duration + 12);
        aim(effect, direction);
        state.movement = new Ride(stack, from, to, duration);
        player.playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, .72f, 1.24f);
        return true;
    }

    private static Vec3d arc(Vec3d from, Vec3d to, double f) {
        // Rise above the first rod before crossing its block, and come down onto the last rod.
        Vec3d departure = from.add(0, 1.25, 0);
        Vec3d arrival = to.add(0, .85, 0);
        if (f < .18) return from.lerp(departure, f / .18);
        if (f > .86) return arrival.lerp(to, (f - .86) / .14);
        double progress = (f - .18) / .68;
        return departure.lerp(arrival, progress).add(0, Math.sin(Math.PI * progress) * .65, 0);
    }

    static void aim(FxEntity fx, Vec3d direction) {
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(direction.y, direction.horizontalLength()));
        fx.aim(yaw, pitch, (float) direction.length());
    }

    private static final class Ride implements RecordAbilities.Activity {
        private final ItemStack stack;
        private final Vec3d from, to;
        private final int length;
        private int age;

        Ride(ItemStack stack, Vec3d from, Vec3d to, int length) {
            this.stack = stack;
            this.from = from;
            this.to = to;
            this.length = length;
        }

        @Override public boolean tick(ServerPlayerEntity player) {
            if (!RecordAbilities.holdsReverse(player, stack) || player.hasVehicle()) return false;
            Vec3d target = arc(from, to, ++age / (double) length);
            if (!player.getWorld().isChunkLoaded(new BlockPos(target)) || !player.getWorld().isSpaceEmpty(player,
                    player.getBoundingBox().offset(target.subtract(player.getPos())))) return false;
            player.setVelocity(Vec3d.ZERO);
            player.networkHandler.requestTeleport(target.x, target.y, target.z, player.getYaw(), player.getPitch());
            player.fallDistance = 0;
            return age < length;
        }
    }

    static void echo(ServerPlayerEntity player, ItemStack stack, RecordAbilities.Performance state, boolean edit) {
        if (state.recording instanceof Recording recording) {
            if (!RecordAbilities.holdsReverse(player, stack) || recording.stack != stack) return;
            recording.save(player);
            state.recording = null;
            return;
        }
        NbtCompound memory = stack.getSubNbt(ECHO);
        if (edit || memory == null) {
            state.recording = new Recording(player, stack);
            RecordAbilities.say(player, "echo_record");
            return;
        }
        Vec3d origin = new Vec3d(memory.getDouble("X"), memory.getDouble("Y"), memory.getDouble("Z"));
        int[] steps = memory.getIntArray("Path");
        if (!memory.getString("Dimension").equals(RecordAbilities.dimension(player.getWorld()))
                || player.getPos().squaredDistanceTo(origin) > 400 || steps.length < 8
                || steps.length > (ECHO_TICKS / SAMPLE_STEP + 2) * 4 || steps.length % 4 != 0
                || !player.getWorld().isChunkLoaded(new BlockPos(origin))) {
            RecordAbilities.say(player, "echo_origin");
            return;
        }
        if (state.echo != null) state.echo.end(player);
        FxEntity image = Skills.fx(player, FxEntity.PALACE_ECHO, origin, -1, steps.length + 36);
        state.echo = new Playback(image, origin, steps);
        player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, .75f, 1.16f);
        RecordAbilities.say(player, "echo_play");
    }

    private static final class Recording implements RecordAbilities.Activity {
        private final ItemStack stack;
        private final Vec3d origin;
        private final List<Integer> path = new ArrayList<>();
        private int age;

        Recording(ServerPlayerEntity player, ItemStack stack) {
            this.origin = player.getPos();
            this.stack = stack;
            add(player);
        }

        private void add(ServerPlayerEntity player) {
            Vec3d delta = player.getPos().subtract(origin);
            path.add((int) Math.round(delta.x * PRECISION));
            path.add((int) Math.round(delta.y * PRECISION));
            path.add((int) Math.round(delta.z * PRECISION));
            path.add(Math.round(player.getYaw() * 10));
        }

        @Override public boolean tick(ServerPlayerEntity player) {
            if (!RecordAbilities.holdsReverse(player, stack)) return false;
            if (player.getPos().squaredDistanceTo(origin) > 36 * 36) {
                save(player);
                return false;
            }
            if (++age % SAMPLE_STEP == 0) add(player);
            if (age < ECHO_TICKS) return true;
            save(player);
            return false;
        }

        void save(ServerPlayerEntity player) {
            if (path.size() < 8) { RecordAbilities.say(player, "echo_too_short"); return; }
            NbtCompound memory = new NbtCompound();
            memory.putString("Dimension", RecordAbilities.dimension(player.getWorld()));
            memory.putDouble("X", origin.x);
            memory.putDouble("Y", origin.y);
            memory.putDouble("Z", origin.z);
            memory.putIntArray("Path", path.stream().mapToInt(Integer::intValue).toArray());
            stack.setSubNbt(ECHO, memory);
            player.getInventory().markDirty();
            RecordAbilities.say(player, "echo_saved");
            player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, .7f, 1.3f);
        }
    }

    private static final class Playback implements RecordAbilities.Activity {
        private final FxEntity image;
        private final Vec3d origin;
        private final int[] steps;
        private int age;

        Playback(FxEntity image, Vec3d origin, int[] steps) {
            this.image = image;
            this.origin = origin;
            this.steps = steps;
        }

        @Override public boolean tick(ServerPlayerEntity player) {
            if (image.isRemoved()) return false;
            int k = Math.min(steps.length - 4, age / SAMPLE_STEP * 4), j = Math.min(k + 4, steps.length - 4);
            Vec3d at = point(k).lerp(point(j), age % SAMPLE_STEP / (double) SAMPLE_STEP);
            ServerWorld world = player.getWorld();
            BlockPos foot = new BlockPos(at);
            if (at.squaredDistanceTo(origin) > 36 * 36 || !world.isChunkLoaded(foot)) return false;
            image.setPosition(at.x, at.y, at.z);
            image.aim(steps[k + 3] * .1f, 0, 0);
            for (BlockPos pos : new BlockPos[]{foot, foot.down()}) {
                var state = world.getBlockState(pos);
                if (state.getBlock() instanceof AbstractPressurePlateBlock)
                    state.onEntityCollision(world, pos, image);
            }
            return ++age < steps.length / 4 * SAMPLE_STEP + 24;
        }

        private Vec3d point(int i) {
            return origin.add(steps[i] / (double) PRECISION, steps[i + 1] / (double) PRECISION,
                    steps[i + 2] / (double) PRECISION);
        }

        @Override public void end(ServerPlayerEntity player) { image.discard(); }
    }

    static boolean canopy(ServerPlayerEntity player, ItemStack stack, RecordAbilities.Performance state) {
        if (player.hasVehicle() || player.isFallFlying() || player.isTouchingWater()
                || player.getAbilities().flying || RecordAbilities.inverted(player)) return false;
        if (state.movement instanceof Glide) {
            state.movement.end(player);
            state.movement = null;
            return true;
        }
        if (state.movement instanceof Lift lift && lift.age <= 6) return false;
        if (state.movement != null) state.movement.end(player);
        if (player.isOnGround() || player.getVelocity().y < -.22 && hasFallingAlly(player)) {
            FxEntity leaf = Skills.fx(player, FxEntity.RECORD_EMERALD, player.getPos().add(0, .035, 0), -1, 26);
            leaf.style(0);
            state.movement = new Lift(stack, leaf);
        } else {
            FxEntity leaf = Skills.fx(player, FxEntity.RECORD_EMERALD, player.getPos(), -1, 370);
            leaf.style(1);
            state.movement = new Glide(stack, leaf);
        }
        player.playSound(SoundEvents.BLOCK_AZALEA_LEAVES_PLACE, .79f, 1.17f);
        return true;
    }

    private static boolean hasFallingAlly(ServerPlayerEntity owner) {
        return !owner.getWorld().getPlayers(player -> ally(owner, player)).isEmpty();
    }

    private static boolean ally(ServerPlayerEntity owner, ServerPlayerEntity player) {
        return player != owner && player.isAlive() && !player.isSpectator() && !player.hasVehicle()
                && player.squaredDistanceTo(owner) < 9 && player.getVelocity().y < -.18
                && (owner.getScoreboardTeam() == null || owner.isTeammate(player));
    }

    private static final class Lift implements RecordAbilities.Activity {
        final ItemStack stack;
        final FxEntity leaf;
        int age;

        Lift(ItemStack stack, FxEntity leaf) {
            this.stack = stack;
            this.leaf = leaf;
        }

        @Override public boolean tick(ServerPlayerEntity player) {
            if (!RecordAbilities.holdsReverse(player, stack) || player.hasVehicle()) return false;
            if (++age == 6) {
                Vec3d current = player.getVelocity();
                velocity(player, new Vec3d(current.x, 1.43, current.z));
                for (ServerPlayerEntity friend : player.getWorld().getPlayers(p -> ally(player, p))) {
                    Vec3d motion = friend.getVelocity();
                    velocity(friend, new Vec3d(motion.x, .93, motion.z));
                }
            }
            return age < 8;
        }
    }

    private static final class Glide implements RecordAbilities.Activity {
        final ItemStack stack;
        final FxEntity leaf;
        int age;

        Glide(ItemStack stack, FxEntity leaf) {
            this.stack = stack;
            this.leaf = leaf;
        }

        @Override public boolean tick(ServerPlayerEntity player) {
            if (!RecordAbilities.holdsReverse(player, stack) || player.isOnGround()
                    || player.hasVehicle() || player.isFallFlying() || player.isTouchingWater()
                    || player.getAbilities().flying || ++age > 360) return false;
            leaf.setPosition(player.getX(), player.getY(), player.getZ());
            leaf.aim(player.getYaw(), player.getPitch(), 0);
            if (age % 2 == 0) {
                Vec3d old = player.getVelocity();
                Vec3d facing = Vec3d.fromPolar(0, player.getYaw());
                Vec3d drive = new Vec3d(old.x, 0, old.z).multiply(.68).add(facing.multiply(.14));
                velocity(player, drive.add(0, Math.max(-.112, old.y), 0));
            }
            if (age % 12 == 0)
                for (ServerPlayerEntity friend : player.getWorld().getPlayers(p -> ally(player, p))) {
                    friend.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 45, 0, false, false));
                }
            return true;
        }

        @Override public void end(ServerPlayerEntity player) { leaf.discard(); }
    }

    static boolean reverseGravity(ServerPlayerEntity player, ItemStack stack, RecordAbilities.Performance state) {
        if (state.movement != null || player.hasVehicle() || player.isFallFlying()
                || player.getAbilities().flying || player.isTouchingWater() || player.isInLava()) return false;
        Vec3d at = player.getPos().add(0, player.getHeight() - .02, 0);
        var world = player.getWorld();
        var roof = world.raycast(new RaycastContext(at, at.add(0, 17, 0), RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, player));
        if (roof.getType() == HitResult.Type.MISS) {
            RecordAbilities.say(player, "netherite_roof");
            return false;
        }
        Box landing = player.getBoundingBox().offset(0, roof.getPos().y - at.y - .055, 0);
        if (!world.isSpaceEmpty(player, landing)) {
            RecordAbilities.say(player, "netherite_roof");
            return false;
        }
        ((RecordAbilities.Gravity) player).discman$invert(true);
        player.setOnGround(false);
        Vec3d velocity = player.getVelocity();
        velocity(player, new Vec3d(velocity.x, .4, velocity.z));
        FxEntity effect = Skills.fx(player, FxEntity.RECORD_NETHERITE, player.getPos(), -1, 255);
        state.movement = new UpsideDown(stack, effect);
        player.playSound(SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE, .75f, 1.12f);
        RecordAbilities.say(player, "netherite_active");
        return true;
    }

    private static final class UpsideDown implements RecordAbilities.Activity {
        final ItemStack stack;
        final FxEntity effect;
        int age;

        UpsideDown(ItemStack stack, FxEntity effect) {
            this.stack = stack;
            this.effect = effect;
        }

        @Override public boolean tick(ServerPlayerEntity player) {
            if (!RecordAbilities.holdsReverse(player, stack) || player.hasVehicle() || player.isFallFlying()
                    || player.getAbilities().flying || player.isTouchingWater() || player.isInLava() || ++age > 240) return false;
            player.fallDistance = 0;
            effect.setPosition(player.getX(), player.getY(), player.getZ());
            return true;
        }

        @Override public void end(ServerPlayerEntity player) {
            ((RecordAbilities.Gravity) player).discman$invert(false);
            player.setOnGround(false);
            player.fallDistance = 0;
            effect.discard();
        }
    }

    private static void velocity(ServerPlayerEntity player, Vec3d value) {
        player.setVelocity(value);
        player.fallDistance = 0;
        player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
    }
}
