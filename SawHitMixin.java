package discman.mixin;

import discman.Discman;
import discman.GoldStatue;
import discman.PassiveArmor;
import discman.Skills;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class SawHitMixin {
    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void discman$gildedAttack(Entity target, CallbackInfo info) {
        if (GoldStatue.active((PlayerEntity) (Object) this)) info.cancel();
    }

    @Inject(method = "spawnSweepAttackParticles", at = @At("HEAD"), cancellable = true)
    private void discman$useDiscTrail(CallbackInfo info) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        if (player.getMainHandStack().isOf(Discman.ITEM)) info.cancel();
    }

    @Redirect(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/LivingEntity;damage(Lnet/minecraft/entity/damage/DamageSource;F)Z"))
    private boolean discman$discSweep(LivingEntity target, DamageSource source, float amount) {
        return discman$discHit(target, source, amount);
    }

    @Redirect(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;damage(Lnet/minecraft/entity/damage/DamageSource;F)Z"))
    private boolean discman$discHit(Entity target, DamageSource source, float amount) {
        if (!(target instanceof LivingEntity living) || target instanceof discman.FxEntity
                || !((Object) this instanceof ServerPlayerEntity player) || !player.getMainHandStack().isOf(Discman.ITEM))
            return target.damage(source, amount);
        boolean hit = PassiveArmor.strike(player, living, source, amount);
        int disc = Skills.disc(player);
        if (hit && !Skills.sawFinish(player, living, disc) && disc == Skills.COPPER) Skills.copperSawEffect(player, living);
        return hit;
    }
}
