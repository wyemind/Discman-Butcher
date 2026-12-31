package discman;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.advancement.Advancement;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class PalacePanelEntity extends BlockEntity {
    private static final String[] DIRECTIONS = {"north", "east", "south", "west"};
    private static final int[][] TOWERS = {{1, 2, 1}, {2, 3, 0}, {3, 1, 2}};
    private static final int[][] WEIGHTS = {{1, 2, 3}, {3, 0, 3}, {2, 3, 1}};
    private static final int[] WATER_ROUTES = {5, 3, 6}, LAVA_ROUTES = {3, 6, 5}, GROWTH_ROUTES = {0, 2, 1};
    private static final int RECORD_TICKS = 160;

    private BlockPos origin = BlockPos.ORIGIN;
    private int room = -2, node = -1, settings, grown;
    private boolean done, started;
    private UUID recorder;
    private final List<Vec3d> recording = new ArrayList<>();
    private final List<Echo> echoes = new ArrayList<>();
    private int recordTicks, standing;

    private static final class Echo {
        final List<Vec3d> steps;
        final FxEntity image;
        int progress;

        Echo(List<Vec3d> steps, FxEntity image) {
            this.steps = steps;
            this.image = image;
        }
    }

    public PalacePanelEntity(BlockPos pos, BlockState state) { super(PalaceTrials.ENTITY, pos, state); }

    public int theme() { return getCachedState().get(PalaceTrials.THEME); }
    public int room() { return room; }
    public int node() { return node; }
    public BlockPos origin() { return origin; }
    public int settings() { return settings; }
    public boolean activeTrial() { return started && !done && room >= 0 && room < PalaceTrials.CHAMBERS; }
    public boolean done() { return done; }
    public int setting(int channel) { return settings >>> (channel * 2) & 3; }

    public PalacePanelEntity controller() {
        if (node < 0) return this;
        if (world == null || !world.isChunkLoaded(PalaceTrials.master(origin, room))) return null;
        return world.getBlockEntity(PalaceTrials.master(origin, room)) instanceof PalacePanelEntity master
                && master.room == room && master.origin.equals(origin) && master.theme() == theme() && master.node < 0
                ? master : null;
    }

    void use(ServerPlayerEntity player) {
        if (room < -1 || room > PalaceTrials.CHAMBERS) return;
        PalacePanelEntity master = controller();
        if (master == null) return;
        master.interact(player, node);
    }

    private void interact(ServerPlayerEntity player, int action) {
        if (room == -1) {
            if (!holdsDisc(player)) {
                say(player, "needs_disc", Discman.DISC_ITEMS[theme()].getName());
                return;
            }
            if (!done) finish();
            say(player, "entry");
            return;
        }
        if (!previousDone()) {
            say(player, "previous");
            return;
        }
        if (room == PalaceTrials.CHAMBERS) {
            award(player);
            return;
        }
        if (done) {
            say(player, "done");
            return;
        }
        if (!started) {
            started = true;
            sync();
        }
        int theme = theme();
        if (action < 0) {
            if (theme == Skills.AMETHYST) record(player);
            else hint(player);
            return;
        }
        switch (theme) {
            case Skills.COPPER -> {
                if (action >= 3) return;
                set(action, (setting(action) + 1) & 3);
                say(player, "tower", action + 1, direction(setting(action)));
                if (all(TOWERS[room])) finish();
            }
            case Skills.GOLD -> {
                if (action >= 3) return;
                int weight = setting(action);
                int free = 6 - setting(0) - setting(1) - setting(2);
                if (player.isSneaking() && weight > 0) set(action, weight - 1);
                else if (!player.isSneaking() && free > 0 && weight < 3) set(action, weight + 1);
                say(player, "weights", setting(0), setting(1), setting(2), 6 - setting(0) - setting(1) - setting(2));
                if (all(WEIGHTS[room])) {
                    bridge(16, Blocks.CUT_SANDSTONE.getDefaultState(), 7);
                    finish();
                }
            }
            case Skills2.DIAMOND -> {
                if (action >= PalaceCircuit.mirrors(origin, room).size()) return;
                settings ^= 1 << action;
                sync();
                if (PalaceCircuit.trace(origin, room, settings).reachesReceiver()) finish();
            }
            case Skills2.LAPIS -> {
                if (action == 3) {
                    if (settings == WATER_ROUTES[room]) finish();
                    else say(player, "lapis_no_flow");
                    return;
                }
                toggleRoute(action);
                updateWaterLift();
                say(player, settings == WATER_ROUTES[room] ? "lapis_lift" : "lapis_route");
            }
            case Skills2.EMERALD -> {
                if (action == 3) {
                    if (settings == GROWTH_ROUTES[room] + 1 && grown >= 7) finish();
                    else say(player, "emerald_dormant");
                    return;
                }
                if (action >= 3 || settings == action + 1) return;
                settings = action + 1;
                grown = 0;
                sync();
            }
            case Skills2.NETHERITE -> {
                if (action == 3) {
                    if (settings == LAVA_ROUTES[room]) {
                        bridge(16, Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState(), 7);
                        finish();
                    } else say(player, "netherite_cold");
                    return;
                }
                toggleRoute(action);
                updateLava();
                say(player, settings == LAVA_ROUTES[room] ? "netherite_hot" : "netherite_route");
            }
            default -> { }
        }
        if (!done && world != null) world.playSound(null, pos, SoundEvents.BLOCK_COPPER_HIT, SoundCategory.BLOCKS, .63f, 1);
    }

    public boolean correct(int channel) {
        return switch (theme()) {
            case Skills.COPPER -> channel < 3 && setting(channel) == TOWERS[room][channel];
            case Skills.GOLD -> channel < 3 && setting(channel) == WEIGHTS[room][channel];
            case Skills2.LAPIS -> channel < 3 && (settings & 1 << channel) != 0;
            case Skills2.NETHERITE -> channel < 3 && (settings & 1 << channel) != 0;
            case Skills2.EMERALD -> settings == channel + 1;
            default -> false;
        };
    }

    private void hint(ServerPlayerEntity player) {
        switch (theme()) {
            case Skills.COPPER -> say(player, "copper", direction(TOWERS[room][0]), direction(TOWERS[room][1]),
                    direction(TOWERS[room][2]));
            case Skills.GOLD -> say(player, "gold_" + room);
            case Skills2.DIAMOND -> say(player, "diamond");
            case Skills2.LAPIS -> say(player, "lapis_" + room);
            case Skills2.EMERALD -> say(player, "emerald_" + room);
            case Skills2.NETHERITE -> say(player, "netherite_" + room);
            default -> { }
        }
    }

    private static TranslatableText direction(int index) {
        return new TranslatableText("discman.palace.direction." + DIRECTIONS[index]);
    }

    private boolean holdsDisc(ServerPlayerEntity player) {
        return Discman.discIndex(player.getMainHandStack().getItem()) == theme()
                || Discman.discIndex(player.getOffHandStack().getItem()) == theme();
    }

    private boolean previousDone() {
        BlockPos previous = PalaceTrials.master(origin, room - 1);
        return world != null && world.isChunkLoaded(previous)
                && world.getBlockEntity(previous) instanceof PalacePanelEntity panel && panel.done
                && panel.room == room - 1 && panel.node < 0 && panel.origin.equals(origin) && panel.theme() == theme();
    }

    private void award(ServerPlayerEntity player) {
        if (!holdsDisc(player)) {
            say(player, "needs_disc", Discman.DISC_ITEMS[theme()].getName());
            return;
        }
        Advancement advancement = player.getServer().getAdvancementLoader().get(
                PalaceTrials.id("palaces/" + Discman.DISCS[theme()]));
        if (advancement != null) player.getAdvancementTracker().grantCriterion(advancement, "trial");
        say(player, "vault");
        RecordAbilities.unlock(player, theme());
        player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, .8f, .8f);
    }

    private void set(int channel, int value) {
        settings = (settings & ~(3 << (channel * 2))) | value << (channel * 2);
        sync();
    }

    private boolean all(int[] answer) {
        for (int i = 0; i < answer.length; i++) if (setting(i) != answer[i]) return false;
        return true;
    }

    private void toggleRoute(int channel) {
        if (channel < 0 || channel >= 3) return;
        settings ^= 1 << channel;
        sync();
    }

    private void updateWaterLift() {
        boolean flowing = settings == WATER_ROUTES[room];
        int z = PalaceTrials.roomZ(room) + 10;
        for (int y = PalaceTrials.floorY(); y <= PalaceTrials.floorY() + 4; y++) {
            BlockPos bubble = origin.add(18, y, z);
            world.setBlockState(bubble, flowing ? Blocks.BUBBLE_COLUMN.getDefaultState().with(Properties.DRAG, false)
                    : y == PalaceTrials.floorY() ? Blocks.WATER.getDefaultState() : Blocks.AIR.getDefaultState(),
                    Block.NOTIFY_LISTENERS);
        }
    }

    private void updateLava() {
        int z = PalaceTrials.roomZ(room) + 4;
        for (int channel = 0; channel < 3; channel++) {
            BlockState flow = correct(channel) ? Blocks.LAVA.getDefaultState() : Blocks.MAGMA_BLOCK.getDefaultState();
            for (int d = 0; d < 3; d++) world.setBlockState(origin.add(12 + channel * 4, PalaceTrials.FLOOR, z + d),
                    flow, Block.NOTIFY_LISTENERS);
        }
    }

    private void bridge(int x, BlockState block, int length) {
        for (int step = 0; step < length; step++) placeBridgeRow(x, block, step);
    }

    private void placeBridgeRow(int x, BlockState block, int step) {
        for (int width = -1; width <= 1; width++) {
            BlockPos floor = origin.add(x + width, PalaceTrials.FLOOR, PalaceTrials.roomZ(room) + 7 + step);
            if (world.getBlockState(floor).isAir() || world.getBlockState(floor).isOf(Blocks.WATER))
                world.setBlockState(floor, block, Block.NOTIFY_ALL);
        }
    }

    private void finish() {
        done = true;
        clearEchoes();
        sync();
        int z = PalaceTrials.gateZ(room);
        int base = PalaceTrials.floorY();
        for (int x = PalaceTrials.CENTER - 2; x <= PalaceTrials.CENTER + 2; x++) for (int y = base; y <= base + 3; y++) {
            BlockPos gate = origin.add(x, y, z);
            if (world.getBlockState(gate).isOf(PalaceTrials.GATE))
                world.setBlockState(gate, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        }
        world.setBlockState(pos, getCachedState().with(Properties.LIT, true), Block.NOTIFY_ALL);
        world.playSound(null, pos, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.BLOCKS, .9f, 1.21f);
    }

    private void record(ServerPlayerEntity player) {
        if (player.isSneaking()) {
            clearEchoes();
            say(player, "echo_reset");
            return;
        }
        int needed = room == 0 ? 1 : 2;
        if (echoes.size() >= needed) { say(player, "echo_final"); return; }
        if (recorder != null) { say(player, "echo_wait"); return; }
        recorder = player.getUuid();
        recordTicks = standing = 0;
        recording.clear();
        say(player, echoes.isEmpty() ? "echo_left" : "echo_right");
    }

    static void tick(World world, BlockPos pos, BlockState state, PalacePanelEntity panel) {
        if (!(world instanceof ServerWorld server) || panel.node >= 0 || !panel.activeTrial()) return;
        if (panel.theme() == Skills.AMETHYST) panel.tickEcho(server);
        if (panel.theme() == Skills2.EMERALD && panel.settings > 0 && panel.grown < 7 && world.getTime() % 5 == 0) {
            panel.placeBridgeRow(12 + 4 * (panel.settings - 1), Blocks.OAK_WOOD.getDefaultState(), panel.grown++);
            panel.markDirty();
        }
    }

    private void tickEcho(ServerWorld server) {
        int z = PalaceTrials.roomZ(room), y = PalaceTrials.floorY();
        Box hall = new Box(origin.add(7, y, z), origin.add(26, y + 6, z + 15));
        if (recorder != null) {
            ServerPlayerEntity player = server.getServer().getPlayerManager().getPlayer(recorder);
            if (player == null || player.world != server || !player.isAlive() || !hall.contains(player.getPos())
                    || ++recordTicks > RECORD_TICKS) {
                if (player != null) say(player, "echo_timeout");
                recorder = null;
                recording.clear();
            } else {
                if (recordTicks % 2 == 0) recording.add(player.getPos());
                Vec3d plate = Vec3d.ofBottomCenter(origin.add(echoes.isEmpty() ? 12 : 20, y, z + 7));
                standing = player.getPos().squaredDistanceTo(plate) < .75 ? standing + 1 : 0;
                if (standing == 7) {
                    recording.add(player.getPos());
                    FxEntity image = Discman.FX.create(server);
                    if (image != null) {
                        image.set(FxEntity.PALACE_ECHO, player.getId(), -1, 45);
                        Vec3d first = recording.get(0);
                        image.refreshPositionAndAngles(first.x, first.y, first.z, 0, 0);
                        if (server.spawnEntity(image)) echoes.add(new Echo(List.copyOf(recording), image));
                    }
                    recorder = null;
                    recording.clear();
                    say(player, room > 0 && echoes.size() < 2 ? "echo_right" : "echo_final");
                }
            }
        }
        if (echoes.isEmpty()) return;
        if (echoes.stream().anyMatch(echo -> echo.image.isRemoved())) { clearEchoes(); return; }
        boolean placed = echoes.size() == (room == 0 ? 1 : 2);
        for (Echo echo : echoes) {
            if (echo.progress < (echo.steps.size() - 1) * 2) echo.progress++;
            int step = echo.progress / 2;
            Vec3d from = echo.steps.get(step);
            Vec3d next = echo.steps.get(Math.min(step + 1, echo.steps.size() - 1));
            Vec3d at = from.lerp(next, (echo.progress % 2) * .5);
            echo.image.setPosition(at.x, at.y, at.z);
            Vec3d motion = next.subtract(from);
            if (motion.horizontalLengthSquared() > .001)
                echo.image.aim((float) Math.toDegrees(Math.atan2(-motion.x, motion.z)), 0, 0);
            echo.image.life = 45;
            placed &= step == echo.steps.size() - 1;
        }
        if (placed) {
            Vec3d plate = Vec3d.ofBottomCenter(origin.add(16, y, z + 12));
            if (!server.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.getPos().squaredDistanceTo(plate) < .75).isEmpty()) finish();
        }
    }

    private void clearEchoes() {
        recorder = null;
        recording.clear();
        for (Echo echo : echoes) echo.image.discard();
        echoes.clear();
    }

    @Override public void markRemoved() {
        clearEchoes();
        super.markRemoved();
    }

    private static void say(ServerPlayerEntity player, String key, Object... args) {
        player.sendMessage(new TranslatableText("message.discman.palace." + key, args).formatted(Formatting.GOLD), true);
    }

    private void sync() {
        markDirty();
        if (world instanceof ServerWorld server) server.getChunkManager().markForUpdate(pos);
    }

    @Override protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putIntArray("Layout", new int[]{origin.getX() - pos.getX(), origin.getY() - pos.getY(), origin.getZ() - pos.getZ()});
        nbt.putInt("Room", room);
        nbt.putInt("Node", node);
        nbt.putInt("Settings", settings);
        nbt.putInt("Grown", grown);
        nbt.putBoolean("Started", started);
        nbt.putBoolean("Done", done);
    }

    @Override public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        int[] layout = nbt.getIntArray("Layout");
        room = layout.length == 3 ? nbt.getInt("Room") : -2;
        if (layout.length == 3) origin = pos.add(layout[0], layout[1], layout[2]);
        node = nbt.contains("Node") ? nbt.getInt("Node") : -1;
        settings = MathHelper.clamp(nbt.getInt("Settings"), 0, 63);
        grown = MathHelper.clamp(nbt.getInt("Grown"), 0, 7);
        started = nbt.getBoolean("Started");
        done = nbt.getBoolean("Done");
    }

    @Override public NbtCompound toInitialChunkDataNbt() { return createNbt(); }
    @Override public BlockEntityUpdateS2CPacket toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
