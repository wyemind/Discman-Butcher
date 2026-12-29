package discman.mixin;

import discman.client.CineAtmosphere;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public abstract class CineSkyMixin {
    @Inject(method = "renderSky(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/util/math/Matrix4f;FLnet/minecraft/client/render/Camera;ZLjava/lang/Runnable;)V",
            at = @At("HEAD"), cancellable = true)
    private void discman$sky(MatrixStack matrices, Matrix4f projection, float delta, Camera camera,
                             boolean thickFog, Runnable setupFog, CallbackInfo info) {
        if (CineAtmosphere.draw(matrices, delta, setupFog)) info.cancel();
    }

    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void discman$clouds(CallbackInfo info) {
        if (CineAtmosphere.active()) info.cancel();
    }
}
