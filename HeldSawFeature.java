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
        // ледяная корочка под ногами на воде (только картинка, без хитбокса)
        if (discman.Skills.disc(p) == discman.Skills2.DIAMOND && p.world.getFluidState(
                new net.minecraft.util.math.BlockPos(p.getX(), p.getY() - 0.1, p.getZ()))
                .isIn(net.minecraft.tag.FluidTags.WATER)) {
            Paint ice = new Paint(m, v);
            ice.box(0, 1.52, 0, 1.3, 0.05, 1.3, 0xBFEFFF);
            ice.box(0.55, 1.52, 0.35, 0.6, 0.04, 0.5, 0x8FD8FF);
            ice.box(-0.5, 1.52, -0.45, 0.5, 0.04, 0.6, 0xE8FAFF);
        }
        if (!p.getMainHandStack().isOf(Discman.ITEM)) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (p != client.player || !client.options.getPerspective().isFirstPerson()) ComboAura.render(m, v, p);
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
            getContextModel().rightArm.rotate(m);
            m.translate(.01, .59, -.035);
            m.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(45));
            m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(99));
            m.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(-12));
            m.scale(1.32f, 1.32f, 1.32f);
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
