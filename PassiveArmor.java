package discman;

import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.tag.FluidTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

public final class PassiveArmor {
    public static final Identifier BEAT = new Identifier("discman", "copper_beat");
    public static final double JUMP_SPEED = .74;
    public static final int SHIELD = 0, GOLD = 4, WATER = 6, ICE = 11, HEAT = 16, JUMP = 26;
    private static final int SHIELD_TICKS = 240, WATER_TICKS = 3600;
    private static final int FROST_TICKS = 100, FROST_CONTACT_GRACE = 12;

    public interface Holder {
        PassiveArmor discman$passives();
        int discman$visual();
        void discman$visual(int bits);
        int discman$halo();
        void discman$halo(int signal);
    }

    private float shield;
    private int hits, shieldUntil, soakedUntil, wet, frost, heat, jumpUntil;
    private final EmeraldHalo emeraldHalo = new EmeraldHalo();
    private boolean jumped;
    private int copperBeat, lastBeat = -100, lastStrikeBeat;
    private UUID lastTarget, beatSource;
    private int frostContactGrace;

    /** Project the active passives onto the one disc whose visuals are shown. */
    public static int visual(PlayerEntity player) {
        return ((Holder) player).discman$visual() & visualMask(Skills.disc(player));
    }

    static int visualMask(int disc) {
        return switch (disc) {
            case Skills.AMETHYST -> 15 << SHIELD;
            case Skills.GOLD -> 3 << GOLD;
            case Skills2.LAPIS -> 31 << WATER;
            case Skills2.DIAMOND -> 31 << ICE;
            case Skills2.NETHERITE -> 31 << HEAT;
            default -> 0;
        };
    }

    public static int halo(PlayerEntity player) {
        return Skills.disc(player) == Skills2.EMERALD ? ((Holder) player).discman$halo() : 0;
    }

    public static int jumpPulse(PlayerEntity player) {
        return level(((Holder) player).discman$visual(), JUMP);
    }

    public static boolean hidesVanillaFire(PlayerEntity player) {
        return level(((Holder) player).discman$visual(), HEAT) > 0;
    }

    public static int level(int visual, int field) {
        return (visual >>> field) & (field == SHIELD ? 15 : field == GOLD ? 3 : field == JUMP ? 7 : 31);
    }

    private static PassiveArmor get(PlayerEntity player) { return ((Holder) player).discman$passives(); }

    static void register() {
        ServerPlayNetworking.registerGlobalReceiver(BEAT, (server, player, handler, buffer, sender) -> {
            server.execute(() -> {
                if (!player.isAlive() || player.isSpectator() || !DiscArmor.hasPassive(player, Skills.COPPER)) return;
                UUID source = SawAudio.playingSaw(player);
                if (source == null) return;
                PassiveArmor state = get(player);
                int tick = server.getTicks();
                if (tick - state.lastBeat < 4) return;
                if (!source.equals(state.beatSource)) state.lastTarget = null;
                state.beatSource = source;
                state.lastBeat = tick;
                state.copperBeat++;
            });
        });
    }

    /** The shield is a separate pool, consumed after armor and enchantments, before vanilla absorption. */
    public static float absorb(ServerPlayerEntity player, DamageSource source, float damage) {
        PassiveArmor state = get(player);
        if (damage <= 0 || source.isOutOfWorld() || state.shield <= 0 || !DiscArmor.hasPassive(player, Skills.AMETHYST)
                || player.getServer().getTicks() >= state.shieldUntil) return damage;
        float absorbed = Math.min(damage, state.shield);
        state.shield -= absorbed;
        return damage - absorbed;
    }

