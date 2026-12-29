package discman.mixin;

import discman.Discman;
import discman.client.SawMotion;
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
        if (shot == discman.FxEntity.LAPIS_STAGE) {
            int time = discman.client.CineCamera.time();
            if (time >= 45 && time <= 100) {
                rightArm.pitch = -0.55f - 1.25f * Math.min(1, (time - 45) / 12f);
                rightArm.yaw = -0.12f;
                leftArm.pitch = -0.35f;
                return;
            }
        }
        if (shot == discman.FxEntity.NETHER_STAGE && discman.client.CineCamera.time() >= discman.SolarDive.MOUNT) {
            int time = discman.client.CineCamera.time();
            rightArm.pitch = leftArm.pitch = time < discman.SolarDive.JUMP ? -0.85f : -1.45f;
            rightArm.roll = 0.38f;
            leftArm.roll = -0.38f;
            return;
        }
        if (shot == discman.FxEntity.GOLD && discman.client.CineCamera.time() > 55) { // сидит на троне
            BipedEntityModel<?> body = (BipedEntityModel<?>) (Object) this;
            body.rightLeg.pitch = body.leftLeg.pitch = -1.45f;
            body.rightLeg.yaw = 0.2f;
            body.leftLeg.yaw = -0.2f;
        }
        if (shot == discman.FxEntity.DIAMOND_STAGE) { // сидит на стуле, встаёт, снова садится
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
        rightArm.yaw = -0.1f;
        leftArm.pitch = -0.95f;
        leftArm.yaw = 0.65f;
        rightArm.roll = leftArm.roll = 0;
        if (shot == 0) {
            SawMotion.Stroke stroke = SawMotion.forEntity(e, c - e.age);
            rightArm.pitch = SawMotion.armPitch(stroke);
            rightArm.yaw = SawMotion.armYaw(stroke);
            rightArm.roll = SawMotion.armRoll(stroke);
            leftArm.pitch = rightArm.pitch * .63f - .60f;
            leftArm.yaw += rightArm.yaw * .64f;
            leftArm.roll = rightArm.roll * .58f;
        }
    }
}
