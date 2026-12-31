package discman.mixin;

import discman.client.RecordClientFields;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientWorld.class)
abstract class RecordClientWorldMixin {
    @Inject(method = "tickEntity", at = @At("HEAD"), cancellable = true)
    private void discman$iceInterpolation(Entity entity, CallbackInfo info) {
        if (RecordClientFields.frozen((ClientWorld) (Object) this, entity)) info.cancel();
    }
}
