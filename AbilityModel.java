package discman;

import net.minecraft.util.Identifier;

/** Пары ресурсов GeckoLib для видимых частей способностей. */
public enum AbilityModel {
    LIGHTNING("lightning", false),
    AMETHYST_FOCUS("amethyst_focus", false),
    GOLD_THRONE("gold_throne", false),
    MIDAS_HAND("midas_hand", false),
    WATER_SLASH("water_slash", false),
    WIND_CREEPER("wind_creeper", true),
    EMERALD_SIGIL("emerald_sigil", true),
    STORM_SHIP("storm_ship", false),
    ICE_PALACE("ice_palace", false),
    SOLAR_IMPACT("solar_impact", false);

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
            case FxEntity.AMETHYST -> AMETHYST_FOCUS;
            case FxEntity.GOLD -> GOLD_THRONE;
            case FxEntity.MIDAS_HAND -> MIDAS_HAND;
            case FxEntity.SLASH -> WATER_SLASH;
            case FxEntity.CREEPER -> WIND_CREEPER;
            case FxEntity.EMERALD_STAGE -> EMERALD_SIGIL;
            case FxEntity.LAPIS_STAGE -> STORM_SHIP;
            case FxEntity.DIAMOND_STAGE -> ICE_PALACE;
            case FxEntity.SOLAR_IMPACT -> SOLAR_IMPACT;
            default -> null;
        };
    }
}
