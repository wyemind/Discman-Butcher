package discman.mixin;

import discman.client.RhythmHud;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
public abstract class RhythmInventoryMixin {
    @Inject(method = "drawSlot", at = @At("HEAD"))
    private void discman$slot(MatrixStack matrices, Slot slot, CallbackInfo info) {
        RhythmHud.inventorySlot(matrices, slot);
    }
}
