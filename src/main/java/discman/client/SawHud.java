package discman.client;

import discman.Discman;
import discman.mixin.HandledScreenAccessor;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Util;

/** Music-reactive side equalizer and score overlay. All dimensions are scaled GUI pixels. */
public final class SawHud extends DrawableHelper {
    private static volatile int points, combo, bestCombo, targetTicks;
    private static volatile float multiplier = 1.0f;
    private static boolean registered;

    private SawHud() {}

    public static void register() {
        if (registered) return;
        registered = true;
        HudRenderCallback.EVENT.register(SawHud::render);
    }

    public static void update(int newPoints, int newCombo, int newBest, float newMultiplier, int newTargetTicks) {
        points = Math.max(0, newPoints);
        combo = Math.max(0, newCombo);
        bestCombo = Math.max(0, newBest);
        multiplier = Math.max(1.0f, newMultiplier);
        targetTicks = Math.max(0, newTargetTicks);
    }

    private static void render(MatrixStack matrices, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null
                || !client.player.getMainHandStack().isOf(Discman.ITEM)
                || client.options.hudHidden) return;

        int width = client.getWindow().getScaledWidth();
        int height = client.getWindow().getScaledHeight();
        long now = Util.getMeasuringTimeMs();
        boolean cutting = client.options.attackKey.isPressed();
        float beat = Math.max(DiscPlayer.pulse, cutting ? 0.35f : 0.0f);
        int maxBarWidth = Math.max(1, width / 6);
        int bars = Math.min(24, Math.max(12, height / 28));
        int startY = height / 2 - (bars * 5) / 2;

        // Short horizontal bars, stacked vertically on both sides of the screen.
        for (int i = 0; i < bars; i++) {
            float wave = (float) (0.5 + 0.5 * Math.sin(now * 0.009 + i * 0.82));
            float energy = Math.min(1.0f, 0.14f + beat * 0.58f + wave * (cutting ? 0.25f : 0.10f));
            int barWidth = Math.min(maxBarWidth, Math.max(1, Math.round(maxBarWidth * energy)));
            int y = startY + i * 5;
            int color = 0x78000000 | rainbow((i / (float) bars + now * 0.000035f) % 1.0f);
            fill(matrices, 5, y, 5 + barWidth, y + 2, color);
            fill(matrices, width - 5 - barWidth, y, width - 5, y + 2, color);
            if (i % 4 == 0) {
                int tip = rainbow((i / (float) bars + now * 0.000035f + 0.08f) % 1.0f);
                fill(matrices, 5 + barWidth - 2, y - 1, 5 + barWidth, y + 3, 0xA0000000 | tip);
                fill(matrices, width - 5 - barWidth, y - 1, width - 5 - barWidth + 2, y + 3, 0xA0000000 | tip);
            }
        }

        // Score strip: compact enough not to cover the crosshair or normal status HUD.
        String score = "DISC  " + points + " PTS   x" + String.format(java.util.Locale.ROOT, "%.1f", multiplier);
        String streak = "COMBO  " + combo + "   BEST  " + bestCombo;
        int scoreWidth = Math.max(client.textRenderer.getWidth(score), client.textRenderer.getWidth(streak));
        int left = (width - scoreWidth) / 2 - 8;
        fill(matrices, left, 7, left + scoreWidth + 16, 32, 0x88080C18);
        fill(matrices, left, 7, left + scoreWidth + 16, 8, 0xCC45E6E0);
        client.textRenderer.drawWithShadow(matrices, score, left + 8, 11, 0xFFFFFFFF);
        client.textRenderer.drawWithShadow(matrices, streak, left + 8, 21,
                combo > 0 ? 0xFFFFD66E : 0xFFB6C2D8);

    }

    /** Called at the end of HandledScreen.render so the sheen is drawn above inventory slots. */
    public static void renderInventory(MatrixStack matrices, HandledScreen<?> screen) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !client.player.getMainHandStack().isOf(Discman.ITEM)
                || client.options.hudHidden || client.currentScreen != screen) return;
        HandledScreenAccessor area = (HandledScreenAccessor) screen;
        int x = area.discman$getX(), y = area.discman$getY();
        int w = area.discman$getBackgroundWidth(), h = area.discman$getBackgroundHeight();
        long now = Util.getMeasuringTimeMs();
        int tint = 0x26000000 | rainbow((now * 0.00008f) % 1.0f);
        fill(matrices, x, y, x + w, y + 1, 0xA045E6E0);
        fill(matrices, x, y + h - 1, x + w, y + h, 0xA0D010A8);
        fill(matrices, x, y, x + 1, y + h, 0x7045E6E0);
        fill(matrices, x + w - 1, y, x + w, y + h, 0x70D010A8);
        int sheenX = x + Math.floorMod((int) (now / 8), Math.max(1, w));
        if (sheenX + 3 < x + w - 1) fill(matrices, sheenX, y + 2, sheenX + 3, y + h - 2, tint);
    }

    private static int rainbow(float hue) {
        float h = hue - (float) Math.floor(hue);
        int sector = (int) (h * 6);
        float f = h * 6 - sector;
        float q = 1 - f;
        int r, g, b;
        switch (sector % 6) {
            case 0 -> { r = 255; g = Math.round(f * 255); b = 0; }
            case 1 -> { r = Math.round(q * 255); g = 255; b = 0; }
            case 2 -> { r = 0; g = 255; b = Math.round(f * 255); }
            case 3 -> { r = 0; g = Math.round(q * 255); b = 255; }
            case 4 -> { r = Math.round(f * 255); g = 0; b = 255; }
            default -> { r = 255; g = 0; b = Math.round(q * 255); }
        }
        return r << 16 | g << 8 | b;
    }
}
