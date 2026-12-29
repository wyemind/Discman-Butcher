package discman.mixin;

import discman.Skills;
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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class PowderSnowMixin {
    @Inject(method = "slowMovement", at = @At("HEAD"), cancellable = true)
    private void discman$snow(BlockState state, Vec3d multiplier, CallbackInfo ci) {
        if ((Object) this instanceof PlayerEntity p && state.isOf(Blocks.POWDER_SNOW) && Skills.disc(p) == Skills2.DIAMOND)
            ci.cancel();
    }

    /** During the netherite Y move, mobs and players do not physically block the caster. */
    @Inject(method = "collidesWith", at = @At("HEAD"), cancellable = true)
    private void discman$phaseThrough(Entity other, CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (!self.world.isClient && ((self instanceof PlayerEntity selfCaster && Skills.isPhasing(selfCaster) && other instanceof net.minecraft.entity.LivingEntity)
                || (other instanceof PlayerEntity otherCaster && Skills.isPhasing(otherCaster) && self instanceof net.minecraft.entity.LivingEntity))) {
            cir.setReturnValue(false);
        }
    }
}
