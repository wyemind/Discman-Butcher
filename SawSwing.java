package discman.client;

import discman.Discman;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Util;

/** One beat drives the same readable weapon swing in first and third person. */
public final class SawSwing {
    private static int lastBeatSerial = -1;
    private static int lastFallbackSwingTick = -20;
    private static long startedAt;
    private static int style = -1;

    private SawSwing() {}

    /** Returns true exactly once when a beat should also trigger the third-person hand swing. */
    public static boolean tick(MinecraftClient client) {
        if (client.player == null || client.currentScreen != null
                || !client.player.getMainHandStack().isOf(Discman.ITEM)
                || !client.options.attackKey.isPressed()) return false;

        boolean trigger = false;
        if (DiscPlayer.playing()) {
            if (DiscPlayer.beatSerial != lastBeatSerial) {
                lastBeatSerial = DiscPlayer.beatSerial;
                trigger = true;
            }
        } else if (client.player.age - lastFallbackSwingTick >= 10) {
            lastFallbackSwingTick = client.player.age;
            trigger = true;
        }

        if (trigger) {
            style = (style + 1) % 3;
            startedAt = Util.getMeasuringTimeMs();
        }
        return trigger;
    }

    public static float phase() {
        if (startedAt == 0L) return 1.0f;
        return Math.min(1.0f, Math.max(0.0f, (Util.getMeasuringTimeMs() - startedAt) / 360.0f));
    }

    public static float amount() {
        float p = phase();
        return p >= 1.0f ? 0.0f : (float) Math.sin(p * Math.PI);
    }

    public static int style() {
        return Math.max(0, style);
    }
}