package discman;

import java.util.UUID;
import net.minecraft.block.Blocks;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public final class DiscPassives {
    private static final UUID ICE_SPEED = UUID.fromString("4162ba94-96d1-489a-9b25-32c90ce4ad3a");
    private static final int NO_EFFECT = -1;

    private DiscPassives() {}

    public static int level(PlayerEntity player, StatusEffect effect) {
        if (player.isSpectator() || !player.isAlive()) return NO_EFFECT;
        if (effect == StatusEffects.FIRE_RESISTANCE) return DiscArmor.hasPassive(player, Skills2.NETHERITE) ? 0 : NO_EFFECT;
        if (effect == StatusEffects.HERO_OF_THE_VILLAGE) return DiscArmor.hasPassive(player, Skills2.EMERALD) ? 1 : NO_EFFECT;
        if (effect == StatusEffects.WATER_BREATHING || effect == StatusEffects.NIGHT_VISION || effect == StatusEffects.DOLPHINS_GRACE)
            return player.isSubmergedInWater() && DiscArmor.hasPassive(player, Skills2.LAPIS) ? 0 : NO_EFFECT;
        return NO_EFFECT;
    }

    /** Manage the ice attribute independently of potions from other sources. */
    static void tick(ServerPlayerEntity player) {
        double amount = 0;
        if (!player.isSpectator() && player.isAlive() && DiscArmor.hasPassive(player, Skills2.DIAMOND)) {
            player.setFrozenTicks(0);
            var ground = player.world.getBlockState(new BlockPos(player.getX(), player.getY() - .2, player.getZ()));
            if (ground.isOf(Blocks.ICE) || ground.isOf(Blocks.PACKED_ICE) || ground.isOf(Blocks.BLUE_ICE)) {
                StatusEffectInstance speed = player.getStatusEffect(StatusEffects.SPEED);
                double existing = speed == null ? 0 : .2 * (speed.getAmplifier() + 1);
                amount = Math.max(0, 1.6 / (1 + existing) - 1);
            }
        }
        EntityAttributeInstance attribute = player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (attribute == null) return;
        EntityAttributeModifier previous = attribute.getModifier(ICE_SPEED);
        if (previous != null && previous.getValue() == amount) return;
        if (previous != null) attribute.removeModifier(ICE_SPEED);
        if (amount > 0) attribute.addTemporaryModifier(new EntityAttributeModifier(ICE_SPEED,
                "Discman ice speed", amount, EntityAttributeModifier.Operation.MULTIPLY_TOTAL));
    }
}
