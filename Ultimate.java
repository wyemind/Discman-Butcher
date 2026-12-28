package discman;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public enum Ultimate {
    GOLD("gold", "Царская печать", 900, 94, 58, 4.5, 64,
            ParticleTypes.WAX_ON, SoundEvents.BLOCK_ANVIL_LAND),
    DIAMOND("diamond", "Грань абсолютного холода", 1200, 100, 65, 3.8, 74,
            ParticleTypes.SNOWFLAKE, SoundEvents.BLOCK_GLASS_BREAK),
    LAPIS("lapis", "Левиафан глубин", 1200, 102, 62, 5.2, 55,
            ParticleTypes.SPLASH, SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED),
    NETHERITE("netherite", "Удар чёрной кузни", 1200, 106, 72, 5.5, 85,
            ParticleTypes.FLAME, SoundEvents.ENTITY_GENERIC_EXPLODE);

    private static final int FIRST_KIND = 19;
    public final String asset;
    private final String title;
    private final int cooldown;
    final int duration;
    public final int impact;
    private final double radius;
    private final float damage;
    private final ParticleEffect particle;
    private final SoundEvent strike;

    Ultimate(String asset, String title, int cooldown, int duration, int impact,
             double radius, float damage, ParticleEffect particle, SoundEvent strike) {
        this.asset = asset;
        this.title = title;
        this.cooldown = cooldown;
        this.duration = duration;
        this.impact = impact;
        this.radius = radius;
        this.damage = damage;
        this.particle = particle;
        this.strike = strike;
    }

    int kind() { return FIRST_KIND + ordinal(); }

    public static Ultimate fromKind(int kind) {
        int index = kind - FIRST_KIND;
        return index >= 0 && index < values().length ? values()[index] : null;
    }

    static boolean use(ServerPlayerEntity p, int disc, int key) {
        if (key != 2) return false;
        Ultimate ult = switch (disc) {
            case Skills.GOLD -> GOLD;
            case Skills2.DIAMOND -> DIAMOND;
            case Skills2.LAPIS -> LAPIS;
            case Skills2.NETHERITE -> NETHERITE;
            default -> null;
        };
        if (ult == null) return false;
        LivingEntity target = Skills.aimed(p);
        if (target == null) Skills.say(p, "Наведи прицел на врага");
        else if (Skills.ready(p, ult.asset + "_ultimate", ult.cooldown)) {
            Skills.start(p, ult.kind(), target, ult.duration);
            Skills.say(p, ult.title);
        }
        return true;
    }

    void tick(ServerPlayerEntity p, Skills.Cast cast) {
        Vec3d center = cast.foeStart;
        int t = cast.t;
        if (t == 1 || t == impact - 14) {
            Skills.sound(p, SoundEvents.BLOCK_BEACON_POWER_SELECT, t == 1 ? 0.65f : 1.35f);
        }
        if (t < impact && t % 5 == 1) {
            for (int i = 0; i < 32; i++) {
                double angle = i * Math.PI / 16 + t * 0.04;
                Vec3d point = center.add(Math.cos(angle) * radius, 0.15, Math.sin(angle) * radius);
                Skills.particles(p.getWorld(), particle, point, 1, 0.04);
            }
        }
        if (t == impact) {
            p.world.playSound(null, center.x, center.y, center.z, strike, p.getSoundCategory(), 2.2f, 0.8f);
            Skills.particles(p.getWorld(), particle, center.add(0, 1, 0), 110, radius / 3);
            Skills.particles(p.getWorld(), ParticleTypes.FLASH, center.add(0, 1, 0), 1, 0);
            for (LivingEntity foe : Skills.targets(p, new Box(center, center).expand(radius, 3, radius))) {
                Vec3d offset = foe.getPos().subtract(center);
                if (offset.horizontalLengthSquared() > radius * radius || !p.canSee(foe)
                        || p.isTeammate(foe)) continue;
                if (!foe.damage(net.minecraft.entity.damage.DamageSource.player(p), damage)) continue;
                switch (this) {
                    case GOLD -> foe.addVelocity(offset.normalize().x * 0.7, 0.45, offset.normalize().z * 0.7);
                    case DIAMOND -> foe.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 3), p);
                    case LAPIS -> foe.addVelocity(-offset.x * 0.16, 0.65, -offset.z * 0.16);
                    case NETHERITE -> foe.setOnFireFor(6);
                }
            }
        }
        if (t >= duration) Skills.end(p);
    }
}
