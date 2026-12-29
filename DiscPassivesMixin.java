package discman.mixin;

import discman.DiscPassives;
import discman.PassiveArmor;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class DiscPassivesMixin {
    @Inject(method = "applyEnchantmentsToDamage", at = @At("RETURN"), cancellable = true)
    private void discman$shield(DamageSource source, float amount, CallbackInfoReturnable<Float> result) {
        if ((Object) this instanceof ServerPlayerEntity player)
            result.setReturnValue(PassiveArmor.absorb(player, source, result.getReturnValue()));
    }

    // These sources read equipped discs directly so removing them never clears a real potion.
    @Inject(method = "hasStatusEffect", at = @At("RETURN"), cancellable = true)
    private void discman$poweredEffect(StatusEffect effect, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValue() && (Object) this instanceof PlayerEntity player && DiscPassives.level(player, effect) >= 0)
            result.setReturnValue(true);
    }

    @Inject(method = "getStatusEffect", at = @At("RETURN"), cancellable = true)
    private void discman$poweredEffectInstance(StatusEffect effect, CallbackInfoReturnable<StatusEffectInstance> result) {
        if (!((Object) this instanceof PlayerEntity player)) return;
        int level = DiscPassives.level(player, effect);
        if (level < 0) return;
        StatusEffectInstance original = result.getReturnValue();
        if (original == null || original.getAmplifier() < level || original.getAmplifier() == level && original.getDuration() <= 210)
            result.setReturnValue(new StatusEffectInstance(effect, 220, level, false, false, false));
    }
}
