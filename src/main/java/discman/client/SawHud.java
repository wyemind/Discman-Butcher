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
import net.minecraft.util.math.MathHelper;

/** Combo graffiti, beat-reactive quickbar and edge equalizer. No image texture or panel widget. */
public final class SawHud extends DrawableHelper {
    private static volatile int points, combo, bestCombo, targetTicks;
    private static volatile int recentGain;
    private static volatile long gainAt, comboPopAt, lastPacketAt;
    private static volatile float multiplier = 1.0f;
    private static boolean registered;
    private static final int[] PAINT = {0xFFFF3F9B, 0xFF31C8FF, 0xFF9DFF3F, 0xFFFFD64A, 0xFFB05AFF};

    private SawHud() {}

    public static void register() {
        if (registered) return;
        registered = true;
        HudRenderCallback.EVENT.register(SawHud::render);
    }

    public static void update(int newPoints, int newCombo, int newBest, float newMultiplier, int newTargetTicks) {
        long now = Util.getMeasuringTimeMs();
        int gain = Math.max(0, newPoints - points);
        if (gain > 0) {
            // Keep the popup tied to the latest score event; never turn it into a second lifetime total.
            recentGain = gain;
            gainAt = now;
        }
        lastPacketAt = now;
        if (newCombo != combo) comboPopAt = now;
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
        float pulse = beatPulse(now);

        renderEdgeEqualizer(matrices, width, height, now, pulse, cutting);
        ComboAura.renderEdge(matrices, width, height, auraTier());
        renderQuickbar(matrices, width, height, now, pulse);
        renderGraffitiCombo(matrices, client, width, now);
    }

    private static float beatPulse(long now) {
        if (DiscPlayer.playing()) return MathHelper.clamp(DiscPlayer.pulse, 0.0f, 1.0f);
        return (float) (0.5 + 0.5 * Math.sin(now * (Math.PI * 2.0 / 500.0)));
    }

    private static void renderEdgeEqualizer(MatrixStack matrices, int width, int height, long now,
                                            float pulse, boolean cutting) {
        int maxBarWidth = Math.max(2, width / 6);
        int step = 8, bars = Math.max(1, (height - 24) / step);
        for (int i = 0; i < bars; i++) {
            float wave = (float) (0.5 + 0.5 * Math.sin(now * 0.014 + i * 0.48));
            float energy = Math.min(1.0f, 0.04f + pulse * 0.90f + wave * 0.10f + (cutting ? 0.06f : 0.0f));
            int barWidth = Math.min(maxBarWidth, Math.max(2, Math.round(maxBarWidth * energy)));
            int y = 12 + i * step;
            float hue = DiscPlayer.playing() ? DiscPlayer.hue + i * 0.003f
                    : i / (float) Math.max(1, bars) + now * 0.000045f;
            int rgb = hsv(hue, 0.90f, 0.96f);
            int color = 0x6A000000 | rgb;
            fill(matrices, 3, y, 3 + barWidth, y + 5, color);
            fill(matrices, width - 3 - barWidth, y, width - 3, y + 5, color);
            int shine = 0xA0000000 | hsv(hue + 0.035f, 0.35f, 1.0f);
            fill(matrices, 3, y, Math.min(3 + barWidth, 10), y + 1, shine);
            fill(matrices, width - 10, y, width - 3, y + 1, shine);
        }
    }

    /** Only the nine real hotbar cells get a beat flash. */
    private static void renderQuickbar(MatrixStack matrices, int width, int height, long now, float pulse) {
        int left = (width - 182) / 2;
        int top = height - 22;
        int beatSlot = DiscPlayer.playing() ? Math.floorMod(DiscPlayer.beatSerial, 9)
                : Math.floorMod((int) (now / 500L), 9);
        float hue = DiscPlayer.playing() ? DiscPlayer.hue : now * 0.00013f;
        for (int i = 0; i < 9; i++) {
            int x = left + 1 + i * 20, y = top + 1;
            int rgb = hsv(hue + i * 0.045f + pulse * 0.035f, 0.95f, 0.72f + pulse * 0.28f);
            int alpha = 68 + Math.round(pulse * 135.0f);
            int tint = (alpha << 24) | rgb;
            fill(matrices, x, y, x + 18, y + 2, tint);
            fill(matrices, x, y + 17, x + 18, y + 19, tint);
            fill(matrices, x, y + 2, x + 2, y + 17, tint);
            fill(matrices, x + 16, y + 2, x + 18, y + 17, tint);
            if (i == beatSlot) {
                int flash = (Math.min(235, alpha + 42) << 24) | 0xFFFFFF;
                fill(matrices, x + 3, y + 3, x + 15, y + 5, flash);
                fill(matrices, x + 3, y + 14, x + 15, y + 16, flash);
            }
        }
    }

