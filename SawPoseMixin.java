package discman.mixin;

import discman.Discman;
import discman.client.SawSwing;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BipedEntityModel.class)
public class SawPoseMixin {
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void discman$hold(LivingEntity e, float a, float b, float c, float d, float f, CallbackInfo ci) {
        if (!e.getMainHandStack().isOf(Discman.ITEM)) return;
        int shot = e.world.isClient ? discman.client.CineCamera.shotOf(e) : 0;
        if (shot == discman.FxEntity.COPPER || shot == discman.FxEntity.AMETHYST) {
            float up = shot == discman.FxEntity.AMETHYST ? -1.9f : discman.client.CineCamera.time() < 50 ? -3.0f : -0.6f;
            rightArm.pitch = leftArm.pitch = up;
            rightArm.yaw = -0.35f;
            leftArm.yaw = 0.35f;
            rightArm.roll = leftArm.roll = 0;
            return;
        }
        if (shot == discman.FxEntity.GOLD && discman.client.CineCamera.time() > 55) {
            BipedEntityModel<?> model = (BipedEntityModel<?>) (Object) this;
            model.rightLeg.pitch = model.leftLeg.pitch = -1.45f;
            model.rightLeg.yaw = 0.2f;
            model.leftLeg.yaw = -0.2f;
        }
        if (shot == discman.FxEntity.DIAMOND_STAGE) {
            int time = discman.client.CineCamera.time();
            if (time < 82 || time > 195) {
                BipedEntityModel<?> model = (BipedEntityModel<?>) (Object) this;
                model.rightLeg.pitch = model.leftLeg.pitch = -1.45f;
                model.rightLeg.yaw = 0.2f;
                model.leftLeg.yaw = -0.2f;
                rightArm.pitch = leftArm.pitch = -0.4f;
                return;
            }
        }

        rightArm.pitch = -0.45f;
        rightArm.yaw = -0.10f;
        rightArm.roll = 0.02f;
        leftArm.pitch = -0.80f;
        leftArm.yaw = 0.50f;
        leftArm.roll = -0.02f;
        body.yaw = 0.0f;
        body.roll = 0.0f;

        if (e.handSwingProgress > 0.0f) {
            float swing = (float) Math.sin(e.handSwingProgress * Math.PI);
            switch (SawSwing.style()) {
                case 0 -> { // right-to-left cross-body slash
                    rightArm.pitch -= 1.45f * swing;
                    rightArm.yaw -= 0.78f * swing;
                    rightArm.roll += 0.82f * swing;
                    leftArm.pitch -= 0.55f * swing;
                    leftArm.yaw += 0.18f * swing;
                    body.yaw += 0.18f * swing;
                    body.roll -= 0.08f * swing;
                }
                case 1 -> { // overhead chop with both shoulders engaged
                    rightArm.pitch -= 2.10f * swing;
                    rightArm.yaw -= 0.08f * swing;
                    rightArm.roll -= 0.18f * swing;
                    leftArm.pitch -= 1.55f * swing;
                    leftArm.yaw += 0.16f * swing;
                    body.pitch = -0.12f * swing;
                }
                default -> { // left-to-right cross-body slash
                    rightArm.pitch -= 1.45f * swing;
                    rightArm.yaw += 0.78f * swing;
                    rightArm.roll -= 0.82f * swing;
                    leftArm.pitch -= 0.55f * swing;
                    leftArm.yaw -= 0.18f * swing;
                    body.yaw -= 0.18f * swing;
                    body.roll += 0.08f * swing;
                }
            }
        }
    }
}
