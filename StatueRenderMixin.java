package discman.mixin;

import discman.GoldStatue;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class StatueRenderMixin {
    @Unique private static final Identifier DISCMAN_GOLD = new Identifier("discman", "textures/effect/statue_gold.png");
    @Inject(method = "getRenderLayer", at = @At("HEAD"), cancellable = true)
    private void discman$goldFinish(LivingEntity entity, boolean body, boolean translucent, boolean outline,
                                   CallbackInfoReturnable<RenderLayer> result) {
        if (GoldStatue.active(entity)) result.setReturnValue(RenderLayer.getEntityCutoutNoCull(DISCMAN_GOLD));
    }

    @Inject(method = "getAnimationProgress", at = @At("HEAD"), cancellable = true)
    private void discman$stillPose(LivingEntity entity, float delta, CallbackInfoReturnable<Float> result) {
        if (GoldStatue.active(entity)) result.setReturnValue(0f);
    }

    @Redirect(method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/feature/FeatureRenderer;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/entity/Entity;FFFFFF)V"))
    private <T extends Entity> void discman$solidStatue(FeatureRenderer<T, ?> feature, MatrixStack matrices,
            VertexConsumerProvider vertices, int light, T entity, float angle, float speed, float delta,
            float age, float yaw, float pitch) {
        if (!(entity instanceof LivingEntity living) || !GoldStatue.active(living))
            feature.render(matrices, vertices, light, entity, angle, speed, delta, age, yaw, pitch);
    }
}
