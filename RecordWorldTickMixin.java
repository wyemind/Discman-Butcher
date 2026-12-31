package discman.mixin;

import discman.RecordWorld;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerWorld.class)
abstract class RecordWorldTickMixin {
    @Inject(method = "tickEntity", at = @At("HEAD"), cancellable = true)
    private void discman$holdInIce(Entity entity, CallbackInfo info) {
        if (RecordWorld.frozen((ServerWorld) (Object) this, entity)) info.cancel();
    }
}
