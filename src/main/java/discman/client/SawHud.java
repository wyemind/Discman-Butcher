package discman.client;

import discman.Discman;
import discman.mixin.HandledScreenAccessor;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Util;

/** Music-reactive edge equalizers and a graffiti-inspired combo banner. */
public final class SawHud extends DrawableHelper {
    private static volatile int points, combo, bestCombo, targetTicks;
    private static volatile float multiplier = 1.0f;
    private static boolean registered;
    private static final int[] GRAFFITI = {
            0xFFFF4FA3, 0xFF35C8FF, 0xFF9CFF3D, 0xFFFFD83D, 0xFFB36BFF
    };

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

    public static int auraTier() {
        if (points >= 2500) return 4;
        if (points >= 1000) return 3;
        if (points >= 500) return 2;
        if (points >= 100) return 1;
        return 0;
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

        // When the saw is playing a track this is the detected audio transient.
        // Without a track, a gentle 120 BPM pulse keeps the visualizer alive while cutting.
        float fallbackBeat = (float) (0.5 + 0.5 * Math.sin(now * (Math.PI * 2.0 / 500.0)));
        float beat = DiscPlayer.playing() ? DiscPlayer.pulse : cutting ? fallbackBeat : fallbackBeat * 0.32f;
        int maxBarWidth = Math.max(2, width / 6);
        int barHeight = 5, gap = 3;
        int step = barHeight + gap;
        int bars = Math.max(1, (height - 24) / step);

        // Tall edge stacks run almost the full screen height; the individual bars stay horizontal.
        for (int i = 0; i < bars; i++) {
            float waveA = (float) (0.5 + 0.5 * Math.sin(now * 0.014 + i * 0.48));
            float waveB = (float) (0.5 + 0.5 * Math.sin(now * 0.021 - i * 0.23));
            float energy = Math.min(1.0f, 0.10f + beat * 0.62f + waveA * 0.20f + waveB * 0.08f
                    + (cutting ? 0.08f : 0.0f));
            int barWidth = Math.min(maxBarWidth, Math.max(2, Math.round(maxBarWidth * energy)));
            int y = 12 + i * step;
            int rgb = rainbow((i / (float) Math.max(1, bars) + now * 0.000045f) % 1.0f);
            int color = 0x4C000000 | rgb; // semi-transparent colour, not an opaque panel
            fill(matrices, 3, y, 3 + barWidth, y + barHeight, color);
            fill(matrices, width - 3 - barWidth, y, width - 3, y + barHeight, color);
            int highlight = 0x69000000 | rainbow((i / (float) Math.max(1, bars) + now * 0.000045f + 0.1f) % 1.0f);
            fill(matrices, 3, y, Math.min(3 + barWidth, 8), y + 1, highlight);
            fill(matrices, width - 8, y, width - 3, y + 1, highlight);
            if (i % 3 == 0) {
                fill(matrices, 3 + barWidth - 2, y - 1, 3 + barWidth, y + barHeight + 1, 0x58000000 | rgb);
                fill(matrices, width - 3 - barWidth, y - 1, width - 1 - barWidth, y + barHeight + 1, 0x58000000 | rgb);
            }
        }

        renderGraffitiScore(matrices, client, width, now);
    }

