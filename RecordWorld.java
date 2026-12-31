package discman;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.tag.FluidTags;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.PersistentState;

public final class RecordWorld extends PersistentState {
    private static final String ID = "discman_records";
    public static final double SEAL_RADIUS = 4;
    private static final int SEAL_TICKS = 100;
    private static final Map<ServerWorld, RecordWorld> SEALED = new WeakHashMap<>();
    private final List<Stairs> stairs = new ArrayList<>();
    private final List<Current> currents = new ArrayList<>();
    private final List<FxEntity> fields = new ArrayList<>();
    private final ServerWorld world;

    private static final class Stairs {
        final UUID owner;
        final List<BlockPos> blocks;
        final Direction direction;
        final long created, expiry;
        int laid;
        long lastUse;
        boolean folding;

        Stairs(UUID owner, List<BlockPos> blocks, Direction direction, long created, long expiry) {
            this.owner = owner;
            this.blocks = blocks;
            this.direction = direction;
            this.created = created;
            this.expiry = expiry;
        }
    }

    private static final class Current {
        final UUID owner;
        final BlockPos first, last;
        FxEntity effect;

        Current(UUID owner, BlockPos first, BlockPos last) {
            this.owner = owner;
            this.first = first;
            this.last = last;
        }
    }

    private RecordWorld(ServerWorld world) { this.world = world; }

    static RecordWorld of(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(nbt -> read(world, nbt), () -> new RecordWorld(world), ID);
    }

    static void tick(ServerWorld world) { of(world).step(); }
    static void unload(ServerWorld world) { SEALED.remove(world); }

    public static boolean canFreeze(Entity entity) {
        return !entity.isRemoved() && !(entity instanceof PlayerEntity) && !(entity instanceof FxEntity)
                && (entity instanceof ProjectileEntity || entity instanceof FallingBlockEntity
                || entity instanceof AbstractMinecartEntity || entity instanceof BoatEntity || entity instanceof TntEntity
                || entity instanceof LivingEntity || entity instanceof ItemEntity);
    }

    public static boolean frozen(ServerWorld world, Entity entity) {
        RecordWorld state = SEALED.get(world);
        if (state == null || !canFreeze(entity)) return false;
        for (FxEntity field : state.fields) {
            if (!field.isRemoved() && insideSeal(field, entity)) return true;
        }
        return false;
    }

    public static boolean insideSeal(FxEntity field, Entity entity) {
        return field.getPos().squaredDistanceTo(entity.getBoundingBox().getCenter()) <= SEAL_RADIUS * SEAL_RADIUS;
    }

    boolean seal(ServerPlayerEntity player) {
        var hit = RecordAbilities.ray(player, 16);
        Vec3d center = hit.getType() == HitResult.Type.MISS
                ? player.getEyePos().add(player.getRotationVector().multiply(7))
                : hit.getPos().add(hit.getSide().getOffsetX() * .28, hit.getSide().getOffsetY() * .28,
                hit.getSide().getOffsetZ() * .28);
        if (!world.isChunkLoaded(new BlockPos(center))) return false;
        FxEntity field = Skills.fx(player, FxEntity.RECORD_DIAMOND, center, -1, SEAL_TICKS);
        fields.add(field);
        SEALED.put(world, this);
        player.playSound(SoundEvents.BLOCK_GLASS_PLACE, .9f, .62f);
        RecordAbilities.say(player, "diamond_active");
        return true;
    }

