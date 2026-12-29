package discman.mixin;

import discman.client.PhaseCamera;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Client-side prediction matches the server's temporary phase-through collision rule. */
@Mixin(Entity.class)
public class PhaseCollisionClientMixin {
    @Inject(method = "collidesWith", at = @At("HEAD"), cancellable = true)
    private void discman$clientPhase(Entity other, CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        MinecraftClient client = MinecraftClient.getInstance();
        if (self == client.player && self instanceof PlayerEntity && PhaseCamera.isActive()
                && other instanceof LivingEntity) {
            cir.setReturnValue(false);
        }
    }
}
