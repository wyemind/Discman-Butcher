package discman.mixin;

import discman.GoldStatue;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class StatueMovementMixin {
    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void discman$holdStatue(MovementType type, Vec3d movement, CallbackInfo info) {
        if ((Object) this instanceof LivingEntity entity && GoldStatue.active(entity)) {
            entity.setVelocity(Vec3d.ZERO);
            info.cancel();
        }
    }
}
