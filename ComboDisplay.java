package discman.client;

import discman.SawCombo;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Util;

final class ComboDisplay {
    private static final Map<Integer, Aura> auras = new HashMap<>();
    private static long total, previous, received, burst, burstAt, burstStart, ended;
    private static int multiplier = 10;
    private static ClientWorld world;

    private record Aura(int tier, long until) {}

    private ComboDisplay() {}

    static void update(MinecraftClient client, int player, long score, int gain, int factor) {
        tick(client);
        if (client.player == null || client.world == null) return;
        long now = Util.getMeasuringTimeMs();
        int tier = SawCombo.tier(score);
        if (tier == 0) auras.remove(player);
        else auras.put(player, new Aura(tier, now + 3650));
        if (player != client.player.getId()) return;
        if (score == 0) {
            ended = now;
            return;
        }
        if (ended != 0 || total == 0) {
            total = previous = burst = 0;
            ended = 0;
        }
        previous = shown(now);
        total = score;
        received = now;
        multiplier = factor;
        if (now - burstAt >= 680 || now - burstStart >= 1240) {
            burstStart = now;
            burst = 0;
        }
        burst += gain;
        burstAt = now;
    }

    static void tick(MinecraftClient client) {
        if (world != client.world || client.player == null) {
            world = client.world;
            auras.clear();
            total = previous = received = ended = burst = burstAt = burstStart = 0;
            multiplier = 10;
            return;
        }
        long now = Util.getMeasuringTimeMs();
        auras.values().removeIf(aura -> aura.until < now);
        if (ended != 0 && now - ended > 460) total = 0;
    }

    static long shown(long now) {
        float t = Math.min(1, (now - received) / 270f);
        return previous + Math.round((total - previous) * (1 - (1 - t) * (1 - t)));
    }

    static float alpha(long now) {
        if (total == 0) return 0;
        return ended == 0 ? 1 : Math.max(0, 1 - (now - ended) / 460f);
    }

    static int tier(int player) {
        Aura aura = auras.get(player);
        return aura == null ? 0 : aura.tier;
    }

    static float bounce(long now) { return Math.max(0, 1 - (now - received) / 210f); }
    static int multiplier() { return multiplier; }
    static long burst() { return burst; }
    static float burstAge(long now) { return Math.min(1, (now - burstAt) / 870f); }
}
