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
            BipedEntityModel<?> body = (BipedEntityModel<?>) (Object) this;
            body.rightLeg.pitch = body.leftLeg.pitch = -1.45f;
            body.rightLeg.yaw = 0.2f;
            body.leftLeg.yaw = -0.2f;
        }
        if (shot == discman.FxEntity.DIAMOND_STAGE) {
            int time = discman.client.CineCamera.time();
            if (time < 82 || time > 195) {
                BipedEntityModel<?> body = (BipedEntityModel<?>) (Object) this;
                body.rightLeg.pitch = body.leftLeg.pitch = -1.45f;
                body.rightLeg.yaw = 0.2f;
                body.leftLeg.yaw = -0.2f;
                rightArm.pitch = leftArm.pitch = -0.4f;
                return;
            }
        }
        rightArm.pitch = -0.55f;
        rightArm.yaw = -0.10f;
        leftArm.pitch = -0.95f;
        leftArm.yaw = 0.65f;
        rightArm.roll = 0.02f;
        leftArm.roll = -0.02f;

        if (e.handSwingProgress > 0.0f) {
            float swing = (float) Math.sin(e.handSwingProgress * Math.PI);
            int type = SawSwing.style();
            if (type == 0) { // горизонтально-диагональная дуга
                rightArm.pitch -= swing * 1.50f;
                rightArm.yaw -= swing * 0.58f;
                rightArm.roll += swing * 0.85f;
                leftArm.pitch -= swing * 0.72f;
                leftArm.yaw -= swing * 0.22f;
            } else if (type == 1) { // замах от бедра над плечом
                rightArm.pitch -= swing * 1.92f;
                rightArm.yaw -= swing * 0.18f;
                rightArm.roll -= swing * 0.60f;
                leftArm.pitch -= swing * 0.88f;
                leftArm.yaw -= swing * 0.30f;
            } else { // вытягивание рук вперёд при уколе
                rightArm.pitch -= swing * 0.62f;
                rightArm.yaw -= swing * 0.10f;
                rightArm.roll -= swing * 0.06f;
                leftArm.pitch -= swing * 0.56f;
                leftArm.yaw -= swing * 0.16f;
            }
        }
    }
}
