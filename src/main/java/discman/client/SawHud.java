package discman.client;

import discman.Discman;
import discman.mixin.HandledScreenAccessor;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

/** Музыкальный эквалайзер по краям, граффити-логотип и светящийся quickbar. */
public final class SawHud extends DrawableHelper {
    private static volatile int points, combo, bestCombo, targetTicks;
    private static volatile float multiplier = 1.0f;
    private static long scorePopAt, comboPopAt;
    private static boolean registered;

    private static final Identifier COMBO_TAG = new Identifier("discman", "textures/gui/combo_tag.png");

    private SawHud() {}

    public static void register() {
        if (registered) return;
        registered = true;
        HudRenderCallback.EVENT.register(SawHud::render);
    }

    public static void update(int newPoints, int newCombo, int newBest, float newMultiplier, int newTargetTicks) {
        long now = Util.getMeasuringTimeMs();
        if (newPoints > points) scorePopAt = now;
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
        renderGraffitiScore(matrices, client, width, now);
    }

    private static float beatPulse(long now) {
        if (DiscPlayer.playing()) return MathHelper.clamp(DiscPlayer.pulse, 0.0f, 1.0f);
        return (float) (0.5 + 0.5 * Math.sin(now * (Math.PI * 2.0 / 500.0)));
    }

    private static void renderEdgeEqualizer(MatrixStack matrices, int width, int height, long now,
                                            float pulse, boolean cutting) {
        int maxBarWidth = Math.max(2, width / 6);
        int barHeight = 5, gap = 3;
        int step = barHeight + gap;
        int bars = Math.max(1, (height - 24) / step);
        for (int i = 0; i < bars; i++) {
            float wave = (float) (0.5 + 0.5 * Math.sin(now * 0.014 + i * 0.48));
            float energy = Math.min(1.0f, 0.05f + pulse * 0.88f + wave * 0.12f + (cutting ? 0.08f : 0.0f));
            int barWidth = Math.min(maxBarWidth, Math.max(2, Math.round(maxBarWidth * energy)));
            int y = 12 + i * step;
            float hue = DiscPlayer.playing()
                    ? DiscPlayer.hue + i * 0.003f
                    : (i / (float) Math.max(1, bars) + now * 0.000045f);
            int rgb = hsv(hue, 0.88f, 0.94f);
            int color = 0x64000000 | rgb;
            fill(matrices, 3, y, 3 + barWidth, y + barHeight, color);
            fill(matrices, width - 3 - barWidth, y, width - 3, y + barHeight, color);
            int shine = 0x98000000 | hsv(hue + 0.035f, 0.35f, 1.0f);
            fill(matrices, 3, y, Math.min(3 + barWidth, 10), y + 1, shine);
            fill(matrices, width - 10, y, width - 3, y + 1, shine);
        }
    }

    /** Обводка штатной панели из девяти слотов поверх хотбара, не закрывая предметы. */
    private static void renderQuickbar(MatrixStack matrices, int width, int height, long now, float pulse) {
        int left = (width - 182) / 2;
        int top = height - 22;
        int sweep = DiscPlayer.playing()
                ? Math.floorMod(DiscPlayer.beatSerial, 9)
                : Math.floorMod((int) (now / 500L), 9);
        float baseHue = DiscPlayer.playing() ? DiscPlayer.hue : now * 0.00013f;
        for (int i = 0; i < 9; i++) {
            int x = left + 1 + i * 20;
            int y = top + 1;
            int rgb = hsv(baseHue + i * 0.045f + pulse * 0.035f, 0.92f, 0.72f + pulse * 0.28f);
            int alpha = 70 + Math.round(pulse * 120.0f);
            int tint = (alpha << 24) | rgb;
            fill(matrices, x, y, x + 18, y + 2, tint);
            fill(matrices, x, y + 17, x + 18, y + 19, tint);
            fill(matrices, x, y + 2, x + 2, y + 17, tint);
            fill(matrices, x + 16, y + 2, x + 18, y + 17, tint);
            if (i == sweep) {
                int flash = (Math.min(230, alpha + 50) << 24) | 0xFFFFFF;
                fill(matrices, x + 3, y + 3, x + 15, y + 5, flash);
                fill(matrices, x + 3, y + 14, x + 15, y + 16, flash);
            }
        }
    }

    private static void renderGraffitiScore(MatrixStack matrices, MinecraftClient client, int width, long now) {
        int panelWidth = Math.min(258, width - 12);
        int left = (width - panelWidth) / 2;
        int top = 7;
        int logoWidth = Math.min(150, panelWidth - 104);
        int logoHeight = logoWidth * 64 / 192;

        // Настоящий нарисованный graffiti PNG вместо прямоугольной панели и стандартного заголовка.
        client.getTextureManager().bindTexture(COMBO_TAG);
        DrawableHelper.drawTexture(matrices, left, top, logoWidth, logoHeight,
                0.0f, 0.0f, 192, 64, 192, 64);

        int textX = left + logoWidth - 2;
        String count = Integer.toString(combo);
        long comboAge = now - comboPopAt;
        float comboPop = comboAge >= 180L ? 1.0f : 1.0f + 0.22f * (1.0f - Math.max(0.0f, comboAge) / 180.0f);
        int mainColor = hsv(DiscPlayer.playing() ? DiscPlayer.hue + 0.08f : 0.54f, 0.72f, 1.0f);

        matrices.push();
        matrices.translate(textX, top + 9, 0);
        matrices.scale(2.05f * comboPop, 2.05f * comboPop, 1.0f);
        client.textRenderer.draw(matrices, count, -1, 1, 0xFF11111D);
        client.textRenderer.draw(matrices, count, 1, -1, 0xFF11111D);
        client.textRenderer.draw(matrices, count, 0, 0, 0xFFFFFFFF);
        client.textRenderer.drawWithShadow(matrices, count, 0, 0, mainColor);
        matrices.pop();

        String multiplierText = multiplier > 1.01f
                ? String.format(java.util.Locale.ROOT, "x%.1f", multiplier) : "";
        int numberWidth = Math.round(client.textRenderer.getWidth(count) * 2.05f);
        if (!multiplierText.isEmpty()) {
            client.textRenderer.drawWithShadow(matrices, multiplierText, textX + numberWidth + 4,
                    top + 17, 0xFFFFD83D);
        }

        String scoreText = "+" + points;
        long scoreAge = now - scorePopAt;
        float scorePop = scoreAge >= 230L ? 1.0f : 1.0f + 0.26f * (1.0f - Math.max(0.0f, scoreAge) / 230.0f);
        matrices.push();
        matrices.translate(textX + 1, top + logoHeight - 2, 0);
        matrices.scale(1.18f * scorePop, 1.18f * scorePop, 1.0f);
        client.textRenderer.draw(matrices, scoreText, -1, 1, 0xFF11111D);
        client.textRenderer.drawWithShadow(matrices, scoreText, 0, 0, 0xFF9CFF3D);
        matrices.pop();

        if (bestCombo > combo && bestCombo > 0) {
            String best = "BEST " + bestCombo;
            client.textRenderer.drawWithShadow(matrices, best, left + panelWidth - client.textRenderer.getWidth(best),
                    top + logoHeight + 3, 0xFFDDE7F5);
        }
    }

    /** Перелив быстро доступных девяти ячеек в экране инвентаря также привязан к аудиопику. */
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
        int sweep = DiscPlayer.playing()
                ? Math.floorMod(DiscPlayer.beatSerial, 9)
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
