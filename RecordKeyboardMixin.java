package discman.mixin;

import discman.RecordAbilities;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
abstract class RecordKeyboardMixin extends Input {
    @Inject(method = "tick", at = @At("TAIL"))
    private void discman$ceilingLeftAndRight(boolean slowDown, CallbackInfo info) {
        var player = MinecraftClient.getInstance().player;
        if (player != null && RecordAbilities.inverted(player)) movementSideways = -movementSideways;
    }
}
