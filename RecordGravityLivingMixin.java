package discman.mixin;

import discman.RecordAbilities;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class RecordGravityLivingMixin {
    @ModifyConstant(method = "travel", constant = @Constant(doubleValue = .08, ordinal = 0))
    private double discman$upGravity(double value) { return discman$upsideDown() ? -value : value; }

    @ModifyConstant(method = "travel", constant = @Constant(doubleValue = .01, ordinal = 0), require = 0)
    private double discman$upSlowGravity(double value) { return discman$upsideDown() ? -value : value; }

    @Inject(method = "getJumpVelocity", at = @At("RETURN"), cancellable = true)
    private void discman$jumpFromRoof(CallbackInfoReturnable<Float> info) {
        if (discman$upsideDown()) info.setReturnValue(-info.getReturnValue());
    }

    private boolean discman$upsideDown() {
        return (Object) this instanceof PlayerEntity player && RecordAbilities.inverted(player);
    }
}
