package discman.mixin;

import discman.client.CineCamera;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class CineFovMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void discman$solarFov(Camera camera, float delta, boolean changingFov, CallbackInfoReturnable<Double> cir) {
        if (changingFov) cir.setReturnValue(CineCamera.fieldOfView(cir.getReturnValue(), delta));
    }
}
