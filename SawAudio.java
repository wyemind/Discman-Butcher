package discman;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.LiteralText;
import net.minecraft.util.math.Vec3d;

public final class SawAudio {
    public static final int CONTROL = 3, POSITION = 4, DISC_CHANGED = 5;
    private static final String KEY = "DiscmanEmitter";
    private static final Map<UUID, Track> TRACKS = new HashMap<>();
    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final Map<UUID, ItemEntity> DROPPED = new HashMap<>();

    private record Pending(UUID id, int expires) {}
    private record Source(ServerWorld world, Vec3d position) {}

    private static final class Track {
        final UUID id, operator;
        final int length;
        final Set<UUID> listeners = new HashSet<>();
        final Set<UUID> audibleWorld = new HashSet<>();
        Source source;
        int received;

        Track(UUID id, UUID operator, int length) {
            this.id = id;
            this.operator = operator;
            this.length = length;
        }
    }

    private SawAudio() {}

    public static UUID id(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        return stack.isOf(Discman.ITEM) && nbt != null && nbt.containsUuid(KEY) ? nbt.getUuid(KEY) : null;
    }

    static void control(ServerPlayerEntity player, ItemStack stack) {
        int disc = Discman.inserted(stack);
        if (disc < 0) {
            player.sendMessage(new LiteralText("Нет диска: Shift + ПКМ, чтобы вставить"), true);
            return;
        }
        if (!ServerPlayNetworking.canSend(player, Discman.AUDIO_DOWN)) return;
        UUID id = id(stack);
        if (id == null) {
            id = UUID.randomUUID();
            stack.getOrCreateNbt().putUuid(KEY, id);
        }
        PENDING.put(player.getUuid(), new Pending(id, player.getServer().getTicks() + 200));
        PacketByteBuf packet = packet(CONTROL, id);
        packet.writeVarInt(disc);
        ServerPlayNetworking.send(player, Discman.AUDIO_DOWN, packet);
    }

    static UUID playingSaw(ServerPlayerEntity player) {
        UUID id = id(player.getMainHandStack());
        Track track = id == null ? null : TRACKS.get(id);
        return track != null && track.operator.equals(player.getUuid()) ? id : null;
    }

    static void discChanged(ServerPlayerEntity player, ItemStack saw) {
        UUID id = id(saw);
        Track track = id == null ? null : TRACKS.get(id);
        if (track == null || !track.operator.equals(player.getUuid())) return;
        PacketByteBuf packet = packet(DISC_CHANGED, id);
        packet.writeVarInt(Discman.inserted(saw));
        ServerPlayNetworking.send(player, Discman.AUDIO_DOWN, packet);
    }