    private static void renderGraffitiScore(MatrixStack matrices, MinecraftClient client, int width, long now) {
        int panelWidth = Math.min(220, width - 18);
        int panelHeight = 43;
        int left = (width - panelWidth) / 2;
        int top = 8;
        int theme = Math.floorMod(points / 100 + combo, GRAFFITI.length);
        int primary = GRAFFITI[theme];
        int secondary = GRAFFITI[(theme + 1) % GRAFFITI.length];
        int third = GRAFFITI[(theme + 3) % GRAFFITI.length];

        // Dark spray-paint plate with irregular tags, marker streaks and paint chips.
        fill(matrices, left + 3, top + 3, left + panelWidth - 3, top + panelHeight, 0xC9090B14);
        fill(matrices, left, top + 8, left + 5, top + 28, primary);
        fill(matrices, left + panelWidth - 5, top + 12, left + panelWidth, top + 34, secondary);
        fill(matrices, left + 12, top + 2, left + 55, top + 5, secondary);
        fill(matrices, left + panelWidth - 64, top + panelHeight - 4, left + panelWidth - 10, top + panelHeight - 1, third);
        fill(matrices, left + 7, top + 31, left + 21, top + 35, third);
        fill(matrices, left + 29, top + 37, left + 48, top + 40, primary);
        fill(matrices, left + panelWidth - 28, top + 5, left + panelWidth - 10, top + 8, primary);

        String header = "STREET // KILLSTREAK";
        String comboText = "x" + combo;
        String scoreText = points + " PTS";
        String bestText = "BEST " + bestCombo + "   " + String.format(java.util.Locale.ROOT, "x%.1f", multiplier);

        client.textRenderer.drawWithShadow(matrices, header, left + 12, top + 7, 0xFFF7F2FF);

        // Layered colour offsets act like a thick graffiti outline around the combo tag.
        int comboX = left + 12;
        int comboY = top + 19;
        client.textRenderer.draw(matrices, comboText, comboX - 1, comboY, 0xFF090B14);
        client.textRenderer.draw(matrices, comboText, comboX + 1, comboY, 0xFF090B14);
        client.textRenderer.draw(matrices, comboText, comboX, comboY - 1, 0xFF090B14);
        client.textRenderer.draw(matrices, comboText, comboX, comboY + 1, 0xFF090B14);
        client.textRenderer.drawWithShadow(matrices, comboText, comboX, comboY, primary);

        int scoreX = left + Math.max(88, panelWidth - client.textRenderer.getWidth(scoreText) - 13);
        client.textRenderer.drawWithShadow(matrices, scoreText, scoreX, top + 19, secondary);
        client.textRenderer.drawWithShadow(matrices, bestText, left + 88, top + 32, 0xFFE9E6F2);

        // Small animated spray flecks make the panel feel hand-tagged rather than like a vanilla tooltip.
        int flick = (int) (now / 120L);
        for (int i = 0; i < 7; i++) {
            int x = left + 18 + Math.floorMod(i * 29 + flick * (i % 2 == 0 ? 1 : -1), Math.max(1, panelWidth - 36));
            int y = top + 5 + Math.floorMod(i * 11 + flick, 33);
            int paint = GRAFFITI[(theme + i) % GRAFFITI.length];
            fill(matrices, x, y, x + (i % 3 + 1), y + 2, 0xA0000000 | (paint & 0x00FFFFFF));
        }
    }

    /** Iridescent lighting is restricted to the nine quick-access cells at the bottom of the inventory. */
    public static void renderInventory(MatrixStack matrices, HandledScreen<?> screen) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!(screen instanceof InventoryScreen) || client.player == null
                || !client.player.getMainHandStack().isOf(Discman.ITEM)
                || client.options.hudHidden || client.currentScreen != screen) return;

        HandledScreenAccessor area = (HandledScreenAccessor) screen;
        int x = area.discman$getX() + 7;
        int y = area.discman$getY() + 141;
        long now = Util.getMeasuringTimeMs();
        int sweep = Math.floorMod((int) (now / 8L), 9);
        for (int i = 0; i < 9; i++) {
            int sx = x + i * 18;
            int tint = 0xA0000000 | (GRAFFITI[(i + (int) (now / 350L)) % GRAFFITI.length] & 0x00FFFFFF);
            fill(matrices, sx, y, sx + 18, y + 18, 0x26090B14);
            fill(matrices, sx, y, sx + 18, y + 1, tint);
            fill(matrices, sx, y + 17, sx + 18, y + 18, tint);
            fill(matrices, sx, y, sx + 1, y + 18, tint);
            fill(matrices, sx + 17, y, sx + 18, y + 18, tint);
            if (i == sweep) {
                fill(matrices, sx + 2, y + 2, sx + 16, y + 4, 0xB0FFFFFF);
                fill(matrices, sx + 2, y + 14, sx + 16, y + 16, 0x70FFFFFF);
            }
        }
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
