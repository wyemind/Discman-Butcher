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
            case FxEntity.COPPER, FxEntity.AMETHYST -> stage(e, p, t, delta, here);
            default -> Fx2.render(e, p, t);
        }
        p.flush();
        super.render(e, yaw, delta, m, v, light);
    }

    private void stage(FxEntity e, Paint p, float t, float delta, Vec3d here) {
        int kind = e.kind();
        if (kind == FxEntity.COPPER) p.sky(42, 0x3A4668, 0x080C1C);
        else if (kind == FxEntity.AMETHYST) p.sky(42, 0x5A2A8A, 0x0C0418);
        if (kind == FxEntity.COPPER) {
            p.stars(41, 60, t, 0xBFD8FF);
            p.sparks(Vec3d.ZERO, 4, 5, 80, t, 0x7FD0FF);
            if ((int) t % 34 < 3) p.sky(41, 0x8FA8E8, 0x1A2450);
        } else if (kind == FxEntity.AMETHYST) {
            p.stars(40, 220, t, 0xF0D8FF);
            p.aurora(36, t, 0xA040FF, 0x40D0FF);
            p.sparks(Vec3d.ZERO, 5, 6, 90, t, 0xD8A8FF);
        }
        Random r = new Random(e.getId());
        for (int i = 0; i < 26; i++) {
            double a = r.nextDouble() * Math.PI * 2, far = 26 + r.nextDouble() * 9, high = 3 + r.nextDouble() * 16;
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