    static void register() {
        ServerPlayNetworking.registerGlobalReceiver(Discman.AUDIO_UP, (server, player, handler, buffer, sender) -> {
            int type = buffer.readUnsignedByte();
            if (type != Discman.START && type != Discman.DATA && type != Discman.STOP) return;
            UUID id = buffer.readUuid();
            int length = type == Discman.START ? buffer.readVarInt() : 0;
            byte[] data = type == Discman.DATA ? buffer.readByteArray(Discman.CHUNK) : null;
            server.execute(() -> receive(server, player, id, type, length, data));
        });
        ServerTickEvents.END_SERVER_TICK.register(SawAudio::tick);
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ItemEntity item) {
                UUID id = id(item.getStack());
                if (id != null) DROPPED.put(id, item);
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof ItemEntity item) {
                UUID id = id(item.getStack());
                if (id != null) DROPPED.remove(id, item);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID operator = handler.player.getUuid();
            PENDING.remove(operator);
            TRACKS.values().removeIf(track -> {
                if (!track.operator.equals(operator)) {
                    track.listeners.remove(operator);
                    track.audibleWorld.remove(operator);
                    return false;
                }
                finish(server, track, false);
                return true;
            });
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            TRACKS.clear();
            PENDING.clear();
            DROPPED.clear();
        });
    }

    private static void receive(MinecraftServer server, ServerPlayerEntity player, UUID id, int type, int length, byte[] data) {
        UUID operator = player.getUuid();
        Track track = TRACKS.get(id);
        boolean ownsTrack = track != null && track.operator.equals(operator);
        if (type == Discman.START) {
            Pending pending = PENDING.get(operator);
            boolean allowed = pending != null && pending.id.equals(id) && pending.expires >= server.getTicks();
            if ((!allowed && !ownsTrack) || length < 0 || length > Discman.MAX_BYTES) return;
            PENDING.remove(operator);
            Map<UUID, Source> positions = locate(server, Set.of(id));
            Source position = positions.get(id);
            if (position == null && !ownsTrack) {
                ServerPlayNetworking.send(player, Discman.AUDIO_DOWN, packet(Discman.STOP, id));
                return;
            }
            TRACKS.values().removeIf(old -> {
                if (!old.id.equals(id) && !old.operator.equals(operator)) return false;
                finish(server, old, !old.operator.equals(operator));
                return true;
            });
            Track next = new Track(id, operator, length);
            TRACKS.put(id, next);
            if (position != null && length > 0) {
                for (ServerPlayerEntity peer : position.world.getPlayers()) {
                    if (peer == player || peer.squaredDistanceTo(position.position) > 64 * 64
                            || !ServerPlayNetworking.canSend(peer, Discman.AUDIO_DOWN)) continue;
                    next.listeners.add(peer.getUuid());
                    PacketByteBuf start = packet(Discman.START, id);
                    start.writeVarInt(length);
                    ServerPlayNetworking.send(peer, Discman.AUDIO_DOWN, start);
                }
            }
            move(server, next, position);
        } else if (ownsTrack && type == Discman.DATA && track.received + data.length <= track.length) {
            track.received += data.length;
            for (UUID listener : track.listeners) {
                ServerPlayerEntity peer = server.getPlayerManager().getPlayer(listener);
                if (peer == null) continue;
                PacketByteBuf chunk = packet(Discman.DATA, id);
                chunk.writeByteArray(data);
                ServerPlayNetworking.send(peer, Discman.AUDIO_DOWN, chunk);
            }
        } else if (ownsTrack && type == Discman.STOP) {
            TRACKS.remove(id);
            finish(server, track, false);
        }
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % 3 != 0 || TRACKS.isEmpty()) return;
        Map<UUID, Source> positions = locate(server, TRACKS.keySet());
        TRACKS.forEach((id, track) -> move(server, track, positions.get(id)));
    }

    private static Map<UUID, Source> locate(MinecraftServer server, Set<UUID> ids) {
        Map<UUID, Source> positions = new HashMap<>();
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            Source source = new Source(player.getWorld(), player.getPos().add(0, .9, 0));
            for (int i = 0; i < player.getInventory().size(); i++) {
                UUID id = id(player.getInventory().getStack(i));
                if (id != null && ids.contains(id)) positions.putIfAbsent(id, source);
            }
            UUID cursor = id(player.currentScreenHandler.getCursorStack());
            if (cursor != null && ids.contains(cursor)) positions.putIfAbsent(cursor, source);
        }
        for (UUID id : ids) {
            ItemEntity item = DROPPED.get(id);
            if (item != null && !item.isRemoved())
                positions.putIfAbsent(id, new Source((ServerWorld) item.world, item.getPos().add(0, .18, 0)));
        }
        return positions;
    }

    private static void move(MinecraftServer server, Track track, Source source) {
        boolean changed = !java.util.Objects.equals(track.source, source);
        moveListener(server, track, track.operator, source, changed);
        for (UUID listener : track.listeners) moveListener(server, track, listener, source, changed);
        track.source = source;
    }

    private static void moveListener(MinecraftServer server, Track track, UUID listener, Source source, boolean moved) {
        ServerPlayerEntity player = server.getPlayerManager().getPlayer(listener);
        if (player == null) return;
        boolean present = source != null && player.getWorld() == source.world;
        boolean wasPresent = track.audibleWorld.contains(listener);
        if (present == wasPresent && !(present && moved)) return;
        PacketByteBuf packet = packet(POSITION, track.id);
        packet.writeBoolean(present);
        if (present) {
            packet.writeDouble(source.position.x);
            packet.writeDouble(source.position.y);
            packet.writeDouble(source.position.z);
            track.audibleWorld.add(listener);
        } else track.audibleWorld.remove(listener);
        ServerPlayNetworking.send(player, Discman.AUDIO_DOWN, packet);
    }

    private static void finish(MinecraftServer server, Track track, boolean notifyOperator) {
        for (UUID listener : track.listeners) stopFor(server, listener, track.id);
        if (notifyOperator) stopFor(server, track.operator, track.id);
    }

    private static void stopFor(MinecraftServer server, UUID listener, UUID id) {
        ServerPlayerEntity player = server.getPlayerManager().getPlayer(listener);
        if (player != null) ServerPlayNetworking.send(player, Discman.AUDIO_DOWN, packet(Discman.STOP, id));
    }

    private static PacketByteBuf packet(int type, UUID id) {
        PacketByteBuf packet = PacketByteBufs.create();
        packet.writeByte(type);
        packet.writeUuid(id);
        return packet;
    }
}
