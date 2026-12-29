package discman.client;

import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.Util;

/** Комбо-аура рисуется только поверх экрана: никаких частиц вокруг модели игрока. */
public final class ComboAura extends DrawableHelper {
    private static final int[] COLORS = {0x42D9FF, 0xFF4FAD, 0x9DFF57, 0xFFD45A};

    private ComboAura() {}

    public static void renderEdge(MatrixStack matrices, int width, int height, int tier) {
        if (tier <= 0) return;
        long now = Util.getMeasuringTimeMs();
        float fallback = (float) (0.5 + 0.5 * Math.sin(now * (Math.PI * 2.0 / 500.0)));
        float pulse = DiscPlayer.playing() ? DiscPlayer.pulse : fallback;
        float breathe = 0.55f + 0.45f * (float) Math.sin(now * 0.0045);
        int color = COLORS[Math.min(COLORS.length - 1, tier - 1)];
        int thickness = 2 + tier * 2 + Math.round(pulse * 3);
        int baseAlpha = Math.min(115, 24 + tier * 15 + Math.round(pulse * 30));

        // Мягкая рамка на самом краю кадра, а не эффект на теле персонажа.
        for (int layer = 0; layer < thickness; layer++) {
            int alpha = Math.max(8, Math.round(baseAlpha * (1.0f - layer / (float) (thickness + 2)) * breathe));
            int tint = (alpha << 24) | color;
            fill(matrices, layer, 0, layer + 1, height, tint);
            fill(matrices, width - layer - 1, 0, width - layer, height, tint);
            if (tier >= 2) {
                fill(matrices, 0, layer, width, layer + 1, tint);
                fill(matrices, 0, height - layer - 1, width, height - layer, tint);
            }
        }

        // Уровни ауры различаются формой и насыщенностью краевых меток.
        int marker = Math.min(48, 12 + tier * 8 + MathHelper.floor(pulse * 12));
        int bright = (Math.min(190, baseAlpha + 48) << 24) | 0x00FFFFFF;
        int inset = 4 + tier * 2;
        for (int corner = 0; corner < 4; corner++) {
            int x = corner % 2 == 0 ? inset : width - inset - marker;
            int y = corner < 2 ? inset : height - inset - 2;
            fill(matrices, x, y, x + marker, y + 2, bright);
            fill(matrices, x, y, x + 2, y + marker, bright);
            if (tier >= 3) {
                fill(matrices, x + 5, y + 5, x + marker / 2, y + 6, (baseAlpha << 24) | color);
            }
        }
        if (tier >= 4) {
            int sweep = Math.floorMod((int) (now / 170L), Math.max(1, width - 80));
            fill(matrices, 28 + sweep, 2, 48 + sweep, 3, bright);
            fill(matrices, width - 48 - sweep, height - 3, width - 28 - sweep, height - 2, bright);
        }
    }
}
