package discman.client;

import discman.FxEntity;
import java.util.Random;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class FxRenderer extends EntityRenderer<FxEntity> {
    public FxRenderer(EntityRendererFactory.Context ctx) { super(ctx); }

    @Override
    public void render(FxEntity e, float yaw, float delta, MatrixStack m, VertexConsumerProvider v, int light) {
        float t = e.age + delta;
        Paint p = new Paint(m, v);
        Vec3d here = lerped(e, delta);
        switch (e.kind()) {
            case FxEntity.BOLT -> {
                Models.bolt(p, Vec3d.ZERO, new Vec3d(0, 14, 0), e.age + e.getId(), 0.2);
                p.ball(Vec3d.ZERO, 1.1, 0.12, 1.1, 0x8FD8FF, 110, true);
            }
            case FxEntity.ORB -> Models.orb(p, Vec3d.ZERO, 1.5, t);
            case FxEntity.BEAM, FxEntity.BIG_BEAM -> {
                Vec3d dir = Vec3d.fromPolar(e.aimPitch(), e.aimYaw());
                Vec3d from = dir.multiply(1.6), to = dir.multiply(e.length());
                boolean big = e.kind() == FxEntity.BIG_BEAM;
                double w = (big ? 0.5 : 0.2) * (1 + 0.1 * MathHelper.sin(t * 2.2f));
                p.beam(from, to, w, 0xFFFFFF, 0xD8C8FF);
                Vec3d side = dir.crossProduct(new Vec3d(0, 1, 0)).normalize(), up = side.crossProduct(dir);
                for (int i = 0; i < (big ? 6 : 3); i++) {
                    Vec3d last = from;
                    for (int k = 1; k <= 30; k++) {
                        double a = k * 0.7 - t * 0.8 + i * Math.PI * 2 / (big ? 6 : 3), r = w * 1.6;
                        Vec3d next = from.add(to.subtract(from).multiply(k / 30.0))
                                .add(side.multiply(Math.cos(a) * r)).add(up.multiply(Math.sin(a) * r));
                        p.tube(last, next, w * 0.09, w * 0.09, 4, rainbow(k / 30f + i / 6f + t * 0.03f, 0.55f), 235, true);
                        last = next;
                    }
                }
                p.ball(from, w * 1.8, w * 1.8, w * 1.8, 0xFFFFFF, 90, true);
            }
            case FxEntity.COPPER, FxEntity.AMETHYST, FxEntity.GOLD -> stage(e, p, t, delta, here);
            case FxEntity.EMERALD_STAGE -> {
                Fx2.render(e, p, t, delta, here);
                emeraldAccent(p, t);
            }
            case FxEntity.NETHER_STAGE -> {
                Fx2.render(e, p, t, delta, here);
                netheriteAccent(p, t);
            }
            default -> Fx2.render(e, p, t, delta, here);
        }
        p.flush();
        super.render(e, yaw, delta, m, v, light);
    }

    private void stage(FxEntity e, Paint p, float t, float delta, Vec3d here) {
        int kind = e.kind();
        if (kind == FxEntity.COPPER) p.sky(42, 0x3A4668, 0x080C1C);
        else if (kind == FxEntity.AMETHYST) p.sky(42, 0x5A2A8A, 0x0C0418);
        else {
            // Distant night-sky dome: radius 42 made a hard, close golden bubble around the player.
            p.sky(160, 0x11101A, 0x282033);
            p.stars(154, 76, t, 0xE9D6B0);
            p.aurora(142, t, 0x493448, 0x9A7045);
        }
        if (kind == FxEntity.COPPER) {
            p.stars(41, 60, t, 0xBFD8FF);
            p.sparks(Vec3d.ZERO, 4, 5, 80, t, 0x7FD0FF);
            if ((int) t % 34 < 3) p.sky(41, 0x8FA8E8, 0x1A2450);
        } else if (kind == FxEntity.AMETHYST) {
            p.stars(40, 220, t, 0xF0D8FF);
            p.aurora(36, t, 0xA040FF, 0x40D0FF);
            p.sparks(Vec3d.ZERO, 5, 6, 90, t, 0xD8A8FF);
        } else {
            // Gold: a subdued champagne halo and sparse warm sparks leave the throne readable.
            p.halo(new Vec3d(0, 7, 0), 10.0, 0xB77E48, 22);
            p.sparks(Vec3d.ZERO, 5.2, 8.0, 64, t, 0xE9BF76);
            p.stars(39, 38, t, 0xF4DFC0);
        }
        Random r = new Random(e.getId());
        for (int i = 0; i < 18; i++) {
            double a = i * Math.PI * 2 / 18.0 + r.nextDouble() * 0.08;
            double far = 22 + r.nextDouble() * 5, high = 4 + r.nextDouble() * 11;
            Vec3d at = new Vec3d(Math.cos(a) * far, high, Math.sin(a) * far);
            if (kind == FxEntity.COPPER) {
                for (int k = 0; k < 4; k++) p.ball(at.add((k - 1.5) * 2.2, 8 + (k % 2), 0), 2.6, 1.3, 2.0, 0x39425E, 235, false);
                if (((int) t + i * 7) % 40 < 5) Models.bolt(p, at.add(0, 7, 0), at.add(0, -high, 0), i + (int) t / 3, 0.25);
            } else if (kind == FxEntity.AMETHYST) {
                Vec3d c = at.add(0, Math.sin(t * 0.05 + i) * 1.2, 0);
                double lean = Math.sin(i * 2.1) * 0.8;
                p.crystal(c, c.add(lean, 3.2, 0), 0.6, 0xA45CE8, 220);
                p.crystal(c, c.add(-lean, -2.0, 0), 0.6, 0x7A3CC0, 220);
                p.ball(c, 1.6, 1.6, 1.6, rainbow(i / 26f + t * 0.004f, 0.5f), 35, true);
            } else { // колоннада и монеты
                Vec3d base = new Vec3d(at.x, -1, at.z);
                p.tube(base, base.add(0, 1, 0), 1.6, 1.4, 10, 0xB8860B, 255, false);
                p.tube(base.add(0, 1, 0), base.add(0, 13, 0), 0.95, 0.8, 10, 0xE8B830, 255, false);
                p.tube(base.add(0, 13, 0), base.add(0, 14, 0), 0.85, 1.6, 10, 0xFFD23C, 255, false);
                p.ball(base.add(0, 15, 0), 0.8, 0.8, 0.8, 0xFFF0A0, 255, true);
                double fall = (t * 0.3 + i * 3) % 22;
                Vec3d coin = new Vec3d(at.x * 0.55, 22 - fall, at.z * 0.55);
                double spin = t * 0.3 + i;
                Vec3d axis = new Vec3d(Math.cos(spin), 0, Math.sin(spin)).multiply(0.07);
                p.tube(coin.subtract(axis), coin.add(axis), 0.5, 0.5, 14, 0xFFD23C, 255, false);
                p.tube(coin.subtract(axis.multiply(1.3)), coin.add(axis.multiply(1.3)), 0.28, 0.28, 10, 0xC8920E, 255, false);
            }
        }
        Entity hero = e.world.getEntityById(e.ownerId());
        Vec3d h = hero == null ? Vec3d.ZERO : lerped(hero, delta).subtract(here);
        if (kind == FxEntity.COPPER && t < 52) {
            Vec3d top = h.add(0, 4.2, 0);
            double s = 0.25 + Math.min(1, t / 45) * 1.25;
            Models.orb(p, top, s, t);
            for (int i = 0; i < 5; i++) {
                double a = i * 1.26 + t * 0.15;
                Models.bolt(p, top.add(Math.cos(a) * 7, 4 + Math.sin(a * 2) * 2, Math.sin(a) * 7), top, (int) t * 5 + i, 0.09);
            }
            p.ring(h.add(0, 0.1, 0), 2.2 - (t % 12) * 0.15, 0.05, 0, t * 0.1, 0x6FC3FF, 220);
        } else if (kind == FxEntity.AMETHYST) {
            Vec3d face = Vec3d.fromPolar(0, e.aimYaw()), side = new Vec3d(-face.z, 0, face.x);
            Vec3d blade = h.add(face.multiply(0.6)).add(0, 1.7, 0), meet = blade.add(face.multiply(6)).add(0, 1.5, 0);
            float grow = MathHelper.clamp((t - 20) / 30f, 0, 1);
            p.ring(h.add(0, 0.1, 0), 2, 0.06, 0, t * 0.05, 0xC89BFF, 230);
            p.ring(h.add(0, 0.1, 0), 3, 0.04, 0, -t * 0.05, 0xFFFFFF, 160);
            if (grow > 0) for (int i = 0; i < 7; i++) {
                double a = i * Math.PI * 2 / 7 + t * 0.03;
                Vec3d bend = blade.add(face.multiply(2.5)).add(side.multiply(Math.cos(a) * 4)).add(0, Math.sin(a) * 3 + 1, 0);
                Vec3d last = blade;
                for (int k = 1; k <= 16; k++) { // изогнутый луч
                    double u = k / 16.0 * MathHelper.clamp((t - 20) / 45f, 0, 1);
                    Vec3d q = blade.multiply((1 - u) * (1 - u)).add(bend.multiply(2 * u * (1 - u))).add(meet.multiply(u * u));
                    p.beam(last, q, 0.09, 0xFFFFFF, rainbow(i / 7f, 0.95f));
                    last = q;
                }
            }
            if (t > 62) {
                double s = Math.min(0.9, (t - 62) * 0.05);
                p.ball(meet, s, s, s, 0xFFFFFF, 255, true);
                p.halo(meet, s * 2.4, 0xB070FF, 70);
                for (int i = 0; i < 2; i++) p.ring(meet, s * 2.2, 0.05, 1 + i * 1.3 + t * 0.1, t * 0.13, rainbow(t * 0.05f + i * 0.5f, 0.6f), 230);
                if (t > 72) p.beam(meet, meet.add(face.multiply((t - 72) * 1.6)), 0.55, 0xFFFFFF, 0xC8A8FF);
            }
        } else if (kind == FxEntity.GOLD) {
            double rise = t < 60 ? t / 10.0 : t < 190 ? 6 : Math.max(0, 6 - (t - 190) / 4.0);
            for (int i = 0; i < 6; i++) { // восьмигранная башня
                double top = rise - i, bottom = Math.max(-1, top - 1);
                if (top <= -0.2) break;
                double w = 1.1 + i * 0.22; // ширина яруса
                // Three material layers keep the royal dais readable: dark bronze, satin gold, pale bevel.
                p.tube(new Vec3d(0, bottom, 0), new Vec3d(0, top - 0.14, 0),
                        w, w * 0.94, 8, i % 2 == 0 ? 0x513348 : 0x69402D, 255, false);
                p.tube(new Vec3d(0, bottom + 0.10, 0), new Vec3d(0, top - 0.20, 0),
                        w * 0.91, w * 0.84, 8, i % 2 == 0 ? 0xB67A3D : 0xD0A251, 255, false);
                p.tube(new Vec3d(0, top - 0.14, 0), new Vec3d(0, top, 0),
                        w * 1.08, w * 1.08, 8, 0xF1D69A, 255, false);
                for (int k = 0; k < 8; k++) {
                    double a = (k + 0.5) * Math.PI / 4;
                    int gem = k % 3 == 0 ? 0xE26B91 : k % 3 == 1 ? 0x65D4C1 : 0xD9E7F2;
                    p.ball(new Vec3d(Math.cos(a) * w * 0.9, bottom + 0.45, Math.sin(a) * w * 0.9),
                            0.10, 0.16, 0.10, gem, 255, true);
                }
            }
            if (t > 40) {
                Vec3d fwd = Vec3d.fromPolar(0, hero == null ? 0 : hero.getYaw()), side = new Vec3d(-fwd.z, 0, fwd.x);
                Vec3d back = fwd.multiply(-0.55);
                // Layered throne back: antique bronze frame, burgundy velvet and a pale-gold inlay.
                p.tube(back.add(0, rise, 0), back.add(0, rise + 2.55, 0), 0.66, 0.62, 8, 0x5A3540, 255, false);
                p.tube(back.add(0, rise + 0.18, 0), back.add(0, rise + 2.34, 0), 0.48, 0.46, 8, 0xA66D46, 255, false);
                p.tube(back.add(0, rise + 0.42, 0).add(fwd.multiply(0.20)),
                        back.add(0, rise + 2.18, 0).add(fwd.multiply(0.20)), 0.36, 0.38, 8, 0x762B4D, 255, false);
                p.ball(back.add(0, rise + 1.22, 0).add(fwd.multiply(0.44)),
                        0.36, 0.72, 0.16, 0xA33C61, 255, false);
                p.ball(back.add(0, rise + 0.35, 0).add(fwd.multiply(0.40)),
                        0.68, 0.18, 0.48, 0x5A2946, 255, false);
                p.tube(back.add(0, rise + 2.42, 0), back.add(0, rise + 2.62, 0), 0.60, 0.48, 8, 0xE6C98F, 255, false);
                p.ball(back.add(0, rise + 2.77, 0), 0.18, 0.22, 0.18, 0xD9F0E7, 255, true);
                for (int s : new int[]{-1, 1}) {
                    Vec3d arm = side.multiply(s * 0.62);
                    p.tube(arm.add(0, rise, 0), arm.add(0, rise + 0.68, 0), 0.16, 0.15, 8, 0x644050, 255, false);
                    p.tube(back.add(arm).add(0, rise + 0.70, 0),
                            arm.add(fwd.multiply(0.5)).add(0, rise + 0.70, 0), 0.16, 0.13, 8, 0xD7B56F, 255, false);
                    p.tube(back.add(arm).add(0, rise + 0.82, 0),
                            arm.add(fwd.multiply(0.5)).add(0, rise + 0.82, 0), 0.055, 0.045, 8, 0xF6E2B8, 255, false);
                    int gem = s < 0 ? 0x64D8C8 : 0xE66B91;
                    p.crystal(back.add(arm).add(0, rise + 1.85, 0),
                            back.add(arm.multiply(1.25)).add(0, rise + 2.65, 0), 0.12, gem, 235);
                }
            }
            Entity foe = e.world.getEntityById(e.targetId());
            if (foe == null || t <= 95) return;
            Vec3d f = lerped(foe, delta).subtract(here);
            double grow = Math.min(1, (t - 95) / 30.0), sky = f.y + 16;
            for (int i = 0; i < 11; i++) p.ball(new Vec3d(f.x + Math.cos(i * 0.57) * 3.4 * grow * (i % 3) / 2,
                    sky + (i % 3) * 0.7, f.z + Math.sin(i * 0.57) * 2.8 * grow * (i % 3) / 2),
                    2.2 * grow, 1.4 * grow, 2.0 * grow, i % 2 == 0 ? 0xFFF0C0 : 0xF2D27A, 245, false);
            if (t > 130) {
                double k = MathHelper.clamp((t - 130) / 40.0, 0, 1);
                Vec3d c = new Vec3d(f.x, f.y + 15 - 13 * k * k * k, f.z);
                p.tube(c.add(0, 1.6, 0), c.add(0, 7, 0), 1.0, 1.35, 12, 0xE0AC1C, 255, false);      // предплечье
                p.tube(c.add(0, 1.5, 0), c.add(0, 2.4, 0), 1.35, 1.35, 12, 0xFFE060, 255, false);   // наруч
                p.ball(c.add(0, 0.4, 0), 1.9, 1.5, 1.4, 0xFFCE30, 255, false);                       // ладонь
                for (int i = 0; i < 4; i++) {                                                        // пальцы
                    double x = -1.35 + i * 0.9;
                    p.ball(c.add(x, -0.5, 0.95), 0.47, 0.6, 0.55, 0xFFD848, 255, false);
                    p.tube(c.add(x, -0.6, 0.95), c.add(x, -1.3, 0.1), 0.42, 0.38, 8, 0xF0B818, 255, false);
                    p.ball(c.add(x, -1.3, 0.1), 0.38, 0.38, 0.38, 0xE8AC10, 255, false);
                }
                p.tube(c.add(1.7, 0.6, 0.3), c.add(1.2, -0.7, 1.4), 0.6, 0.45, 8, 0xF0B818, 255, false); // большой палец
                p.halo(c, 3.4, 0xFFB010, 36);
            }
            if (t > 170) {
                double d = Math.min(6.5, (t - 170) * 0.45);
                p.ring(f.add(0, 0.3, 0), d, 0.3, 0, 0, 0xFFE14D, 235);
                p.ring(f.add(0, 0.8, 0), d * 0.7, 0.15, 0, 0, 0xFFFFFF, 180);
            }
        }
    }

    /** Layered emerald glass, pale jade highlights and a living green pulse. */
    private void emeraldAccent(Paint p, float t) {
        p.ring(new Vec3d(0, 0.10, 0), 4.2, 0.075, 0, t * 0.018, 0x6DDBA2, 185);
        p.ring(new Vec3d(0, 0.14, 0), 3.35, 0.035, 0, -t * 0.026, 0xD4FFE6, 165);
        p.ring(new Vec3d(0, 0.18, 0), 2.35, 0.045, 0.08, t * 0.032, 0x2BBF78, 195);
        p.halo(new Vec3d(0, 1.5, 0), 2.0 + 0.12 * Math.sin(t * 0.08), 0x3CE39B, 25);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4.0 + t * 0.012;
            Vec3d base = new Vec3d(Math.cos(a) * 3.0, 0.12, Math.sin(a) * 3.0);
            Vec3d tip = base.add(Math.cos(a) * 0.42, 1.2 + (i % 3) * 0.32, Math.sin(a) * 0.42);
            p.tube(base, base.add(0, 0.72, 0), 0.15, 0.11, 8, 0x315A45, 235, false);
            p.crystal(base.add(0, 0.58, 0), tip, 0.22, i % 2 == 0 ? 0x42D98C : 0xA8F5C9, 235);
            p.tube(base.add(0, 0.18, 0), base.add(Math.cos(a + 0.35) * 0.55, 0.78, Math.sin(a + 0.35) * 0.55),
                    0.035, 0.012, 5, 0xD5F9A8, 205, true);
        }
    }

    /** Obsidian, iron and restrained magma seams give netherite its own layered silhouette. */
    private void netheriteAccent(Paint p, float t) {
        p.ring(new Vec3d(0, 0.10, 0), 4.0, 0.10, 0, -t * 0.016, 0x30293C, 220);
        p.ring(new Vec3d(0, 0.13, 0), 3.45, 0.045, 0, t * 0.024, 0xB34C46, 190);
        p.ring(new Vec3d(0, 0.17, 0), 2.55, 0.035, 0.12, -t * 0.034, 0xE08A58, 165);
        p.halo(new Vec3d(0, 1.1, 0), 1.7 + 0.10 * Math.sin(t * 0.09), 0x8E3345, 20);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4.0 - t * 0.009;
            double radius = 2.75 + 0.18 * Math.sin(t * 0.05 + i);
            Vec3d base = new Vec3d(Math.cos(a) * radius, 0.12, Math.sin(a) * radius);
            Vec3d tip = base.add(Math.cos(a) * 0.35, 1.4 + (i % 3) * 0.28, Math.sin(a) * 0.35);
            p.tube(base, base.add(0, 0.92, 0), 0.19, 0.14, 8, 0x25232D, 245, false);
            p.tube(base.add(0, 0.16, 0), base.add(0, 0.95, 0), 0.12, 0.09, 8, 0x777783, 245, false);
            p.crystal(base.add(0, 0.8, 0), tip, 0.18, i % 2 == 0 ? 0xA64A51 : 0xB5A4B5, 225);
            p.tube(base.add(0, 0.22, 0), base.add(0, 0.78, 0), 0.035, 0.02, 5, 0xF09A62, 215, true);
        }
    }

    private static int rainbow(float hue, float saturation) {
        return MathHelper.hsvToRgb((hue - MathHelper.floor(hue)) * 0.999f, saturation, 1f);
    }
    private static Vec3d lerped(Entity e, float d) {
        return new Vec3d(MathHelper.lerp(d, e.lastRenderX, e.getX()), MathHelper.lerp(d, e.lastRenderY, e.getY()),
                MathHelper.lerp(d, e.lastRenderZ, e.getZ()));
    }
    @Override public boolean shouldRender(FxEntity e, Frustum f, double x, double y, double z) { return true; }
    @Override public Identifier getTexture(FxEntity e) { return PlayerScreenHandler.BLOCK_ATLAS_TEXTURE; }
}
