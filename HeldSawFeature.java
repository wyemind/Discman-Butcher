package discman.client;

import discman.Discman;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3f;

/** Пила у пояса от третьего лица. */
public class HeldSawFeature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    public HeldSawFeature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> c) {
        super(c);
    }

    @Override
    public void render(MatrixStack m, VertexConsumerProvider v, int light, AbstractClientPlayerEntity p, float limbAngle,
                       float limbDistance, float tickDelta, float progress, float headYaw, float headPitch) {
        if (p.isInvisible()) return;
        if (!p.getMainHandStack().isOf(Discman.ITEM)) return;
        m.push();
        getContextModel().body.rotate(m);
        int shot = CineCamera.shotOf(p);
        if (shot == discman.FxEntity.DIAMOND_STAGE || p.getVehicle() instanceof discman.GolemEntity) { m.pop(); return; }
        if (shot == discman.FxEntity.COPPER && CineCamera.time() < 50 || shot == discman.FxEntity.AMETHYST) {
            boolean high = shot == discman.FxEntity.COPPER; // меч вверх над головой или перед лицом
            m.translate(0, high ? -0.75 : -0.15, high ? -0.35 : -0.5);
            m.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(-90));
            m.scale(1.3f, 1.3f, 1.3f);
            MinecraftClient.getInstance().getItemRenderer().renderItem(p, p.getMainHandStack(),
                    ModelTransformation.Mode.NONE, false, m, v, p.world, light, OverlayTexture.DEFAULT_UV, p.getId());
            m.pop();
            return;
        }
        if (shot == 0) {
            SawMotion.armTrail(m, v, p, getContextModel().rightArm, tickDelta, Discman.inserted(p.getMainHandStack()));
            getContextModel().rightArm.rotate(m);
            SawMotion.placeInHand(m);
        } else {
            m.translate(-.22, .62, -.52);
            m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(90));
            m.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(180));
            m.scale(1.45f, 1.45f, 1.45f);
        }
        MinecraftClient.getInstance().getItemRenderer().renderItem(p, p.getMainHandStack(),
                ModelTransformation.Mode.NONE, false, m, v, p.world, light, OverlayTexture.DEFAULT_UV, p.getId());
        m.pop();
    }
}
