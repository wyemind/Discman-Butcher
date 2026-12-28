package discman;

import java.util.*;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Лазурит, изумруд, алмаз, незерит. */
public final class Skills2 {
    public static final int DIAMOND = 1, NETHERITE = 4, LAPIS = 5, EMERALD = 6;
    private static final Set<String> HITS = new HashSet<>();

    private static boolean underwater(ServerPlayerEntity p) { return p.isSubmergedInWater(); }

    public static float boost(net.minecraft.entity.player.PlayerEntity p) {
        return Skills.disc(p) == LAPIS && p.isSubmergedInWater() ? 2 : 1;
    }

    public static void sawEffect(ServerPlayerEntity p, int disc, Vec3d at) {
        ServerWorld w = p.getWorld();
        if (disc == LAPIS) Skills.particles(w, ParticleTypes.SPLASH, at, 50, 0.5);
        if (disc == EMERALD) Skills.particles(w, ParticleTypes.HAPPY_VILLAGER, at, 14, 0.5);
        if (disc == DIAMOND) Skills.particles(w, ParticleTypes.SNOWFLAKE, at, 25, 0.4);
        if (disc == NETHERITE) {
            Skills.particles(w, ParticleTypes.FLAME, at, 20, 0.3);
            Skills.particles(w, ParticleTypes.SOUL_FIRE_FLAME, at, 8, 0.4);
        }
    }

    private static void effect(ServerPlayerEntity p, StatusEffect e, int ticks, int level) {
        p.addStatusEffect(new StatusEffectInstance(e, ticks, level, false, false));
    }

    /** Пассивки, пока диск в пиле и пила в руке. */
    public static void passive(ServerPlayerEntity p) {
        int disc = Skills.disc(p);
        if (p.age % 20 != 0 && disc != DIAMOND) return;
        if (disc == LAPIS && underwater(p)) {
            effect(p, StatusEffects.WATER_BREATHING, 400, 0);
            effect(p, StatusEffects.NIGHT_VISION, 400, 0);
            effect(p, StatusEffects.DOLPHINS_GRACE, 200, 0);
        }
        if (disc == EMERALD) effect(p, StatusEffects.HERO_OF_THE_VILLAGE, 40, 1); // скидки у жителей
        if (disc == NETHERITE) effect(p, StatusEffects.FIRE_RESISTANCE, 60, 0);
        if (disc == DIAMOND) {
            p.setFrozenTicks(0);
            var under = p.world.getBlockState(new BlockPos(p.getX(), p.getY() - 0.2, p.getZ()));
            if (under.isOf(Blocks.ICE) || under.isOf(Blocks.PACKED_ICE) || under.isOf(Blocks.BLUE_ICE))
                if (p.age % 10 == 0) effect(p, StatusEffects.SPEED, 30, 2);
        }
    }

    public static boolean use(ServerPlayerEntity p, int disc, int key) {
        if (disc == LAPIS && key == 1) { if (Skills.ready(p, "slash", 140)) Skills.start(p, FxEntity.SLASH, null, 0); return true; }
        if (disc == EMERALD && key == 1) {
            LivingEntity t = Skills.aimed(p);
            if (t == null) Skills.say(p, "Наведи прицел на врага");
            else if (Skills.ready(p, "creepers", 300)) for (int s : new int[]{-1, 1}) {
                Vec3d look = p.getRotationVector(), side = new Vec3d(-look.z, 0, look.x).normalize().multiply(s * 1.2);
                FxEntity c = Skills.fx(p, FxEntity.CREEPER, p.getPos().add(side), t.getId(), 160);
                c.homing = t;
            }
            return true;
        }
        if (disc == DIAMOND && key == 1) {
            if (Skills.ready(p, "crystals", 200)) Skills.start(p, FxEntity.ICEWAVE, null, 0);
            return true;
        }
        if (disc == DIAMOND && key == 3) {
            if (Skills.ready(p, "minigun", 300)) Skills.start(p, FxEntity.SHARD, null, 0);
            return true;
        }
        if (disc == NETHERITE && key == 1) {
            if (Skills.ready(p, "magma", 500)) Skills.start(p, FxEntity.MAGMA, null, 0);
            return true;
        }
        if (disc == NETHERITE && key == 3) {
            if (Skills.ready(p, "breath", 240)) Skills.start(p, FxEntity.BREATH, null, 0);
            return true;
        }
        if (key != 2) return false;
        if (disc == EMERALD) {
            if (Skills.ready(p, "golem", 2400)) Skills.start(p, FxEntity.EMERALD_STAGE, null, 130);
            return true;
        }
        if (disc == LAPIS || disc == DIAMOND || disc == NETHERITE) {
            LivingEntity t = Skills.aimed(p);
            if (t == null) Skills.say(p, "Наведи прицел на врага");
            else if (Skills.ready(p, "ult" + disc, 1200)) Skills.start(p, disc == LAPIS ? FxEntity.LAPIS_STAGE
                    : disc == DIAMOND ? FxEntity.DIAMOND_STAGE : FxEntity.NETHER_STAGE, t, disc == LAPIS ? 190 : disc == NETHERITE ? SolarDive.END : 230);
            return true;
        }
        return false;
    }