    public static boolean strike(ServerPlayerEntity player, LivingEntity target, DamageSource source, float amount) {
        if (target instanceof FxEntity) return target.damage(source, amount);
        PassiveArmor state = get(player);
        int tick = player.getServer().getTicks();
        boolean playing = DiscArmor.hasPassive(player, Skills.COPPER) && tick - state.lastBeat <= 40
                && state.beatSource != null && state.beatSource.equals(SawAudio.playingSaw(player));
        boolean repeat = playing && tick - state.lastBeat <= 3 && state.lastStrikeBeat == state.copperBeat - 1
                && target.getUuid().equals(state.lastTarget);
        boolean hit = target.damage(source, repeat ? amount * 1.2f : amount);
        if (!hit || amount <= 0) return hit;
        if (playing) {
            state.lastStrikeBeat = state.copperBeat;
            state.lastTarget = target.getUuid();
            if (repeat) player.playSound(SoundEvents.BLOCK_COPPER_HIT, .55f, 1.65f);
        }
        if (DiscArmor.hasPassive(player, Skills.AMETHYST) && state.shield < 10 && ++state.hits >= 4) {
            state.hits = 0;
            state.shield = Math.min(10, state.shield + 2);
            state.shieldUntil = tick + SHIELD_TICKS;
            player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, .5f, 1f + state.shield * .045f);
        }
        return true;
    }

    public static void trade(ServerPlayerEntity player) {
        if (DiscArmor.hasPassive(player, Skills2.EMERALD)) get(player).emeraldHalo.trade(player.getServer().getTicks());
    }

    static void jump(ServerPlayerEntity player) {
        PassiveArmor state = get(player);
        if (state.jumped || RecordAbilities.inverted(player) || !player.isAlive() || player.isOnGround() || player.hasVehicle() || player.isSpectator() || player.isFallFlying()
                || player.getAbilities().flying || player.isTouchingWater() || player.isInLava()) return;
        state.jumped = true;
        state.heat = Math.min(160, state.heat + 46);
        state.jumpUntil = player.getServer().getTicks() + 14;
        Skills.fx(player, FxEntity.NETHERITE_LEAP, player.getPos().add(0, .08, 0), -1, 21);
        player.setVelocity(player.getVelocity().x, JUMP_SPEED, player.getVelocity().z);
        player.fallDistance = 0;
        player.velocityModified = true;
        player.playSound(SoundEvents.ITEM_FIRECHARGE_USE, .7f, 1.25f);
    }

    public static boolean atSurface(PlayerEntity player, boolean lava) {
        if (!lava) {
            double edge = player.getWidth() * .43;
            double x = player.getX(), y = player.getY(), z = player.getZ();
            return hasWaterContact(player, x, y, z)
                    || hasWaterContact(player, x - edge, y, z - edge)
                    || hasWaterContact(player, x - edge, y, z + edge)
                    || hasWaterContact(player, x + edge, y, z - edge)
                    || hasWaterContact(player, x + edge, y, z + edge);
        }
        BlockPos at = new BlockPos(player.getX(), player.getY() - .16, player.getZ());
        var fluid = player.world.getFluidState(at);
        if (!fluid.isIn(FluidTags.LAVA) || !player.world.getFluidState(at.up()).isEmpty()) return false;
        return Math.abs(player.getY() - at.getY() - fluid.getHeight(player.world, at)) < .24;
    }

    private static boolean hasWaterContact(PlayerEntity player, double x, double feet, double z) {
        double surface = waterSurface(player, x, z);
        return Math.abs(feet - surface) <= .34;
    }

    public static double waterSurface(PlayerEntity player, double x, double z) {
        double feet = player.getY();
        int bottom = MathHelper.floor(feet - .42);
        for (int y = MathHelper.floor(feet + .08); y >= bottom; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            var fluid = player.world.getFluidState(pos);
            if (fluid.isIn(FluidTags.WATER) && !player.world.getFluidState(pos.up()).isIn(FluidTags.WATER))
                return y + fluid.getHeight(player.world, pos);
        }
        return Double.NaN;
    }

    static void tick(ServerPlayerEntity player) {
        Holder holder = (Holder) player;
        PassiveArmor state = get(player);
        if (!player.isAlive() || player.isSpectator()) {
            state.shield = 0;
            state.hits = state.wet = state.frost = state.heat = state.frostContactGrace = 0;
            state.soakedUntil = state.jumpUntil = 0;
            state.jumped = false;
            state.lastTarget = null;
            holder.discman$visual(0);
            holder.discman$halo(state.emeraldHalo.tick(false, 0));
            return;
        }
        int now = player.getServer().getTicks();
        if (!DiscArmor.hasPassive(player, Skills.AMETHYST)) {
            state.shield = 0;
            state.hits = 0;
        } else if (now >= state.shieldUntil) state.shield = 0;
        if (player.isOnGround() || player.isInLava()) state.jumped = false;

        boolean lapis = DiscArmor.hasPassive(player, Skills2.LAPIS);
        if (lapis && player.isSubmergedInWater()) state.soakedUntil = now + WATER_TICKS;
        if (!lapis) state.soakedUntil = 0;
        int wetTarget = lapis ? Math.min(31, Math.max(0, (state.soakedUntil - now + 2) / 3)) : 0;
        state.wet += Integer.compare(wetTarget, state.wet);

        boolean diamond = DiscArmor.hasPassive(player, Skills2.DIAMOND);
        if (!diamond) {
            state.frost = state.frostContactGrace = 0;
        } else if (!player.isSneaking() && !player.hasVehicle() && !player.getAbilities().flying
                && atSurface(player, false)) {
            state.frost = Math.min(FROST_TICKS, state.frost + 1);
            state.frostContactGrace = FROST_CONTACT_GRACE;
        } else if (state.frostContactGrace > 0) {
            state.frostContactGrace--;
        } else {
            state.frost = Math.max(0, state.frost - 1);
        }
        boolean netherite = DiscArmor.hasPassive(player, Skills2.NETHERITE);
        if (!netherite) state.heat = state.jumpUntil = 0;
        else if (player.isInLava() || atSurface(player, true)) state.heat = Math.min(160, state.heat + 2);
        else if (now % 5 == 0) state.heat = Math.max(0, state.heat - 1);

        boolean emerald = DiscArmor.hasPassive(player, Skills2.EMERALD);
        holder.discman$halo(state.emeraldHalo.tick(emerald, now));

        int gold = 0;
        if (DiscArmor.hasPassive(player, Skills.GOLD)) {
            ItemStack armor = DiscArmor.chest(player);
            int ingots = player.getInventory().count(Items.GOLD_INGOT) + DiscArmor.countStored(armor, Items.GOLD_INGOT);
            int nuggets = player.getInventory().count(Items.GOLD_NUGGET) + DiscArmor.countStored(armor, Items.GOLD_NUGGET);
            gold = ingots >= 6 ? 3 : ingots >= 3 ? 2 : ingots >= 1 || nuggets >= 3 ? 1 : 0;
        }
        int displayedShield = (int) Math.ceil(state.shield);
        int trail = Math.max(0, (state.jumpUntil - now + 1) / 2);
        int ice = (state.frost * 31 + FROST_TICKS - 1) / FROST_TICKS;
        holder.discman$visual(displayedShield | gold << GOLD | state.wet << WATER | ice << ICE
                | (state.heat * 31 / 160) << HEAT | trail << JUMP);
    }
}
