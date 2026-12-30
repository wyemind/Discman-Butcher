package discman.client;

import discman.FxEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.util.math.Vec3f;
import software.bernie.geckolib3.renderers.geo.GeoEntityRenderer;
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
            case FxEntity.MAGMA, FxEntity.MAGMA_TRAIL, FxEntity.PUDDLE -> HeatEffects.magma(e, p, camera, t);
            case FxEntity.ICEWAVE -> IceSkillsFx.wave(p, Vec3d.fromPolar(0, e.aimYaw()), camera, t);
            case FxEntity.SHARD -> IceSkillsFx.projectile(p, Vec3d.fromPolar(e.aimPitch(), e.aimYaw()), camera, t, e.getId());
            case FxEntity.COPPER_DASH -> CopperDashFx.trail(p, Vec3d.fromPolar(0, e.aimYaw()), camera, e.length(), t, e.getId());
            case FxEntity.DASH_STRIKE -> CopperDashFx.strike(p, camera, t, e.getId());
            case FxEntity.COPPER_WAKE -> CopperSawFx.wake(p, camera, Vec3d.fromPolar(e.aimPitch(), e.aimYaw()).multiply(e.length()), t);
            case FxEntity.NETHERITE_LEAP -> {
                if (e.world.getEntityById(e.ownerId()) instanceof net.minecraft.entity.player.PlayerEntity player
                        && discman.Skills.disc(player) == discman.Skills2.NETHERITE)
                    HeatEffects.leap(p, t);
            }
            case FxEntity.SAW_GRAPPLE -> SawGrappleFx.render(e, p, here, t, delta);
            case FxEntity.DISC_FINISH -> SawFinishFx.render(p, camera, e.style(), e.length(), t, e.getId());
            case FxEntity.SLASH -> ReworkedEffects.waterSlash(p, Vec3d.fromPolar(0, e.aimYaw()), e.age + delta);
            case FxEntity.COPPER_CONTACT, FxEntity.COPPER_FINISH -> {
                boolean finish = e.kind() == FxEntity.COPPER_FINISH;
                Entity target = finish ? null : e.world.getEntityById(e.targetId());
                Vec3d offset = target == null ? Vec3d.ZERO : lerped(target, delta).add(0, e.length() * .52, 0).subtract(here);
                m.push();
                m.translate(offset.x, offset.y, offset.z);
                CopperSawFx.render(p, camera.subtract(offset), Vec3d.fromPolar(0, e.aimYaw()), e.length(), t, e.getId(), finish);
                m.pop();
            }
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
        float facing = kind == FxEntity.CREEPER ? entityYaw : e.aimYaw();
        if (kind == FxEntity.GOLD) {
            Entity hero = e.world.getEntityById(e.ownerId());
            if (hero != null) facing = hero.getYaw();
        }

        m.push();
        m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-facing));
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
        StageFloor.render(p, kind);
        Entity hero = e.world.getEntityById(e.ownerId());
        Vec3d h = hero == null ? Vec3d.ZERO : lerped(hero, delta).subtract(here);
        if (kind == FxEntity.COPPER && t < 52) {
            Vec3d top = h.add(0, 4.2, 0);
            double s = 0.25 + Math.min(1, t / 45) * 1.25;
            AbilityLight.lightningBall(p, top, camera, s, t);
            for (int i = 0; i < 5; i++) {
                double a = i * 1.26 + t * 0.15;
                Models.bolt(p, top.add(Math.cos(a) * 7, 4 + Math.sin(a * 2) * 2, Math.sin(a) * 7), top, (int) t * 5 + i, 0.09);
            }
            AbilityLight.disc(p, h.add(0, 0.14, 0), camera, 1.85, 0x6FC3FF, 44);
        } else if (kind == FxEntity.AMETHYST) {
            Vec3d face = Vec3d.fromPolar(0, e.aimYaw()), side = new Vec3d(-face.z, 0, face.x);
            Vec3d blade = h.add(face.multiply(0.6)).add(0, 1.7, 0), meet = blade.add(face.multiply(6)).add(0, 1.5, 0);
            ReworkedEffects.amethystFocus(p, meet, face, t);
            float grow = MathHelper.clamp((t - 20) / 30f, 0, 1);
            AbilityLight.disc(p, h.add(0, 0.4, 0), camera, 2.15, 0xB782FF, 49);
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
