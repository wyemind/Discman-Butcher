package discman.mixin;

import discman.PassiveArmor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameOverlayRenderer.class)
public abstract class PassiveArmorOverlayMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true)
    private static void discman$temperedOverlay(MinecraftClient client, MatrixStack matrices, CallbackInfo info) {
        if (client.player != null && PassiveArmor.level(PassiveArmor.visual(client.player), PassiveArmor.HEAT) > 0)
            info.cancel();
    }
}
