package discman.mixin;

import discman.PassiveArmor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class PassiveArmorFireMixin {
    @Inject(method = "doesRenderOnFire", at = @At("HEAD"), cancellable = true)
    private void discman$temperedFire(CallbackInfoReturnable<Boolean> result) {
        if ((Object) this instanceof PlayerEntity player
                && PassiveArmor.level(PassiveArmor.visual(player), PassiveArmor.HEAT) > 0) result.setReturnValue(false);
    }
}