    static void tick(ServerPlayerEntity p, Skills.Cast c) {
        int t = c.t;
        ServerWorld w = p.getWorld();
        Vec3d look = Vec3d.fromPolar(0, c.yaw), side = new Vec3d(-look.z, 0, look.x);
        switch (c.kind) {
            case FxEntity.SLASH -> { // три водяных разреза
                if (t == 1 || t == 9 || t == 17) {
                    Vec3d dir = Vec3d.fromPolar(0, p.getYaw());
                    FxEntity s = Skills.fx(p, FxEntity.SLASH, p.getPos().add(dir.multiply(1.5)).add(0, 1.1, 0), -1, 16);
                    s.aim(p.getYaw(), 0, 0);
                    s.velocity = dir;
                    s.damage = 16 * boost(p);
                    Skills.sound(p, SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 1.2f);
                    p.swingHand(net.minecraft.util.Hand.MAIN_HAND, true);
                }
                if (t > 20) Skills.end(p);
            }
            case FxEntity.ICEWAVE -> { // кристаллы из земли, чем дальше, тем выше
                if (t == 1) {
                    FxEntity fx = Skills.fx(p, FxEntity.ICEWAVE, p.getPos(), -1, 50);
                    fx.aim(c.yaw, 0, 0);
                    Skills.sound(p, SoundEvents.BLOCK_GLASS_BREAK, 0.6f);
                }
                if (t <= 15 && t % 3 == 0) {
                    Vec3d at = c.start.add(look.multiply(t / 3.0 + 0.5));
                    for (LivingEntity e : Skills.targets(p, new Box(at, at).expand(2, 2.5, 2))) {
                        Skills.hit(p, e, 12);
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 3));
                        e.addVelocity(0, 0.4, 0);
                        e.velocityModified = true;
                    }
                }
                if (t > 16) Skills.end(p);
            }
            case FxEntity.SHARD -> { // ледяной миниган
                if (t % 2 == 0) {
                    Vec3d dir = p.getRotationVector().add(p.getRandom().nextGaussian() * 0.04,
                            p.getRandom().nextGaussian() * 0.04, p.getRandom().nextGaussian() * 0.04).normalize();
                    FxEntity s = Skills.fx(p, FxEntity.SHARD, p.getEyePos().add(dir).add(0, -0.35, 0), -1, 22);
                    s.aim((float) Math.toDegrees(Math.atan2(dir.z, dir.x)) - 90,
                            (float) -Math.toDegrees(Math.asin(dir.y)), 0);
                    s.velocity = dir.multiply(1.4);
                    s.damage = 5;
                    Skills.sound(p, SoundEvents.BLOCK_AMETHYST_BLOCK_HIT, 1.8f);
                    p.swingHand(net.minecraft.util.Hand.MAIN_HAND, true);
                }
                if (t >= 80) Skills.end(p);
            }
            case FxEntity.MAGMA -> { // лужа магмы: неуязвим и жжёт след
                if (t == 1) c.fx = Skills.fx(p, FxEntity.MAGMA, p.getPos(), -1, 162);
                if (c.fx != null) c.fx.setPosition(p.getX(), p.getY(), p.getZ());
                effect(p, StatusEffects.INVISIBILITY, 5, 0);
                effect(p, StatusEffects.RESISTANCE, 5, 4);
                effect(p, StatusEffects.SPEED, 5, 2);
                Vec3d now = p.getPos();
                if (c.trailEnd != null) {
                    Vec3d segment = now.subtract(c.trailEnd);
                    double distance = segment.length();
                    if (distance > 0.12 && distance < 8) {
                        FxEntity trail = Skills.fx(p, FxEntity.MAGMA_TRAIL, c.trailEnd, -1, 160);
                        trail.aim((float) Math.toDegrees(Math.atan2(segment.z, segment.x)) - 90,
                                (float) -Math.toDegrees(Math.asin(segment.y / distance)), (float) distance);
                        c.trailEnd = now;
                    } else if (distance >= 8) c.trailEnd = now;
                } else c.trailEnd = now;
                if (t % 4 == 0) Skills.fx(p, FxEntity.PUDDLE, now, -1, 160).damage = 5;
                Skills.particles(w, ParticleTypes.LAVA, p.getPos(), 1, 0.3);
                if (t >= 160) Skills.end(p);
            }
            case FxEntity.BREATH -> { // красное огненное дыхание
                Vec3d eye = p.getEyePos(), aim = p.getRotationVector();
                Vec3d mouth = eye.add(aim.multiply(0.35)).add(0, -0.22, 0);
                if (t == 1) c.fx = Skills.fx(p, FxEntity.BREATH, mouth, -1, 62);
                if (c.fx != null) {
                    c.fx.setPosition(mouth.x, mouth.y, mouth.z);
                    c.fx.aim(p.getYaw(), p.getPitch(), 6.5f);
                }
                if (t % 5 == 0) {
                    Skills.sound(p, SoundEvents.ITEM_FIRECHARGE_USE, 0.7f);
                    for (LivingEntity e : Skills.targets(p, p.getBoundingBox().expand(7))) {
                        Vec3d d = e.getBoundingBox().getCenter().subtract(eye);
                        if (d.length() < 7 && d.normalize().dotProduct(aim) > 0.75) {
                            Skills.hit(p, e, 9);
                            e.setOnFireFor(6);
                        }
                    }
                }
                if (t >= 60) Skills.end(p);
            }
            case FxEntity.EMERALD_STAGE -> { // сборка голема и посадка
                Skills.move(p, c.start, c.yaw);
                if (t % 12 == 0 && t < 96) Skills.sound(p, SoundEvents.BLOCK_ANVIL_LAND, 0.9f + t / 200f);
                if (t == 1) {
                    c.golem = Discman.GOLEM.create(w);
                    Vec3d at = c.start.add(look.multiply(3.5));
                    c.golem.refreshPositionAndAngles(at.x, at.y, at.z, c.yaw + 180, 0);
                    c.golem.setBodyYaw(c.yaw + 180);
                    c.golem.setHeadYaw(c.yaw + 180);
                    w.spawnEntity(c.golem);
                    c.golem.act(GolemEntity.BUILD, 128);
                }
                if (t == 128) {
                    GolemEntity g = c.golem;
                    Skills.end(p);
                    p.startRiding(g, true);
                    Skills.say(p, "ЛКМ: подбросить, G: прыжок с волной");
                }
            }
            case FxEntity.LAPIS_STAGE -> { // палуба, акулы и шторм
                Vec3d deck = c.start.add(0, 8, 0), foe = deck.add(look.multiply(5)), sea = c.start.add(look.multiply(13)).add(0, 4.4, 0);
                Skills.move(p, deck, c.yaw);
                Vec3d to = foe;
                if (t > 90 && t <= 130) {
                    double k = (t - 90) / 40.0;
                    to = foe.add(sea.subtract(foe).multiply(k)).add(0, Math.sin(k * Math.PI) * 4, 0);
                } else if (t > 130) to = sea.add(0, Math.sin(t * 0.3) * 0.25, 0);
                if (t >= 150 && t <= 155) {
                    double mouth = Math.sin((t - 150) * Math.PI / 5) * 0.62 - (t - 150) * 0.30;
                    to = sea.add(0, mouth, 0);
                }
                if (t <= 155) hold(c, to);
                if (t == 60) Skills.say(p, "Прыгай.");
                if (t % 50 == 5 && t < 140) Skills.sound(p, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1f);
                if (t == 155) {
                    finish(p, c.target, 180);
                    Skills.particles(w, ParticleTypes.SPLASH, sea.add(0, 1, 0), 150, 1.4);
                    Skills.sound(p, SoundEvents.ENTITY_EVOKER_FANGS_ATTACK, 0.55f);
                }
                if (t >= 190) Skills.end(p);
            }
            case FxEntity.DIAMOND_STAGE -> { // ледяной дворец и стул
                Vec3d far = c.start.add(look.multiply(12)), near = c.start.add(look.multiply(5));
                float away = c.yaw + 180;
                float face = t < 85 ? away : t < 180 ? c.yaw : away;
                double step = t < 80 ? 0 : t < 95 ? (t - 80) / 15.0 : t < 180 ? 1 : t < 195 ? 1 - (t - 180) / 15.0 : 0;
                Skills.move(p, c.start.add(side.multiply(1.4 * step)), face);
                hold(c, t < 75 ? far.add(near.subtract(far).multiply(t / 75.0)) : near);
                if (t == 85) Skills.sound(p, SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, 0.6f);
                if (t >= 110 && t <= 175 && t % 13 == 0) Skills.sound(p, SoundEvents.BLOCK_GLASS_PLACE, 0.5f + (t - 110) / 100f);
                if (t == 215) {
                    finish(p, c.target, 170);
                    Skills.particles(w, ParticleTypes.SNOWFLAKE, near.add(0, 1, 0), 250, 1.5);
                    Skills.sound(p, SoundEvents.BLOCK_GLASS_BREAK, 0.5f);
                }
                if (t >= 230) Skills.end(p);
            }
            case FxEntity.NETHER_STAGE -> {
                if (t < SolarDive.IMPACT) hold(c, c.foeStart);
                if (t >= SolarDive.MOUNT) {
                    float poseYaw = t < SolarDive.JUMP ? c.yaw : c.yaw - 37;
                    Skills.move(p, SolarDive.rider(c.foeStart, c.yaw, t), poseYaw);
                }
                else Skills.move(p, c.start, c.yaw);
                if (t == SolarDive.MOUNT) Skills.sound(p, SoundEvents.BLOCK_BEACON_ACTIVATE, 0.55f);
                if (t == SolarDive.DIVE) Skills.sound(p, SoundEvents.ENTITY_BLAZE_SHOOT, 0.58f);
                if (t == SolarDive.JUMP) Skills.sound(p, SoundEvents.ITEM_FIRECHARGE_USE, 1.25f);
                if (t == SolarDive.IMPACT) {
                    c.prop = Skills.fx(p, FxEntity.SOLAR_IMPACT, c.foeStart, -1, SolarDive.END - SolarDive.IMPACT);
                    c.prop.aim(c.yaw, 0, 0);
                    finish(p, c.target, 220);
                    for (LivingEntity foe : Skills.targets(p, new Box(c.foeStart, c.foeStart).expand(7))) {
                        if (foe != c.target && foe.squaredDistanceTo(c.foeStart) < 49
                                && !p.isTeammate(foe)) {
                            Skills.hit(p, foe, 45);
                            foe.setOnFireFor(5);
                        }
                    }
                    Skills.particles(w, ParticleTypes.EXPLOSION_EMITTER, c.foeStart, 2, 1.7);
                    Skills.particles(w, ParticleTypes.FLAME, c.foeStart.add(0, 1.4, 0), 90, 2.4);
                    w.playSound(null, c.foeStart.x, c.foeStart.y, c.foeStart.z,
                            SoundEvents.ENTITY_GENERIC_EXPLODE, p.getSoundCategory(), 3, 0.48f);
                }
                if (t >= SolarDive.END) Skills.end(p);
            }
            default -> Skills.end(p);
        }
    }

    static void finish(ServerPlayerEntity p, LivingEntity target, float damage) {
        if (target.isAlive()) Skills.hit(p, target, Math.max(damage, (target.getHealth() + target.getAbsorptionAmount()) * 4));
    }

    private static void hold(Skills.Cast c, Vec3d at) {
        if (!c.target.isAlive()) return;
        c.target.setVelocity(Vec3d.ZERO);
        c.target.fallDistance = 0;
        c.target.requestTeleport(at.x, at.y, at.z);
    }
}
