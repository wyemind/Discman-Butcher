package discman;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

public final class SawCombo {
    public static final Identifier UPDATE = new Identifier("discman", "saw_combo");
    private static final int TIMEOUT = 68;
    private static final int CONTACT_GAP = 28;
    private static final Map<ServerPlayerEntity, Chain> CHAINS = new HashMap<>();

    private SawCombo() {}

    private static final class Chain {
        final World world;
        Entity target;
        int targetSince, lastHit;
        int multiplier = 10;
        long score;

        Chain(World world) { this.world = world; }
    }

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> CHAINS.entrySet().removeIf(entry -> {
            ServerPlayerEntity player = entry.getKey();
            Chain chain = entry.getValue();
            if (player.getServer() != server) return false;
            if (chain.world == player.world && player.isAlive() && player.getMainHandStack().isOf(Discman.ITEM)
                    && server.getTicks() - chain.lastHit < TIMEOUT) return false;
            publish(player, 0, 0, 10);
            return true;
        }));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> CHAINS.remove(handler.player));
    }

    public static void hit(ServerPlayerEntity player, Entity target) {
        int now = player.getServer().getTicks();
        Chain chain = CHAINS.get(player);
        if (chain == null || chain.world != player.world || now - chain.lastHit >= TIMEOUT) {
            chain = new Chain(player.world);
            CHAINS.put(player, chain);
        }
        if (chain.target != target || now - chain.lastHit > CONTACT_GAP) {
            chain.target = target;
            chain.targetSince = now;
        }
        int contact = now - chain.targetSince;
        chain.multiplier = contact >= 400 ? 15 : contact >= 200 ? 12 : 10;
        int gain = (10 + (target.isAlive() ? 0 : 35)) * chain.multiplier / 10;
        chain.lastHit = now;
        chain.score += gain;
        publish(player, chain.score, gain, chain.multiplier);
    }

    private static void publish(ServerPlayerEntity player, long score, int gain, int multiplier) {
        if (ServerPlayNetworking.canSend(player, UPDATE)) {
            var packet = PacketByteBufs.create();
            packet.writeVarInt(player.getId());
            packet.writeVarLong(score);
            packet.writeVarInt(gain);
            packet.writeVarInt(multiplier);
            ServerPlayNetworking.send(player, UPDATE, packet);
        }
        for (ServerPlayerEntity viewer : PlayerLookup.tracking(player)) {
            if (viewer == player || !ServerPlayNetworking.canSend(viewer, UPDATE)) continue;
            var packet = PacketByteBufs.create();
            packet.writeVarInt(player.getId());
            packet.writeVarLong(score);
            packet.writeVarInt(0);
            packet.writeVarInt(10);
            ServerPlayNetworking.send(viewer, UPDATE, packet);
        }
    }

    public static int tier(long score) {
        if (score >= 2000) return 4;
        if (score >= 1000) return 3;
        if (score >= 500) return 2;
        return score >= 100 ? 1 : 0;
    }
}
