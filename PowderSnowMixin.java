package discman.mixin;

import discman.DiscArmor;
import discman.Skills2;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class PowderSnowMixin {
    @Inject(method = "slowMovement", at = @At("HEAD"), cancellable = true)
    private void discman$snow(BlockState state, Vec3d multiplier, CallbackInfo ci) {
        if ((Object) this instanceof PlayerEntity p && state.isOf(Blocks.POWDER_SNOW) && DiscArmor.hasPassive(p, Skills2.DIAMOND))
            ci.cancel();
    }
}
