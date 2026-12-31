package discman;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.Material;
import net.minecraft.block.StairsBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.RaycastContext;

public final class RecordAbilities {
    public static final Identifier CONTROL = new Identifier("discman", "record_control");
    public static final int FLIP = 0, PLAY = 1, EDIT = 2;
    public static final Block GOLD_STEP = new StairsBlock(Blocks.GOLD_BLOCK.getDefaultState(),
            AbstractBlock.Settings.of(Material.METAL).strength(-1, 1200).nonOpaque().luminance(s -> 10)
                    .sounds(BlockSoundGroup.METAL).dropsNothing()) {};
    private static final String RECORDED = "SideBRecorded", REVERSE = "SideBActive";
    private static final Map<UUID, Performance> PLAYERS = new HashMap<>();

    public interface Gravity {
        boolean discman$isInverted();
        void discman$invert(boolean inverted);
    }

    interface Activity {
        boolean tick(ServerPlayerEntity player);
        default void end(ServerPlayerEntity player) {}
    }

    static final class Performance {
        Activity movement;
        Activity recording;
        Activity echo;
        final long[] ready = new long[Discman.DISCS.length];
        long lastPress = Long.MIN_VALUE;
        ServerWorld world;

        void clear(ServerPlayerEntity player) {
            if (movement != null) movement.end(player);
            if (echo != null) echo.end(player);
            if (recording != null) recording.end(player);
            movement = echo = recording = null;
        }
    }

    private RecordAbilities() {}

