package discman.mixin;

import discman.RecordAbilities;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
abstract class RecordPlayerRenderMixin {
    @Inject(method = "setupTransforms(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/util/math/MatrixStack;FFF)V",
            at = @At("TAIL"))
    private void discman$feetOnCeiling(AbstractClientPlayerEntity player, MatrixStack matrices, float age,
                                       float yaw, float delta, CallbackInfo info) {
        if (!RecordAbilities.inverted(player)) return;
        matrices.translate(0, player.getHeight(), 0);
        matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(180));
    }
}
