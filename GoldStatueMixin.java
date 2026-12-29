package discman.mixin;

import discman.GoldStatue;
import discman.DiscArmor;
import discman.Skills;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityStatusEffectS2CPacket;
import net.minecraft.network.packet.s2c.play.RemoveEntityStatusEffectS2CPacket;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class GoldStatueMixin {
    @ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float discman$modifyDamage(float amount, DamageSource source, float incoming) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (source.isProjectile() && entity instanceof PlayerEntity player && DiscArmor.hasPassive(player, Skills.AMETHYST))
            amount *= .75f;
        return GoldStatue.active(entity) ? amount * GoldStatue.DAMAGE_MULTIPLIER : amount;
    }

    @Inject(method = "onStatusEffectApplied", at = @At("TAIL"))
    private void discman$showStatue(StatusEffectInstance effect, Entity source, CallbackInfo info) {
        discman$syncStatue(effect);
    }

    @Inject(method = "onStatusEffectUpgraded", at = @At("TAIL"))
    private void discman$refreshStatue(StatusEffectInstance effect, boolean reapply, Entity source, CallbackInfo info) {
        discman$syncStatue(effect);
    }

    @Unique
    private void discman$syncStatue(StatusEffectInstance effect) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (GoldStatue.isStatueEffect(effect) && entity.world instanceof ServerWorld world)
            world.getChunkManager().sendToOtherNearbyPlayers(entity, new EntityStatusEffectS2CPacket(entity.getId(), effect));
    }

    @Inject(method = "onStatusEffectRemoved", at = @At("TAIL"))
    private void discman$hideStatue(StatusEffectInstance effect, CallbackInfo info) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (GoldStatue.isStatueEffect(effect) && entity.world instanceof ServerWorld world)
            world.getChunkManager().sendToOtherNearbyPlayers(entity,
                    new RemoveEntityStatusEffectS2CPacket(entity.getId(), effect.getEffectType()));
    }
}
