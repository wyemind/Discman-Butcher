package discman.client;

import discman.Discman;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;

/** Tiered score aura: a small chromatic orbit that grows as the saw streak score rises. */
public final class ComboAura {
    private static int frame;

    private ComboAura() {}

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null
                || !client.player.getMainHandStack().isOf(Discman.ITEM)) return;
        int tier = SawHud.auraTier();
        if (tier <= 0 || (++frame & 1) != 0) return;

        double time = frame * 0.13;
        int rings = tier;
        for (int ring = 0; ring < rings; ring++) {
            int particles = 8 + tier * 3;
            double radius = 0.48 + ring * 0.20 + tier * 0.035;
            double y = 0.12 + ring * 0.48;
            for (int i = 0; i < particles; i++) {
                double angle = time + i * Math.PI * 2.0 / particles + ring * 0.55;
                double wobble = Math.sin(time * 1.6 + i * 0.7) * 0.08;
                double x = client.player.getX() + Math.cos(angle) * (radius + wobble);
                double z = client.player.getZ() + Math.sin(angle) * (radius + wobble);
                int rgb = MathHelper.hsvToRgb((float) ((i / (double) particles + time * 0.035 + ring * 0.17) % 1.0), 0.88f, 1.0f);
                Vec3f color = new Vec3f((rgb >> 16 & 255) / 255.0f, (rgb >> 8 & 255) / 255.0f, (rgb & 255) / 255.0f);
                float size = tier == 1 ? 0.72f : 0.90f + tier * 0.13f;
                DustParticleEffect dust = new DustParticleEffect(color, size);
                client.world.addParticle(dust, x, client.player.getY() + y + wobble,
                        z, 0, 0.012 + tier * 0.003, 0);
                if (tier >= 2 && i % 4 == 0) {
                    client.world.addParticle(ParticleTypes.ELECTRIC_SPARK, x, client.player.getY() + y + 0.12,
                            z, 0, 0.035 + tier * 0.01, 0);
                }
                if (tier >= 3 && i % 5 == 0) {
                    client.world.addParticle(ParticleTypes.END_ROD, x, client.player.getY() + y + 0.25,
                            z, 0, 0.025, 0);
                }
            }
        }
    }
}
