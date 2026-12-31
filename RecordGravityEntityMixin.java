package discman.mixin;

import discman.RecordAbilities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class RecordGravityEntityMixin {
    @Inject(method = "move", at = @At("TAIL"))
    private void discman$roofSupport(MovementType type, Vec3d movement, CallbackInfo info) {
        if ((Object) this instanceof PlayerEntity player && RecordAbilities.inverted(player)) {
            player.setOnGround(movement.y >= 0 && (player.verticalCollision || !player.world.isSpaceEmpty(player,
                    player.getBoundingBox().offset(0, .043, 0))));
            player.fallDistance = 0;
        }
    }

    @Inject(method = "getEyeY", at = @At("RETURN"), cancellable = true)
    private void discman$invertedEyes(CallbackInfoReturnable<Double> info) {
        if ((Object) this instanceof PlayerEntity player && RecordAbilities.inverted(player))
            info.setReturnValue(player.getY() + .21);
    }

    @ModifyVariable(method = "changeLookDirection", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private double discman$invertedMouseX(double x) { return discman$invertedClient() ? -x : x; }

    @ModifyVariable(method = "changeLookDirection", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private double discman$invertedMouseY(double y) { return discman$invertedClient() ? -y : y; }

    private boolean discman$invertedClient() {
        return (Object) this instanceof PlayerEntity player && player.world.isClient && RecordAbilities.inverted(player);
    }
}
