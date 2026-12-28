package discman;

import net.minecraft.util.Identifier;

/** Пары ресурсов GeckoLib для видимых частей способностей. */
public enum AbilityModel {
    LIGHTNING("lightning", false),
    BALL_LIGHTNING("ball_lightning", true),
    SPECTRAL_BEAM("spectral_beam", true),
    COPPER_CHARGE("copper_charge", false),
    AMETHYST_FOCUS("amethyst_focus", false),
    GOLD_THRONE("gold_throne", false),
    MIDAS_HAND("midas_hand", false),
    WATER_SLASH("water_slash", false),
    ICE_SHARD("ice_shard", true),
    ICE_WAVE("ice_wave", false),
    WIND_CREEPER("wind_creeper", true),
    MAGMA_POOL("magma_pool", true),
    MAGMA_FORM("magma_form", true),
    MAGMA_CURRENT("magma_current", true),
    FIRE_BREATH("fire_breath", true),
    EMERALD_SIGIL("emerald_sigil", true),
    STORM_SHIP("storm_ship", false),
    ICE_PALACE("ice_palace", false),
    FALLING_SUN("falling_sun", true),
    SOLAR_IMPACT("solar_impact", false),
    COPPER_DASH("copper_dash", false);

    public final Identifier geometry, texture, animation;
    public final String clip;
    final boolean loop;

    AbilityModel(String name, boolean loop) {
        this.loop = loop;
        geometry = new Identifier("discman", "geo/abilities/" + name + ".geo.json");
        texture = new Identifier("discman", "textures/entity/abilities/" + name + ".png");
        animation = new Identifier("discman", "animations/abilities/" + name + ".animation.json");
        clip = "animation." + name + ".cast";
    }

    public static AbilityModel of(int kind) {
        return switch (kind) {
            case FxEntity.BOLT -> LIGHTNING;
            case FxEntity.ORB -> BALL_LIGHTNING;
            case FxEntity.BEAM, FxEntity.BIG_BEAM -> SPECTRAL_BEAM;
            case FxEntity.COPPER -> COPPER_CHARGE;
            case FxEntity.AMETHYST -> AMETHYST_FOCUS;
            case FxEntity.GOLD -> GOLD_THRONE;
            case FxEntity.MIDAS_HAND -> MIDAS_HAND;
            case FxEntity.SLASH -> WATER_SLASH;
            case FxEntity.SHARD -> ICE_SHARD;
            case FxEntity.ICEWAVE -> ICE_WAVE;
            case FxEntity.CREEPER -> WIND_CREEPER;
            case FxEntity.PUDDLE -> MAGMA_POOL;
            case FxEntity.MAGMA -> MAGMA_FORM;
            case FxEntity.MAGMA_TRAIL -> MAGMA_CURRENT;
            case FxEntity.BREATH -> FIRE_BREATH;
            case FxEntity.EMERALD_STAGE -> EMERALD_SIGIL;
            case FxEntity.LAPIS_STAGE -> STORM_SHIP;
            case FxEntity.DIAMOND_STAGE -> ICE_PALACE;
            case FxEntity.NETHER_STAGE -> FALLING_SUN;
            case FxEntity.SOLAR_IMPACT -> SOLAR_IMPACT;
            case FxEntity.COPPER_DASH -> COPPER_DASH;
            default -> null;
        };
    }
}