    /** Large hand-painted tag: no vanilla menu plate and no stretched/mis-sized PNG. */
    private static void renderGraffitiCombo(MatrixStack matrices, MinecraftClient client, int width, long now) {
        int left = width / 2 - 112;
        int top = 9;
        long age = now - comboPopAt;
        float pop = age >= 190L ? 1.0f : 1.0f + 0.18f * (1.0f - Math.max(0L, age) / 190.0f);

        // Paint splashes and an aggressive underline frame the lettering without a panel.
        fill(matrices, left - 5, top + 10, left + 4, top + 23, 0xAAFF3F9B);
        fill(matrices, left + 72, top + 2, left + 93, top + 7, 0xAA31C8FF);
        fill(matrices, left + 83, top + 27, left + 111, top + 31, 0xAA9DFF3F);
        fill(matrices, left + 14, top + 32, left + 100, top + 35, 0xBBFFD64A);
        fill(matrices, left + 18, top + 36, left + 24, top + 42, 0xAAFF3F9B);
        fill(matrices, left + 91, top + 34, left + 95, top + 41, 0xAA31C8FF);

        String word = "COMBO";
        int pen = left;
        for (int i = 0; i < word.length(); i++) {
            String glyph = word.substring(i, i + 1);
            int color = PAINT[i % PAINT.length];
            matrices.push();
            matrices.translate(pen, top + (i % 2 == 0 ? 2 : 0), 0);
            matrices.scale(2.55f * pop, 2.55f * pop, 1.0f);
            client.textRenderer.draw(matrices, glyph, -2, 1, 0xFF080B18);
            client.textRenderer.draw(matrices, glyph, 2, -1, 0xFF080B18);
            client.textRenderer.draw(matrices, glyph, 0, 0, 0xFFFFFFFF);
            client.textRenderer.drawWithShadow(matrices, glyph, 0, 0, color);
            matrices.pop();
            pen += Math.round((client.textRenderer.getWidth(glyph) + 2) * 2.55f);
        }

        int countX = Math.max(pen + 7, width / 2 + 19);
        int visibleCombo = now - lastPacketAt < 1800L ? combo : 0;
        String count = Integer.toString(visibleCombo);
        matrices.push();
        matrices.translate(countX, top + 1, 0);
        matrices.scale(2.45f * pop, 2.45f * pop, 1.0f);
        client.textRenderer.draw(matrices, count, -2, 1, 0xFF07111D);
        client.textRenderer.draw(matrices, count, 2, -1, 0xFF07111D);
        client.textRenderer.draw(matrices, count, 0, 0, 0xFFFFFFFF);
        client.textRenderer.drawWithShadow(matrices, count, 0, 0,
                hsv(DiscPlayer.playing() ? DiscPlayer.hue + 0.08f : 0.53f, 0.76f, 1.0f));
        matrices.pop();

        String multiplierText = multiplier > 1.01f
                ? String.format(java.util.Locale.ROOT, "x%.1f", multiplier) : "";
        int countWidth = Math.round(client.textRenderer.getWidth(count) * 2.45f);
        if (!multiplierText.isEmpty()) {
            client.textRenderer.drawWithShadow(matrices, multiplierText, countX + countWidth + 5,
                    top + 11, 0xFFFFD64A);
        }

        // Persistent total is separate from the short-lived per-hit +points popup.
        String total = "SCORE " + points;
        client.textRenderer.drawWithShadow(matrices, total, left, top + 46, 0xFFE7F3FF);

        long gainAge = now - gainAt;
        if (recentGain > 0 && gainAge < 720L) {
            float fade = Math.max(0.0f, 1.0f - gainAge / 720.0f);
            float rise = Math.min(10.0f, gainAge / 42.0f);
            String gain = "+" + recentGain;
            matrices.push();
            matrices.translate(countX + 1, top + 31 - rise, 0);
            matrices.scale(1.45f, 1.45f, 1.0f);
            int alpha = MathHelper.clamp(Math.round(255.0f * fade), 0, 255);
            int dark = (alpha << 24) | 0x00101620;
            int green = (alpha << 24) | 0x009DFF3F;
            client.textRenderer.draw(matrices, gain, -1, 1, dark);
            client.textRenderer.drawWithShadow(matrices, gain, 0, 0, green);
            matrices.pop();
        }
    }

    /** Inventory hotbar row only; armor and crafting slots are deliberately excluded. */
    public static void renderInventory(MatrixStack matrices, HandledScreen<?> screen) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!(screen instanceof InventoryScreen) || client.player == null
                || !client.player.getMainHandStack().isOf(Discman.ITEM)
                || client.options.hudHidden || client.currentScreen != screen) return;

        HandledScreenAccessor area = (HandledScreenAccessor) screen;
        int x = area.discman$getX() + 7;
        int y = area.discman$getY() + 141;
        long now = Util.getMeasuringTimeMs();
        float pulse = beatPulse(now);
        int sweep = DiscPlayer.playing() ? Math.floorMod(DiscPlayer.beatSerial, 9)
                : Math.floorMod((int) (now / 500L), 9);
        float baseHue = DiscPlayer.playing() ? DiscPlayer.hue : now * 0.00013f;
        for (int i = 0; i < 9; i++) {
            int sx = x + i * 18;
            int rgb = hsv(baseHue + i * 0.045f + pulse * 0.035f, 0.92f, 0.72f + pulse * 0.28f);
            int alpha = 82 + Math.round(pulse * 130.0f);
            int tint = (alpha << 24) | rgb;
            fill(matrices, sx, y, sx + 18, y + 2, tint);
            fill(matrices, sx, y + 16, sx + 18, y + 18, tint);
            fill(matrices, sx, y + 2, sx + 2, y + 16, tint);
            fill(matrices, sx + 16, y + 2, sx + 18, y + 16, tint);
            if (i == sweep) fill(matrices, sx + 3, y + 3, sx + 15, y + 5,
                    (Math.min(235, alpha + 40) << 24) | 0xFFFFFF);
        }
    }

    private static int hsv(float hue, float saturation, float value) {
        return MathHelper.hsvToRgb((hue - MathHelper.floor(hue)) * 0.9999f, saturation, value);
    }
}
