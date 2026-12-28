package discman.mixin;

import discman.client.SawHud;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draw the saw's iridescent inventory effect above the handled screen contents. */
@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void discman$inventorySheen(MatrixStack matrices, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        SawHud.renderInventory(matrices, (HandledScreen<?>) (Object) this);
    }
}
