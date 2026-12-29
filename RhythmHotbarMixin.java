package discman.mixin;

import discman.client.RhythmHud;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class RhythmHotbarMixin {
    @Inject(method = "renderHotbar", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;enableBlend()V", ordinal = 0, remap = false))
    private void discman$hotbar(float delta, MatrixStack matrices, CallbackInfo info) {
        RhythmHud.hotbar(matrices);
    }
}