    boolean stairs(ServerPlayerEntity player) {
        if (stairs.stream().anyMatch(bridge -> bridge.owner.equals(player.getUuid()))) {
            RecordAbilities.say(player, "gold_wait");
            return false;
        }
        var hit = RecordAbilities.ray(player, 13);
        if (hit.getType() == HitResult.Type.MISS) { RecordAbilities.say(player, "gold_aim"); return false; }
        Direction out = hit.getSide().getAxis().isHorizontal() ? hit.getSide() : player.getHorizontalFacing().getOpposite();
        Direction width = out.rotateYClockwise();
        BlockPos top = hit.getBlockPos().offset(out);
        List<BlockPos> route = new ArrayList<>();
        long now = world.getTime();
        for (int step = 0; step < 7; step++) {
            BlockPos stair = top.offset(out, step).down(step);
            if (!clearForStair(stair) || !clearForStair(stair.up()) || !clearForStair(stair.up(2))) break;
            route.add(stair);
        }
        if (route.size() < 2) { RecordAbilities.say(player, "gold_space"); return false; }
        java.util.Collections.reverse(route);
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos step : route) {
            blocks.add(step);
            BlockPos side = step.offset(width);
            if (clearForStair(side) && clearForStair(side.up()) && clearForStair(side.up(2))) blocks.add(side);
        }
        stairs.add(new Stairs(player.getUuid(), blocks, out.getOpposite(), now, now + 760));
        markDirty();
        Vec3d from = Vec3d.ofCenter(route.get(0));
        FxEntity effect = Skills.fx(player, FxEntity.RECORD_GOLD, from, -1, 28);
        RecordMovement.aim(effect, Vec3d.ofCenter(top).subtract(from));
        player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_PLACE, .78f, .71f);
        RecordAbilities.say(player, "gold_active");
        return true;
    }

    private boolean clear(BlockPos pos) {
        return world.isInBuildLimit(pos) && world.getWorldBorder().contains(pos)
                && world.isChunkLoaded(pos) && world.isAir(pos);
    }

    private boolean clearForStair(BlockPos pos) {
        return clear(pos) && stairs.stream().noneMatch(bridge -> bridge.blocks.contains(pos));
    }

    boolean current(ServerPlayerEntity player, ItemStack stack) {
        List<BlockPos> anchors = RecordAbilities.anchors(player, stack);
        if (anchors.size() != 2) { RecordAbilities.say(player, "lapis_pair"); return false; }
        BlockPos first = anchors.get(0), last = anchors.get(1);
        for (Iterator<Current> it = currents.iterator(); it.hasNext();) {
            Current flow = it.next();
            if (!(flow.first.equals(first) && flow.last.equals(last) || flow.first.equals(last) && flow.last.equals(first))) continue;
            if (!flow.owner.equals(player.getUuid())) { RecordAbilities.say(player, "lapis_occupied"); return false; }
            removeEffect(flow);
            it.remove();
            markDirty();
            RecordAbilities.say(player, "lapis_off");
            return true;
        }
        if (!validAnchor(first) || !validAnchor(last) || !first.isWithinDistance(last, 49) || first.getSquaredDistance(last) < 9) {
            RecordAbilities.say(player, "lapis_pair");
            return false;
        }
        Vec3d from = waterCenter(first), to = waterCenter(last);
        int checks = (int) Math.ceil(from.distanceTo(to) * 2);
        for (int step = 0; step <= checks; step++) {
            BlockPos at = new BlockPos(from.lerp(to, step / (double) checks));
            if (!world.isChunkLoaded(at) || !wet(at)) {
                RecordAbilities.say(player, "lapis_channel");
                return false;
            }
        }
        if (currents.size() >= 128 || currents.stream().filter(c -> c.owner.equals(player.getUuid())).count() >= 4) {
            RecordAbilities.say(player, "lapis_limit");
            return false;
        }
        currents.add(new Current(player.getUuid(), first, last));
        markDirty();
        RecordAbilities.say(player, "lapis_on");
        player.playSound(SoundEvents.BLOCK_CONDUIT_ACTIVATE, .75f, 1.15f);
        return true;
    }

    private boolean wet(BlockPos pos) { return world.getFluidState(pos).isIn(FluidTags.WATER); }

    private boolean validAnchor(BlockPos pos) {
        return world.isChunkLoaded(pos) && world.getBlockState(pos).isOf(Blocks.SEA_LANTERN) && wet(pos.up());
    }

    private static Vec3d waterCenter(BlockPos pos) { return Vec3d.ofCenter(pos.up()).add(0, -.26, 0); }

    private void step() {
        fields.removeIf(Entity::isRemoved);
        if (fields.isEmpty()) SEALED.remove(world);
        long now = world.getTime();
        if (now % 2 == 0) animateStairs(now);
        if (now % 3 == 0) tickCurrents();
    }

    private void animateStairs(long now) {
        for (Iterator<Stairs> iterator = stairs.iterator(); iterator.hasNext();) {
            Stairs bridge = iterator.next();
            if (!bridge.folding && bridge.laid < bridge.blocks.size() && now - bridge.created < 80) {
                for (int i = 0; i < 2 && bridge.laid < bridge.blocks.size(); i++) {
                    BlockPos place = bridge.blocks.get(bridge.laid);
                    if (!world.isChunkLoaded(place)) break;
                    bridge.laid++;
                    if (clear(place)) world.setBlockState(place, RecordAbilities.GOLD_STEP.getDefaultState()
                            .with(Properties.HORIZONTAL_FACING, bridge.direction), Block.NOTIFY_ALL);
                    markDirty();
                }
            }
            boolean occupied = visitors(bridge);
            if (!bridge.folding && occupied) {
                bridge.lastUse = now;
            } else if (!bridge.folding && (now > bridge.expiry || bridge.lastUse > 0 && now - bridge.lastUse > 56)) {
                bridge.folding = true;
                markDirty();
            }
            if (!bridge.folding || occupied) continue;
            for (int i = 0; i < 2 && !bridge.blocks.isEmpty(); i++) {
                BlockPos pop = bridge.blocks.get(0);
                if (!world.isChunkLoaded(pop)) break;
                bridge.blocks.remove(0);
                if (world.getBlockState(pop).isOf(RecordAbilities.GOLD_STEP))
                    world.setBlockState(pop, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                markDirty();
            }
            if (bridge.blocks.isEmpty()) iterator.remove();
        }
    }

    private boolean visitors(Stairs bridge) {
        if (bridge.laid == 0) return false;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isSpectator() || !player.isAlive()) continue;
            for (BlockPos pos : bridge.blocks) {
                if (player.getBoundingBox().intersects(new Box(pos).offset(0, .65, 0))
                        && world.isChunkLoaded(pos) && world.getBlockState(pos).isOf(RecordAbilities.GOLD_STEP)) return true;
            }
        }
        return false;
    }

    private void tickCurrents() {
        for (Iterator<Current> iterator = currents.iterator(); iterator.hasNext();) {
            Current flow = iterator.next();
            if (!world.isChunkLoaded(flow.first) || !world.isChunkLoaded(flow.last)) {
                removeEffect(flow);
                continue;
            }
            if (!validAnchor(flow.first) || !validAnchor(flow.last)) {
                removeEffect(flow);
                iterator.remove();
                markDirty();
                continue;
            }
            Vec3d from = waterCenter(flow.first), to = waterCenter(flow.last);
            Vec3d line = to.subtract(from);
            Vec3d direction = line.normalize();
            if (flow.effect == null || flow.effect.isRemoved()) {
                FxEntity effect = Discman.FX.create(world);
                if (effect == null) continue;
                effect.set(FxEntity.RECORD_LAPIS, -1, -1, 45);
                effect.setPosition(from.x, from.y, from.z);
                RecordMovement.aim(effect, line);
                if (world.spawnEntity(effect)) flow.effect = effect;
            }
            if (flow.effect != null) flow.effect.life = 45;
            Box area = new Box(from, to).expand(2.35);
            for (Entity entity : world.getOtherEntities(null, area,
                    e -> e.isAlive() && (e instanceof BoatEntity || e instanceof ServerPlayerEntity
                            && !e.isSpectator() && !e.hasVehicle()) && !frozen(world, e))) {
                Vec3d position = entity.getPos();
                if (!entity.isTouchingWater() && !wet(entity.getBlockPos()) && !wet(entity.getBlockPos().down())) continue;
                double along = position.subtract(from).dotProduct(direction);
                if (along < -.35 || along > line.length() + .6
                        || position.squaredDistanceTo(from.add(direction.multiply(along))) > 5.3) continue;
                Vec3d velocity = entity.getVelocity();
                double boost = Math.min(.13, Math.max(0, .58 - velocity.dotProduct(direction)));
                if (boost < .005) continue;
                entity.setVelocity(velocity.add(direction.multiply(boost)));
                entity.velocityDirty = true;
                ServerPlayerEntity passenger = entity instanceof ServerPlayerEntity swimmer ? swimmer
                        : entity.getPrimaryPassenger() instanceof ServerPlayerEntity rider ? rider : null;
                if (passenger != null) passenger.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(entity));
            }
        }
    }

    private static void removeEffect(Current flow) {
        if (flow.effect != null) flow.effect.discard();
        flow.effect = null;
    }

    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList bridges = new NbtList();
        for (Stairs bridge : stairs) {
            NbtCompound value = new NbtCompound();
            value.putUuid("Owner", bridge.owner);
            value.putLongArray("Blocks", bridge.blocks.stream().mapToLong(BlockPos::asLong).toArray());
            value.putString("Facing", bridge.direction.getName());
            value.putLong("Created", bridge.created);
            value.putLong("Expiry", bridge.expiry);
            value.putLong("LastUse", bridge.lastUse);
            value.putInt("Laid", bridge.laid);
            value.putBoolean("Folding", bridge.folding);
            bridges.add(value);
        }
        nbt.put("Stairs", bridges);
        NbtList routes = new NbtList();
        for (Current flow : currents) {
            NbtCompound value = new NbtCompound();
            value.putUuid("Owner", flow.owner);
            value.putLong("First", flow.first.asLong());
            value.putLong("Last", flow.last.asLong());
            routes.add(value);
        }
        nbt.put("Currents", routes);
        return nbt;
    }

    private static RecordWorld read(ServerWorld world, NbtCompound nbt) {
        RecordWorld state = new RecordWorld(world);
        for (var entry : nbt.getList("Stairs", NbtElement.COMPOUND_TYPE)) {
            NbtCompound value = (NbtCompound) entry;
            if (!value.containsUuid("Owner")) continue;
            Direction facing = Direction.byName(value.getString("Facing"));
            if (facing == null || !facing.getAxis().isHorizontal()) continue;
            List<BlockPos> blocks = new ArrayList<>();
            for (long block : value.getLongArray("Blocks")) blocks.add(BlockPos.fromLong(block));
            if (blocks.isEmpty() || blocks.size() > 14) continue;
            Stairs bridge = new Stairs(value.getUuid("Owner"), blocks, facing, value.getLong("Created"), value.getLong("Expiry"));
            bridge.laid = Math.max(0, Math.min(blocks.size(), value.getInt("Laid")));
            bridge.lastUse = value.getLong("LastUse");
            bridge.folding = value.getBoolean("Folding");
            state.stairs.add(bridge);
        }
        for (var entry : nbt.getList("Currents", NbtElement.COMPOUND_TYPE)) {
            NbtCompound value = (NbtCompound) entry;
            if (value.containsUuid("Owner"))
                state.currents.add(new Current(value.getUuid("Owner"), BlockPos.fromLong(value.getLong("First")),
                        BlockPos.fromLong(value.getLong("Last"))));
        }
        return state;
    }
}
