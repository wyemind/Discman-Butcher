package discman.client;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;

final class ComboAura {
    private ComboAura() {}

    static void render(MatrixStack matrices, VertexConsumerProvider buffers, AbstractClientPlayerEntity player) {
        int tier = ComboDisplay.tier(player.getId());
        if (tier == 0 || CineCamera.shotOf(player) != 0) return;
        float time = (Util.getMeasuringTimeMs() % 60000) * .001f;
        Paint paint = new Paint(matrices, buffers);
        for (int i = 0; i <= tier; i++) {
            double start = i * Math.PI * 2 / (tier + 1) + time * (i % 2 == 0 ? 1.18 : -1.04);
            double radius = .43 + tier * .094 + i * .063;
            double height = 1.41 - i * (.12 + tier * .034);
            int tint = RhythmHud.color(i + 2);
            for (int s = 0; s < 18; s++) {
                double a = s / 18.0, b = (s + 1) / 18.0;
                Vec3d from = point(start, radius, height, time, a), to = point(start, radius, height, time, b);
                double rise = .075 + .16 * Math.sin(Math.PI * b) + tier * .016;
                int alpha = (int) ((70 + tier * 24) * Math.sin(Math.PI * (a + b) / 2) * (.85 + .15 * DiscPlayer.pulse));
                paint.add(from, to, to.add(0, -rise, 0), from.add(0, -rise, 0), tint, tint, alpha, 0);
                paint.add(from.add(0, .035, 0), to.add(0, .035, 0), to, from, tint, 0xFAEFFF, 0, alpha);
            }
        }
        paint.flush();
    }

    private static Vec3d point(double start, double radius, double height, double time, double f) {
        double angle = start + f * 2.55;
        double reach = radius * (.90 + .16 * f + .07 * Math.sin(angle * 3 + time));
        return new Vec3d(Math.cos(angle) * reach, height - f * .57 + .09 * Math.sin(angle * 2 - time * 3),
                Math.sin(angle) * reach);
    }
}
