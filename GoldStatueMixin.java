package discman.mixin;

import discman.GoldStatue;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class GoldStatueMixin {
    @ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float discman$gildedDamage(float amount) {
        return GoldStatue.active((LivingEntity) (Object) this) ? amount * GoldStatue.DAMAGE_MULTIPLIER : amount;
    }
}
