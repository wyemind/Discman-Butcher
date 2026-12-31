package discman;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;

public final class GoldStatue {
    public static final int DURATION = 80, COOLDOWN = 240;
    public static final float DAMAGE_MULTIPLIER = 1.5f;
    private static final StatusEffect EFFECT = new StatusEffect(StatusEffectCategory.HARMFUL, 0xFFD567) {};

    private GoldStatue() {}

    static void register() {
        Registry.register(Registry.STATUS_EFFECT, new Identifier("discman", "gold_statue"), EFFECT);
    }

    static void apply(LivingEntity target) {
        target.setVelocity(0, 0, 0);
        target.velocityModified = true;
        target.addStatusEffect(new StatusEffectInstance(EFFECT, DURATION, 0, false, false, true));
    }

    public static boolean active(LivingEntity target) { return target.hasStatusEffect(EFFECT); }

    public static boolean isStatueEffect(StatusEffectInstance effect) { return effect.getEffectType() == EFFECT; }
}