    static void register() {
        Registry.register(Registry.BLOCK, new Identifier("discman", "gold_record_step"), GOLD_STEP);
        ServerPlayNetworking.registerGlobalReceiver(CONTROL, (server, player, handler, buffer, sender) -> {
            int command = buffer.readUnsignedByte();
            if (command <= EDIT) server.execute(() -> use(player, command));
        });
        ServerTickEvents.END_WORLD_TICK.register(RecordWorld::tick);
        ServerWorldEvents.UNLOAD.register((server, world) -> RecordWorld.unload(world));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                Performance state = PLAYERS.get(player.getUuid());
                if (state == null) continue;
                if (state.world != player.getWorld() || !player.isAlive() || player.isSpectator()) {
                    state.clear(player);
                    state.world = player.getWorld();
                    continue;
                }
                state.movement = tick(player, state.movement);
                state.recording = tick(player, state.recording);
                state.echo = tick(player, state.echo);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            Performance removed = PLAYERS.remove(handler.player.getUuid());
            if (removed != null) removed.clear(handler.player);
        });
    }

    private static Activity tick(ServerPlayerEntity player, Activity activity) {
        if (activity == null || activity.tick(player)) return activity;
        activity.end(player);
        return null;
    }

    public static boolean inverted(PlayerEntity player) {
        return player instanceof Gravity gravity && gravity.discman$isInverted();
    }

    public static boolean unlocked(ItemStack stack) {
        return stack.hasNbt() && stack.getNbt().getBoolean(RECORDED);
    }

    public static boolean reverse(ItemStack stack) {
        return unlocked(stack) && stack.getNbt().getBoolean(REVERSE);
    }

    static void unlock(ServerPlayerEntity player, int disc) {
        ItemStack stack = player.getMainHandStack();
        if (Discman.discIndex(stack.getItem()) != disc) stack = player.getOffHandStack();
        if (Discman.discIndex(stack.getItem()) != disc || unlocked(stack)) return;
        stack.getOrCreateNbt().putBoolean(RECORDED, true);
        player.getInventory().markDirty();
        say(player, "recorded", title(disc));
    }

    public static TranslatableText title(int disc) {
        return new TranslatableText("discman.record." + Discman.DISCS[disc]);
    }

    public static ItemStack held(PlayerEntity player) {
        ItemStack main = player.getMainHandStack();
        if (Discman.discIndex(main.getItem()) >= 0) return main;
        ItemStack off = player.getOffHandStack();
        return Discman.discIndex(off.getItem()) >= 0 ? off : ItemStack.EMPTY;
    }

    static boolean holdsReverse(ServerPlayerEntity player, ItemStack stack) {
        return held(player) == stack && reverse(stack);
    }

    static void use(ServerPlayerEntity player, int command) {
        if (!player.isAlive() || player.isSpectator() || player.currentScreenHandler != player.playerScreenHandler
                || GoldStatue.active(player)) return;
        ItemStack stack = held(player);
        int disc = Discman.discIndex(stack.getItem());
        if (disc < 0) return;
        if (!unlocked(stack)) { say(player, "locked"); return; }
        Performance play = PLAYERS.computeIfAbsent(player.getUuid(), ignored -> new Performance());
        long now = player.getServer().getTicks();
        if (play.lastPress == now || play.lastPress == now - 1 || play.lastPress == now - 2) return;
        play.lastPress = now;
        if (play.world != player.getWorld()) {
            play.clear(player);
            play.world = player.getWorld();
        }
        if (command == FLIP) {
            boolean newSide = !reverse(stack);
            stack.getOrCreateNbt().putBoolean(REVERSE, newSide);
            player.getInventory().markDirty();
            if (!newSide) play.clear(player);
            player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_HAT, .7f, newSide ? 1.4f : .91f);
            say(player, newSide ? "side_b" : "side_a", title(disc));
            return;
        }
        if (!reverse(stack)) { say(player, "flip_first"); return; }
        if (command == EDIT || disc == Skills.AMETHYST) {
            switch (disc) {
                case Skills.COPPER -> {
                    if (command == EDIT) editAnchors(player, stack, Blocks.LIGHTNING_ROD, 6, 64);
                }
                case Skills2.LAPIS -> {
                    if (command == EDIT) editAnchors(player, stack, Blocks.SEA_LANTERN, 2, 48);
                }
                case Skills.AMETHYST -> RecordMovement.echo(player, stack, play, command == EDIT);
                case Skills2.EMERALD, Skills2.NETHERITE -> {
                    if (play.movement != null) play.movement.end(player);
                    play.movement = null;
                }
                default -> { }
            }
            return;
        }
        if (disc == Skills2.NETHERITE && inverted(player)) {
            if (play.movement != null) play.movement.end(player);
            play.movement = null;
            return;
        }
        if (now < play.ready[disc]) {
            say(player, "cooldown", (play.ready[disc] - now + 19) / 20);
            return;
        }
        boolean used = switch (disc) {
            case Skills.COPPER -> RecordMovement.ride(player, stack, play);
            case Skills.GOLD -> RecordWorld.of(player.getWorld()).stairs(player);
            case Skills2.DIAMOND -> RecordWorld.of(player.getWorld()).seal(player);
            case Skills2.LAPIS -> RecordWorld.of(player.getWorld()).current(player, stack);
            case Skills2.EMERALD -> RecordMovement.canopy(player, stack, play);
            case Skills2.NETHERITE -> RecordMovement.reverseGravity(player, stack, play);
            default -> false;
        };
        if (used) play.ready[disc] = player.getServer().getTicks() + switch (disc) {
            case Skills.COPPER -> 8;
            case Skills.GOLD -> 65;
            case Skills2.DIAMOND -> 160;
            case Skills2.LAPIS -> 10;
            case Skills2.EMERALD -> 8;
            default -> 150;
        };
    }

    static List<BlockPos> anchors(ServerPlayerEntity player, ItemStack stack) {
        NbtCompound route = stack.getSubNbt("RecordAnchors");
        if (route == null || !route.getString("Dimension").equals(dimension(player.getWorld()))) return new ArrayList<>();
        long[] encoded = route.getLongArray("Points");
        List<BlockPos> points = new ArrayList<>();
        for (int i = 0; i < Math.min(encoded.length, 6); i++) points.add(BlockPos.fromLong(encoded[i]));
        return points;
    }

    private static void editAnchors(ServerPlayerEntity player, ItemStack stack, Block block, int max, int range) {
        BlockHitResult hit = ray(player, 11);
        if (hit.getType() == HitResult.Type.MISS) {
            stack.removeSubNbt("RecordAnchors");
            player.getInventory().markDirty();
            say(player, "anchors_clear");
            return;
        }
        var world = player.getWorld();
        BlockPos at = hit.getBlockPos();
        boolean waterAnchor = block == Blocks.SEA_LANTERN;
        if (!world.getBlockState(at).isOf(block) || waterAnchor && !world.getFluidState(at.up()).isIn(net.minecraft.tag.FluidTags.WATER)) {
            say(player, waterAnchor ? "lapis_anchor" : "copper_anchor");
            return;
        }
        List<BlockPos> points = anchors(player, stack);
        if (points.contains(at)) {
            points.remove(at);
        } else {
            if (points.size() == max) {
                say(player, "anchors_full", max);
                return;
            }
            if (!points.isEmpty() && !points.get(points.size() - 1).isWithinDistance(at, range + 1)) {
                say(player, "anchors_far", range);
                return;
            }
            points.add(at);
        }
        NbtCompound route = new NbtCompound();
        route.putString("Dimension", dimension(world));
        route.putLongArray("Points", points.stream().mapToLong(BlockPos::asLong).toArray());
        stack.setSubNbt("RecordAnchors", route);
        player.getInventory().markDirty();
        player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, .64f, 1.3f);
        say(player, "anchors_count", points.size(), max);
    }

    static String dimension(ServerWorld world) { return world.getRegistryKey().getValue().toString(); }

    static BlockHitResult ray(ServerPlayerEntity player, double reach) {
        Vec3d eye = player.getEyePos();
        return player.getWorld().raycast(new RaycastContext(eye, eye.add(player.getRotationVector().multiply(reach)),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
    }

    static void say(ServerPlayerEntity player, String key, Object... args) {
        player.sendMessage(new TranslatableText("message.discman.record." + key, args), true);
    }
}
