package discman.mixin;

import discman.Skills;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class MagmaCollisionMixin {
    @Inject(method = "pushAwayFrom", at = @At("HEAD"), cancellable = true)
    private void discman$skipMagmaPush(Entity other, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self instanceof LivingEntity && other instanceof LivingEntity
                && (phasing(self) || phasing(other))) ci.cancel();
    }

    private static boolean phasing(Entity entity) {
        return entity instanceof PlayerEntity player && Skills.isPhasing(player);
    }
}
