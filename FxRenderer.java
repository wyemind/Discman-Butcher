package discman.client;

import discman.FxEntity;
import discman.SolarDive;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.util.math.Vec3f;
import software.bernie.geckolib3.renderers.geo.GeoEntityRenderer;
import java.util.Random;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class FxRenderer extends GeoEntityRenderer<FxEntity> {
    public FxRenderer(EntityRendererFactory.Context ctx) { super(ctx, new AbilityGeoModel()); }

    @Override
    public void render(FxEntity e, float yaw, float delta, MatrixStack m, VertexConsumerProvider v, int light) {
        float t = e.renderTick(delta);
        Paint p = new Paint(m, v);
        Vec3d here = lerped(e, delta);
        Vec3d camera = MinecraftClient.getInstance().gameRenderer.getCamera().getPos().subtract(here);
        switch (e.kind()) {
            case FxEntity.ORB -> AbilityLight.lightningBall(p, Vec3d.ZERO, camera, 1.29, t);
            case FxEntity.BREATH -> AbilityLight.breath(p, Vec3d.fromPolar(e.aimPitch(), e.aimYaw()), camera, 6.25, t);
            case FxEntity.BEAM, FxEntity.BIG_BEAM -> {
                Vec3d dir = Vec3d.fromPolar(e.aimPitch(), e.aimYaw());
                Vec3d right = dir.crossProduct(new Vec3d(0, 1, 0)).normalize();
                Vec3d from = dir.multiply(0.9).add(right.multiply(0.48)).add(0, -0.16, 0);
                Vec3d to = dir.multiply(e.length());
                boolean big = e.kind() == FxEntity.BIG_BEAM;
                AbilityLight.laser(p, from, to, camera, big ? 0.28 : 0.12, t);
            }
            case FxEntity.COPPER, FxEntity.AMETHYST, FxEntity.GOLD -> stage(e, p, t, delta, here, camera);
            case FxEntity.EMERALD_STAGE, FxEntity.LAPIS_STAGE, FxEntity.DIAMOND_STAGE, FxEntity.NETHER_STAGE ->
                    Fx2.stage(e, p, t, camera);
            case FxEntity.MIDAS_HAND -> {
                if (t > 3 && t < 115) {
                    double grow = MathHelper.clamp((t - 3) / 27.0, 0, 1);
                    double fade = MathHelper.clamp((115 - t) / 17.0, 0, 1);
                    Vec3d cloud = new Vec3d(0, 17.7, 0);
                    for (int i = 0; i < 9; i++) {
                        double angle = i * Math.PI * 2 / 9 + t * 0.006;
                        double radius = (3.4 - grow * 1.15) * (0.78 + (i % 3) * 0.15);
                        Vec3d billow = cloud.add(Math.cos(angle) * radius, (i % 3) * 0.37, Math.sin(angle) * radius);
                        double size = (1.3 + i % 4 * 0.21) * grow;
                        p.ball(billow, size * 1.46, size * 0.64, size * 1.17,
                                i % 2 == 0 ? 0xFFF9E5 : 0xF5D49D, (int) (224 * fade), false);
                    }
                    p.ring(cloud.add(0, 1.4, 0), 4.5 * grow, 0.08, 0.1, t * 0.018, 0xFFF4BB, (int) (220 * fade));
                    p.rays(cloud, 9, 14 * grow, 0.36, 0xFFE7AA, t);
                }
                if (t >= 75) p.ring(new Vec3d(0, 0.24, 0), 0.4 + (t - 75) * 0.32,
                        0.16, 0, 0, 0xFFE14D, (int) Math.max(0, 220 - (t - 75) * 5));
            }
            default -> { }
        }
        p.flush();
        if (e.model() != null) renderModel(e, yaw, delta, t, m, v, light);
    }

    private void renderModel(FxEntity e, float entityYaw, float delta, float t, MatrixStack m,
                             VertexConsumerProvider buffers, int light) {
        int kind = e.kind();
        if (kind == FxEntity.NETHER_STAGE && t >= SolarDive.IMPACT) return;
        float facing = kind == FxEntity.CREEPER ? entityYaw : e.aimYaw();
        if (kind == FxEntity.GOLD) {
            Entity hero = e.world.getEntityById(e.ownerId());
            if (hero != null) facing = hero.getYaw();
        }

        m.push();
        if (kind == FxEntity.NETHER_STAGE) {
            Vec3d center = SolarDive.sun(Vec3d.ZERO, facing, t);
            m.translate(center.x, center.y, center.z);
        }
        m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-facing));
        if (kind == FxEntity.SHARD || kind == FxEntity.MAGMA_TRAIL)
            m.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(e.aimPitch()));
        if (kind == FxEntity.MAGMA_TRAIL || kind == FxEntity.COPPER_DASH)
            m.scale(1, 1, Math.max(0.01f, e.length()) + 0.025f);
        if (kind == FxEntity.MAGMA_TRAIL) {
            float width = 1 - 0.43f * Math.min(1, t / 160f);
            m.scale(width, 1, 1);
        }
        boolean lit = kind == FxEntity.GOLD || kind == FxEntity.MIDAS_HAND || kind == FxEntity.LAPIS_STAGE
                || kind == FxEntity.DIAMOND_STAGE || kind == FxEntity.CREEPER;
        int modelLight = lit ? LightmapTextureManager.pack(
                Math.max(10, LightmapTextureManager.getBlockLightCoordinates(light)),
                LightmapTextureManager.getSkyLightCoordinates(light)) : LightmapTextureManager.MAX_LIGHT_COORDINATE;
        super.render(e, entityYaw, delta, m, buffers, modelLight);
        m.pop();
    }

    @Override protected void applyRotations(FxEntity entity, MatrixStack matrices, float age, float yaw, float delta) {
        // Ориентация модели задаётся направлением способности.
    }

    private void stage(FxEntity e, Paint p, float t, float delta, Vec3d here, Vec3d camera) {
        int kind = e.kind();
        if (kind == FxEntity.COPPER) p.sky(42, 0x394F67, 0x070E24);
        else if (kind == FxEntity.AMETHYST) p.sky(42, 0x69458E, 0x090621);
        else p.sky(42, 0xD7803D, 0x593044);
        if (kind == FxEntity.COPPER) {
            p.stars(41, 60, t, 0xBFD8FF);
            p.sparks(Vec3d.ZERO, 4, 5, 80, t, 0x7FD0FF);
            Vec3d eye = new Vec3d(-17, 16, 23);
            p.ball(eye, 2.4, 2.4, 2.4, 0xCDDDF4, 255, true);
            p.halo(eye, 5.1, 0x6B99E2, 60);
            if ((int) t % 34 < 3) p.sky(41, 0x8FA8E8, 0x1A2450);
        } else if (kind == FxEntity.AMETHYST) {
            p.stars(40, 220, t, 0xF0D8FF);
            p.aurora(36, t, 0xA040FF, 0x40D0FF);
            p.sparks(Vec3d.ZERO, 5, 6, 90, t, 0xD8A8FF);
            Vec3d temple = new Vec3d(0, 3.4, 0);
            for (int i = 0; i < 3; i++)
                p.ring(temple, 10 + i * 2.3, 0.036, 0.13 + i * 0.12, t * 0.028 + i * 1.7,
                        rainbow(i / 3f + t * 0.004f, 0.45f), 150);
        } else {
            p.rays(new Vec3d(0, 30, 0), 18, 34, 1.8, 0xFFD860, t);
            p.sparks(Vec3d.ZERO, 6, 9, 110, t, 0xFFE870);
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
        if (kind == FxEntity.COPPER) {
            for (int i = 0; i < 3; i++) {
                double radius = 2.4 + (t * 0.16 + i * 2.2) % 7;
                p.ring(h.add(0, 0.07 + 0.045 * i, 0), radius, 0.052, 0, t * 0.09, 0x87E5FF, 180);
            }
        }
        if (kind == FxEntity.COPPER && t < 52) {
            Vec3d top = h.add(0, 4.2, 0);
            double s = 0.25 + Math.min(1, t / 45) * 1.25;
            AbilityLight.lightningBall(p, top, camera, s, t);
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
                if (t > 72) AbilityLight.laser(p, meet, meet.add(face.multiply((t - 72) * 1.6)), camera, 0.42, t);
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
}
