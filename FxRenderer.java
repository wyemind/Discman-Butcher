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
import net.minecraft.util.math.Vec3f;

public class FxRenderer extends EntityRenderer<FxEntity> {
    public FxRenderer(EntityRendererFactory.Context ctx) { super(ctx); }

    @Override
    public void render(FxEntity e, float yaw, float delta, MatrixStack m, VertexConsumerProvider v, int light) {
        float t = e.age + delta;
        Paint p = new Paint(m, v);
        Vec3d here = lerped(e, delta);
        switch (e.kind()) {
            case FxEntity.BOLT -> bolt(p, Vec3d.ZERO, new Vec3d(0, 12, 0), e.age + e.getId(), 0.16);
            case FxEntity.ORB -> { // шар 3x3: ядро, оболочки и разряды
                for (int i = 0; i < 3; i++) {
                    m.push();
                    m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(t * (17 + i * 9)));
                    m.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(t * (11 + i * 7) + i * 30));
                    double s = 1.3 - i * 0.3;
                    p.box(0, 0, 0, s, s, s, i == 2 ? 0xFFFFFF : i == 1 ? 0x9FE8FF : 0x3A8CFF);
                    m.pop();
                }
                Random r = new Random(e.age * 31L);
                for (int i = 0; i < 9; i++) bolt(p, Vec3d.ZERO,
                        new Vec3d(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize().multiply(1.6), e.age * 7 + i, 0.07);
            }
            case FxEntity.BEAM, FxEntity.BIG_BEAM -> {
                Vec3d dir = Vec3d.fromPolar(e.aimPitch(), e.aimYaw());
                Vec3d from = dir.multiply(1.6), to = dir.multiply(e.length());
                boolean big = e.kind() == FxEntity.BIG_BEAM;
                double w = (big ? 0.55 : 0.2) * (1 + 0.15 * MathHelper.sin(t * 2.2f));
                p.link(from, to, w, 0xFFFFFF);
                for (int i = 0; i < (big ? 6 : 3); i++) { // радужные нити вокруг
                    Vec3d last = from;
                    for (int k = 1; k <= 24; k++) {
                        double a = k * 0.9 - t * 0.7 + i * Math.PI * 2 / (big ? 6 : 3), radius = w * 1.1;
                        Vec3d side = dir.crossProduct(new Vec3d(0, 1, 0)).normalize(), up = side.crossProduct(dir);
                        Vec3d next = from.add(to.subtract(from).multiply(k / 24.0))
                                .add(side.multiply(Math.cos(a) * radius)).add(up.multiply(Math.sin(a) * radius));
                        p.link(last, next, w * 0.16, rainbow(k / 24f + i / 6f + t * 0.03f, 0.55f));
                        last = next;
                    }
                }
            }
            case FxEntity.COPPER, FxEntity.AMETHYST, FxEntity.GOLD -> stage(e, p, t, delta, here);
            default -> Fx2.render(e, p, t, delta, here);
        }
        super.render(e, yaw, delta, m, v, light);
    }

    /** Декорации ульты: свой фон у каждого диска. */
    private void stage(FxEntity e, Paint p, float t, float delta, Vec3d here) {
        MatrixStack m = p.m;
        int kind = e.kind();
        int sky = kind == FxEntity.COPPER ? 0x10182E : kind == FxEntity.AMETHYST ? 0x1A0B2E : 0x5A3A08;
        // сплошная сфера вокруг
        double radius = 40;
        for (int lat = -30; lat <= 75; lat += 15) for (int i = 0; i < 24; i++) {
            double ring = 2 * Math.PI * radius * Math.cos(Math.toRadians(Math.max(0, Math.abs(lat) - 8))) / 24;
            m.push();
            m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(i * 15));
            m.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(-lat));
            float k = 1.25f - (lat + 30) / 140f + (i % 2) * 0.04f;
            p.box(0, 0, radius + (i % 2) * 0.06, ring * 1.2, radius * 0.31, 0.1, Paint.shade(sky, k));
            m.pop();
        }
        p.box(0, radius * 0.98, 0, radius * 0.6, 0.1, radius * 0.6, Paint.shade(sky, 0.6f));
        Random r = new Random(e.getId());
        for (int i = 0; i < 28; i++) { // украшения фона
            double a = r.nextDouble() * Math.PI * 2, high = 3 + r.nextDouble() * 18, far = 30 + r.nextDouble() * 6;
            Vec3d at = new Vec3d(Math.cos(a) * far, high, Math.sin(a) * far);
            if (kind == FxEntity.COPPER) { // тучи и вспышки молний
                p.box(at.x, at.y + 8, at.z, 6 + r.nextInt(4), 1.6, 4, 0x2A3350);
                if (((int) t + i * 7) % 40 < 5) bolt(p, at.add(0, 7, 0), at.add(0, -6, 0), i + (int) t / 3, 0.3);
            } else if (kind == FxEntity.AMETHYST) { // парящие кристаллы
                double bob = Math.sin(t * 0.06 + i) * 1.2;
                m.push();
                m.translate(at.x, at.y + bob, at.z);
                m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(t * 2 + i * 40));
                m.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(45));
                p.box(0, 0, 0, 1.4, 1.4, 1.4, rainbow(i / 28f + t * 0.004f, 0.45f));
                p.box(0, 0, 0, 0.7, 3.2, 0.7, 0xC89BFF);
                m.pop();
            } else { // золотые колонны, лучи и падающие монеты
                p.box(at.x, 6, at.z, 1.6, 16, 1.6, 0xB8860B);
                p.box(at.x, 14.3, at.z, 2.6, 0.7, 2.6, 0xFFD23C);
                double fall = (t * 0.35 + i * 3) % 22;
                p.box(at.x * 0.7, 22 - fall, at.z * 0.7, 0.7, 0.7, 0.12, 0xFFE14D);
            }
        }
        Entity hero = e.world.getEntityById(e.ownerId());
        Vec3d h = hero == null ? Vec3d.ZERO : lerped(hero, delta).subtract(here);
        if (kind == FxEntity.COPPER && t < 52) { // сбор молний в шар над мечом
            Vec3d top = h.add(0, 4.1, 0);
            double s = 0.2 + Math.min(1, t / 45) * 1.4;
            p.box(top.x, top.y, top.z, s, s, s, 0xCFF4FF);
            p.box(top.x, top.y, top.z, s * 1.35, s * 0.5, s * 0.5, 0x3A8CFF);
            p.box(top.x, top.y, top.z, s * 0.5, s * 0.5, s * 1.35, 0x3A8CFF);
            for (int i = 0; i < 6; i++) {
                double a = i * 1.05 + t * 0.2;
                bolt(p, top.add(Math.cos(a) * 5, 2 + Math.sin(a * 2) * 2, Math.sin(a) * 5), top, (int) t * 5 + i, 0.08);
            }
        } else if (kind == FxEntity.AMETHYST) { // семь лучей сходятся в один
            Vec3d face = Vec3d.fromPolar(0, e.aimYaw());
            Vec3d blade = h.add(face.multiply(0.6)).add(0, 1.7, 0), meet = blade.add(face.multiply(6)).add(0, 1.5, 0);
            float grow = MathHelper.clamp((t - 20) / 30f, 0, 1);
            Vec3d side = new Vec3d(-face.z, 0, face.x);
            for (int i = 0; i < 7; i++) {
                double a = i * Math.PI * 2 / 7 + t * 0.03;
                Vec3d bend = blade.add(face.multiply(2.5)).add(side.multiply(Math.cos(a) * 4)).add(0, Math.sin(a) * 3 + 1, 0);
                Vec3d mid = blade.add(bend.subtract(blade).multiply(grow));
                p.link(blade, mid, 0.14, rainbow(i / 7f, 0.95f));
                if (t > 45) p.link(mid, mid.add(meet.subtract(mid).multiply(MathHelper.clamp((t - 45) / 20f, 0, 1))), 0.14,
                        rainbow(i / 7f, 0.95f));
            }
            if (t > 62) {
                double s = Math.min(1.6, (t - 62) * 0.08);
                p.box(meet.x, meet.y, meet.z, s, s, s, 0xFFFFFF);
                if (t > 72) p.link(meet, meet.add(face.multiply((t - 72) * 1.6)), 0.8, 0xFFFFFF);
            }
        } else if (kind == FxEntity.GOLD) {
            double rise = Math.min(6, t / 10.0); // башня под ногами
            for (int i = 0; i < rise * 2; i++) {
                double y = rise - i * 0.5 - 0.3, w = 1.6 + i * 0.16;
                p.box(0, y, 0, w, 0.48, w, i % 2 == 0 ? 0xFFD23C : 0xD9A41E);
            }
            if (t > 40) { // трон
                Vec3d back = Vec3d.fromPolar(0, hero == null ? 0 : hero.getYaw()).multiply(-0.6);
                p.box(back.x, rise + 1.3, back.z, 0.9, 2.6, 0.3, 0xFFD23C);
                p.box(back.x, rise + 2.8, back.z, 0.35, 0.5, 0.35, 0xE0204A);
                for (int s : new int[]{-1, 1}) {
                    Vec3d side = new Vec3d(-back.z, 0, back.x).normalize().multiply(s * 0.62);
                    p.box(side.x, rise + 0.55, side.z, 0.28, 0.55, 0.28, 0xB8860B);
                    p.box(back.x + side.x, rise + 2.6, back.z + side.z, 0.22, 0.5, 0.22, 0xFFE873);
                }
            }
            Entity foe = e.world.getEntityById(e.targetId());
            if (foe != null && t > 95) { // одинокое облако и кулак
                Vec3d f = lerped(foe, delta).subtract(here);
                double grow = Math.min(1, (t - 95) / 30.0), sky2 = f.y + 16;
                for (int i = 0; i < 9; i++) p.box(f.x + Math.cos(i * 0.7) * 3.2 * grow, sky2 + (i % 3) * 0.6,
                        f.z + Math.sin(i * 0.7) * 2.4 * grow, 3.6 * grow, 1.8 * grow, 3 * grow, i % 2 == 0 ? 0xFFF3C4 : 0xE8D28A);
                if (t > 130) {
                    double k = MathHelper.clamp((t - 130) / 40.0, 0, 1), y = f.y + 15 - 13 * k * k * k;
                    p.box(f.x, y + 3.6, f.z, 1.8, 4, 1.8, 0xD9A41E);            // рука
                    p.box(f.x, y + 1.9, f.z, 2.6, 0.5, 2.6, 0xFFE873);          // наруч
                    p.box(f.x, y, f.z, 3.6, 3, 3, 0xFFD23C);                    // кулак
                    for (int i = 0; i < 4; i++) p.box(f.x - 1.32 + i * 0.88, y - 1.55, f.z + 0.3, 0.78, 0.9, 2.5, 0xFFC61A);
                    p.box(f.x + 2.0, y - 0.3, f.z + 0.6, 0.8, 1.9, 1.2, 0xF0B410);
                }
                if (t > 170) for (int i = 0; i < 20; i++) { // кольцо удара
                    double a = i * Math.PI / 10, d = Math.min(6, (t - 170) * 0.4);
                    p.box(f.x + Math.cos(a) * d, f.y + 0.3, f.z + Math.sin(a) * d, 0.9, 0.5, 0.9, 0xFFE14D);
                }
            }
        }
    }

    private static void bolt(Paint p, Vec3d from, Vec3d to, int seed, double width) {
        Random r = new Random(seed * 341873L);
        Vec3d last = from;
        double jitter = to.subtract(from).length() * 0.07;
        for (int i = 1; i <= 8; i++) {
            Vec3d next = from.add(to.subtract(from).multiply(i / 8.0));
            if (i < 8) next = next.add(r.nextGaussian() * jitter, r.nextGaussian() * jitter, r.nextGaussian() * jitter);
            p.link(last, next, width, i % 2 == 0 ? 0xDDF6FF : 0x6FC3FF);
            last = next;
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
