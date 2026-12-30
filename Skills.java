package discman;

import java.util.*;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.LiteralText;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;

/** Способности дисков. Y: приём, U: ульта. */
public final class Skills {
    public static final Identifier KEY = new Identifier("discman", "skill");
    public static final Identifier CINE = new Identifier("discman", "cine");
    private static final int MIDAS_WINDUP = 77;
    public static final int MIDAS_IMPACT_AGE = 93;
    private static final int MIDAS_IMPACT = MIDAS_WINDUP + MIDAS_IMPACT_AGE;
    public static final int COPPER = 2, AMETHYST = 0, GOLD = 3; // номера в Discman.DISCS

    static class Cast {
        int kind, t;
        LivingEntity target;
        Vec3d start;
        float yaw, pitch;
        FxEntity fx, prop;
        Vec3d foeStart, foeBack, trailEnd;
        ServerWorld world;
        GolemEntity golem;
        CopperRicochet ricochet;
        SawGrapple grapple;
        int dischargeAt;
    }
    private static final Map<UUID, Cast> CASTS = new HashMap<>();
    private static final Map<String, Integer> COOLDOWN = new HashMap<>();

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(KEY, (server, player, handler, buf, sender) -> {
            int key = buf.readInt();
            server.execute(() -> use(player, key));
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                Cast c = CASTS.get(p.getUuid());
                if (c != null) tick(p, c);
                DiscPassives.tick(p);
                PassiveArmor.tick(p);
            }
        });
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            Cast cast = CASTS.get(handler.player.getUuid());
            if (cast != null && cast.grapple != null) end(handler.player);
        });
        // золото: пассивная добыча
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, killer, killed) -> {
            if (!(killer instanceof PlayerEntity p) || killed instanceof PlayerEntity || !DiscArmor.hasPassive(p, GOLD)) return;
            float roll = world.random.nextFloat();
            if (roll < 0.10f) killed.dropStack(new ItemStack(Items.GOLD_INGOT));
            if (world.random.nextFloat() < 0.22f) killed.dropStack(new ItemStack(Items.GOLD_NUGGET, 2));
        });
    }

    public static int disc(PlayerEntity p) {
        return p.getMainHandStack().isOf(Discman.ITEM) ? Discman.inserted(p.getMainHandStack()) : -1;
    }

    /** Во время грозы и дождя медный диск вдвое сильнее. */
    public static float boost(PlayerEntity p) {
        return (p.world.isRaining() && DiscArmor.hasPassive(p, COPPER)
                || p.isSubmergedInWater() && DiscArmor.hasPassive(p, Skills2.LAPIS)) ? 2 : 1;
    }

    /** Эффекты пиления по цели. */
    public static void sawEffect(ServerPlayerEntity p, LivingEntity e) {
        ServerWorld w = p.getWorld();
        Vec3d at = e.getPos().add(0, e.getHeight() / 2, 0);
        int disc = disc(p);
        if (sawFinish(p, e, disc)) return;
        Skills2.sawEffect(p, disc, at);
        if (disc == COPPER) {
            copperSawEffect(p, e);
            return;
        } else if (disc == GOLD) {
            particles(w, new ItemStackParticleEffect(ParticleTypes.ITEM, new ItemStack(Items.GOLD_NUGGET)), at, 14, 0.4);
        }
        for (int i = 0; i < 10; i++) {
            float h = p.getRandom().nextFloat();
            float[] c = disc == AMETHYST ? new float[]{0.7f + h * 0.3f, 0.6f + (1 - h) * 0.4f, 1f}
                    : new float[]{Math.abs(h * 6 - 3) - 1, 2 - Math.abs(h * 6 - 2), 2 - Math.abs(h * 6 - 4)};
            for (int k = 0; k < 3; k++) c[k] = Math.max(0, Math.min(1, c[k]));
            particles(w, new DustParticleEffect(new Vec3f(c[0], c[1], c[2]), 1.2f),
                    at.add(p.getRandom().nextGaussian() * 0.4, p.getRandom().nextGaussian() * 0.4,
                            p.getRandom().nextGaussian() * 0.4), 1, 0);
        }
    }

    public static boolean sawFinish(ServerPlayerEntity player, LivingEntity target, int disc) {
        if (target.isAlive() || disc < 0) return false;
        if (disc == COPPER) {
            copperSawEffect(player, target);
        } else {
            float height = Math.max(.45f, target.getHeight());
            FxEntity finish = fx(player, FxEntity.DISC_FINISH, target.getPos().add(0, height * .42, 0), -1, 26);
            finish.aim(player.getYaw(), 0, height);
            finish.style(disc);
            SoundEvent sound = switch (disc) {
                case AMETHYST -> SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
                case Skills2.DIAMOND -> SoundEvents.BLOCK_GLASS_BREAK;
                case GOLD -> SoundEvents.BLOCK_BELL_USE;
                case Skills2.NETHERITE -> SoundEvents.ITEM_FIRECHARGE_USE;
                case Skills2.LAPIS -> SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED;
                default -> SoundEvents.BLOCK_AZALEA_LEAVES_BREAK;
            };
            Vec3d at = finish.getPos();
            player.getWorld().playSound(null, at.x, at.y, at.z, sound, player.getSoundCategory(), .75f, 1.15f);
        }
        return true;
    }

    public static void copperSawEffect(ServerPlayerEntity player, LivingEntity target) {
        boolean finish = !target.isAlive();
        float height = target.getHeight();
        Vec3d at = target.getPos().add(0, height * .52, 0);
        Vec3d direction = at.subtract(player.getEyePos());
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        float scaledHeight = Math.max(.45f, height);
        fx(player, finish ? FxEntity.COPPER_FINISH : FxEntity.COPPER_CONTACT,
                at, target.getId(), finish ? 19 : 9).aim(yaw, 0, scaledHeight);
        if (finish) player.getWorld().playSound(null, at.x, at.y, at.z, SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT,
                player.getSoundCategory(), .60f, 1.35f);
    }

    private static void use(ServerPlayerEntity p, int key) {
        if (GoldStatue.active(p)) return;
        int disc = disc(p);
        if (p.getVehicle() instanceof GolemEntity golem) { golem.command(key); return; }
        if (key == 6 && DiscArmor.hasPassive(p, Skills2.NETHERITE)) {
            PassiveArmor.jump(p);
            return;
        }
        if (!p.isAlive() || p.isSpectator() || CASTS.containsKey(p.getUuid())) return;
        if (key == SawGrapple.KEY) {
            if (SawGrapple.canStart(p) && ready(p, "grapple", 100)) {
                Cast cast = new Cast();
                cast.kind = FxEntity.SAW_GRAPPLE;
                cast.grapple = new SawGrapple(p, disc);
                cast.fx = cast.grapple.effect();
                CASTS.put(p.getUuid(), cast);
            }
            return;
        }
        if (disc < 0) return;
        if (disc == COPPER && key == 1) { if (ready(p, "dash", 160)) dash(p); }
        else if (disc == COPPER && key == 2) { if (ready(p, "orb", 500)) start(p, FxEntity.COPPER, null, CopperRicochet.DURATION); }
        else if (disc == AMETHYST && key == 1) { if (ready(p, "laser", 200)) start(p, FxEntity.BEAM, null, 0); }
        else if (disc == AMETHYST && key == 2) { if (ready(p, "spectrum", 700 + 300)) start(p, FxEntity.AMETHYST, null, 100); }
        else if (disc == GOLD && key == 1) {
            LivingEntity target = aimed(p, 14, .94, true);
            if (target == null) say(p, "Наведи прицел на врага");
            else if (ready(p, "gold_statue", GoldStatue.COOLDOWN)) {
                GoldStatue.apply(target);
                sound(p, SoundEvents.BLOCK_BELL_USE, 1.25f);
            }
        } else if (disc == GOLD && key == 2) {
            LivingEntity target = aimed(p);
            if (target == null) say(p, "Наведи прицел на врага");
            else if (ready(p, "fist", 900)) start(p, FxEntity.GOLD, target, 220);
        } else if (!Skills2.use(p, disc, key)) say(p, "У этого диска нет такой способности");
    }

    static boolean ready(ServerPlayerEntity p, String name, int ticks) {
        String key = p.getUuidAsString() + name;
        int now = p.getServer().getTicks(), at = COOLDOWN.getOrDefault(key, 0);
        if (now < at && at - now <= ticks) { say(p, "Перезарядка: " + ((at - now) / 20 + 1) + " с"); return false; }
        COOLDOWN.put(key, now + ticks);
        return true;
    }

    static void start(ServerPlayerEntity p, int kind, LivingEntity target, int cine) {
        Cast c = new Cast();
        c.kind = kind;
        c.world = p.getWorld();
        c.target = target;
        c.start = p.getPos();
        c.yaw = p.getYaw();
        c.pitch = p.getPitch();
        if (target != null) c.foeStart = c.foeBack = target.getPos();
        CASTS.put(p.getUuid(), c);
        if (kind == FxEntity.MAGMA) {
            sendCamera(p, kind, -1, 160);
            return;
        }
        if (cine == 0) return;
        // ульта: неуязвимость, декорации и кинокамера
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, cine + 30, 4, false, false));
        c.fx = fx(p, kind, kind == FxEntity.NETHER_STAGE ? c.foeStart : p.getPos(), target == null ? -1 : target.getId(), cine);
        c.fx.aim(c.yaw, 0, 0);
        sendCamera(p, kind, target == null ? -1 : target.getId(), cine);
    }

    private static void sendCamera(ServerPlayerEntity p, int kind, int target, int duration) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeInt(kind);
        buf.writeInt(p.getId());
        buf.writeInt(target);
        buf.writeInt(duration);
        ServerPlayNetworking.send(p, CINE, buf);
    }

    private static void tick(ServerPlayerEntity p, Cast c) {
        int t = ++c.t;
        if (c.grapple != null) {
            if (!c.grapple.tick(p, t)) end(p);
            return;
        }
        if (!p.isAlive() || c.world != p.world || t > 420 || c.target != null && c.target.world != p.world) { end(p); return; }
        ServerWorld w = p.getWorld();
        float power = boost(p);
        switch (c.kind) {
            case FxEntity.BEAM -> { // спектральный лазер
                if (t == 1) sound(p, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.8f);
                if (t == 8) c.fx = fx(p, FxEntity.BEAM, p.getEyePos(), -1, 20);
                if (c.fx != null) follow(p, c.fx, 24);
                if (t >= 8 && t % 4 == 0) ray(p, 24, 0.8, 6);
                if (t >= 28) end(p);
            }
            case FxEntity.COPPER -> {
                if (t <= CopperRicochet.RELEASE) hold(p, c, c.start);
                if (t % 10 == 1 && t < 46) sound(p, SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.5f + t / 40f);
                if (t == CopperRicochet.RELEASE) {
                    Vec3d launch = c.start.add(0, 4.2, 0);
                    c.ricochet = new CopperRicochet(p, launch, c.yaw);
                    c.prop = c.fx;
                    c.fx = null;
                    if (c.ricochet.hasTarget()) {
                        c.fx = fx(p, FxEntity.ORB, launch, -1, CopperRicochet.DURATION - t);
                        sound(p, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.4f);
                    } else {
                        fx(p, FxEntity.COPPER_FINISH, launch, -1, 12).aim(0, 0, 1);
                        say(p, "Нет видимой цели для разряда");
                        c.dischargeAt = t;
                    }
                }
                if (t > CopperRicochet.RELEASE && c.dischargeAt == 0 && !c.ricochet.tick(p, c.fx, power)) {
                    c.fx.discard();
                    c.dischargeAt = t;
                }
                if (t >= CopperRicochet.DURATION || (c.dischargeAt > 0 && t >= c.dischargeAt + 11)) end(p);
            }
            case FxEntity.AMETHYST -> { // 7 лучей, потом 10 секунд большой луч
                if (t <= 100) hold(p, c, c.start);
                if (t == 25 || t == 45 || t == 65) sound(p, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.5f + t / 60f);
                if (t == 101) {
                    say(p, "Держи ЛКМ: большой луч, 10 секунд");
                    c.fx = null;
                }
                if (t > 100 && c.fx != null) {
                    follow(p, c.fx, 32);
                    if (t % 5 == 0) ray(p, 32, 1.5, 7);
                    if (c.fx.isRemoved()) c.fx = null;
                }
                if (t >= 300) end(p);
            }
            case FxEntity.GOLD -> { // трон из золота и кулак с неба
                if (c.target.world != w) { end(p); return; }
                Vec3d d = c.target.getPos().subtract(c.start);
                float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90;
                double height = t < 60 ? t / 10.0 : t < 190 ? 6 : Math.max(0, 6 - (t - 190) / 4.0);
                move(p, c.start.add(0, height, 0), yaw);
                if (t == MIDAS_WINDUP) c.prop = fx(p, FxEntity.MIDAS_HAND, c.target.getPos(), c.target.getId(), 140);
                if (t <= MIDAS_IMPACT && c.prop != null && c.target.isAlive()) {
                    c.prop.setPosition(c.target.getX(), c.target.getY(), c.target.getZ());
                    c.prop.aim(yaw + 17, 0, 0);
                }
                if (t % 12 == 0 && t < 60) sound(p, SoundEvents.BLOCK_ANVIL_LAND, 0.6f);
                int assembly = t - MIDAS_WINDUP;
                if (assembly == 24 || assembly == 34 || assembly == 48 || assembly == 61 || assembly == 70) {
                    Vec3d at = c.target.getPos();
                    w.playSound(null, at.x, at.y, at.z, SoundEvents.BLOCK_CHAIN_PLACE,
                            p.getSoundCategory(), .75f, 1.53f - assembly * .009f);
                }
                if (t == MIDAS_IMPACT) {
                    Vec3d at = c.target.getPos();
                    Skills2.finish(p, c.target, 110);
                    for (LivingEntity e : targets(p, new Box(at, at).expand(4.5)))
                        if (e != c.target && !p.isTeammate(e)) hit(p, e, 45);
                    particles(w, ParticleTypes.EXPLOSION_EMITTER, at, 2, 1);
                    particles(w, new ItemStackParticleEffect(ParticleTypes.ITEM, new ItemStack(Items.GOLD_INGOT)),
                            at.add(0, 1, 0), 150, 1.8);
                    sound(p, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.6f);
                }
                if (t >= 220) end(p);
            }
            default -> Skills2.tick(p, c);
        }
    }

    /** ЛКМ во время 10 секунд аметистовой ульты. */
    public static boolean bigBeam(ServerPlayerEntity p) {
        Cast c = CASTS.get(p.getUuid());
        if (c == null || c.kind != FxEntity.AMETHYST || c.t <= 100) return false;
        if (c.fx == null) c.fx = fx(p, FxEntity.BIG_BEAM, p.getEyePos(), -1, 8);
        else c.fx.life = 8;
        return true;
    }

    private static void dash(ServerPlayerEntity p) {
        ServerWorld w = p.getWorld();
        Vec3d from = p.getPos(), dir = Vec3d.fromPolar(0, p.getYaw()), to = from;
        for (int i = 1; i <= 20; i++) {
            Vec3d next = from.add(dir.multiply(i * 0.5));
            if (!w.isSpaceEmpty(p, p.getBoundingBox().offset(next.subtract(from)))) break;
            to = next;
        }
        double distance = to.distanceTo(from);
        if (distance > 0.1) fx(p, FxEntity.COPPER_DASH, from.add(0, 0.7, 0), -1, 18)
                .aim(p.getYaw(), 0, (float) distance);
        int struck = 0;
        for (LivingEntity e : targets(p, new Box(from, to).expand(2.5))) {
            if (struck++ == 3) break;
            fx(p, FxEntity.DASH_STRIKE, e.getPos(), -1, 12);
            hit(p, e, 12 * boost(p));
        }
        for (int i = struck; i < 3; i++) fx(p, FxEntity.DASH_STRIKE, from.add(to.subtract(from).multiply((i + 1) / 4.0)), -1, 12);
        move(p, to, p.getYaw());
        sound(p, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.6f);
    }

    private static void follow(ServerPlayerEntity p, FxEntity fx, double range) {
        Vec3d eye = p.getEyePos();
        fx.setPosition(eye.x, eye.y - 0.35, eye.z);
        fx.aim(p.getYaw(), p.getPitch(), (float) range);
    }
    private static void ray(ServerPlayerEntity p, double range, double width, float damage) {
        Vec3d from = p.getEyePos(), to = from.add(p.getRotationVector().multiply(range));
        for (LivingEntity e : targets(p, new Box(from, to).expand(width)))
            if (e.getBoundingBox().expand(width).raycast(from, to).isPresent()) hit(p, e, damage);
    }
    static LivingEntity aimed(ServerPlayerEntity p) {
        return aimed(p, 32, .96, false);
    }

    private static LivingEntity aimed(ServerPlayerEntity p, double distance, double minimumDot, boolean hostileToCaster) {
        Vec3d eye = p.getEyePos(), look = p.getRotationVector();
        LivingEntity best = null;
        double score = minimumDot;
        for (LivingEntity e : targets(p, p.getBoundingBox().expand(distance))) {
            Vec3d offset = e.getBoundingBox().getCenter().subtract(eye);
            if (hostileToCaster && (offset.lengthSquared() > distance * distance || e.isSpectator() || p.isTeammate(e)
                    || e instanceof PlayerEntity player && (player.isCreative() || !p.shouldDamagePlayer(player)))) continue;
            double dot = offset.normalize().dotProduct(look);
            if (dot > score && p.canSee(e)) { score = dot; best = e; }
        }
        return best;
    }
    static List<LivingEntity> targets(PlayerEntity p, Box box) {
        return p.world.getEntitiesByClass(LivingEntity.class, box, e -> e != p && e.isAlive() && !(e instanceof FxEntity));
    }
    static FxEntity fx(ServerPlayerEntity p, int kind, Vec3d at, int target, int life) {
        FxEntity e = Discman.FX.create(p.world);
        e.set(kind, p.getId(), target, life);
        e.refreshPositionAndAngles(at.x, at.y, at.z, 0, 0);
        p.world.spawnEntity(e);
        return e;
    }
    private static void hold(ServerPlayerEntity p, Cast c, Vec3d at) { move(p, at, c.yaw); }
    static void move(ServerPlayerEntity p, Vec3d at, float yaw) {
        p.networkHandler.requestTeleport(at.x, at.y, at.z, yaw, 0);
        p.fallDistance = 0;
    }
    static void end(ServerPlayerEntity p) {
        Cast c = CASTS.remove(p.getUuid());
        if (c == null) return;
        if (c.fx != null) c.fx.discard();
        if (c.grapple != null) return;
        if (c.prop != null) c.prop.discard();
        if (c.kind == FxEntity.MAGMA || c.kind == FxEntity.COPPER) sendCamera(p, 0, -1, 0);
        if ((c.kind == FxEntity.GOLD || c.kind == FxEntity.LAPIS_STAGE || c.kind == FxEntity.NETHER_STAGE
                || c.kind == FxEntity.DIAMOND_STAGE) && p.isAlive() && p.world == c.world) move(p, c.start, c.yaw);
        if (c.target != null && c.foeBack != null && c.target.isAlive() && c.target.world == c.world && c.kind != FxEntity.GOLD)
            c.target.requestTeleport(c.foeBack.x, c.foeBack.y, c.foeBack.z);
        p.fallDistance = 0;
    }
    static void hit(ServerPlayerEntity p, LivingEntity e, float damage) {
        e.timeUntilRegen = 0;
        PassiveArmor.strike(p, e, DamageSource.player(p), damage);
    }
    static void say(ServerPlayerEntity p, String text) { p.sendMessage(new LiteralText(text), true); }
    static void sound(ServerPlayerEntity p, SoundEvent s, float pitch) {
        p.world.playSound(null, p.getX(), p.getY(), p.getZ(), s, p.getSoundCategory(), 1.6f, pitch);
    }
    static void particles(ServerWorld w, ParticleEffect fx, Vec3d at, int n, double spread) {
        w.spawnParticles(fx, at.x, at.y, at.z, n, spread, spread, spread, 0.05);
    }
    public static boolean isPhasing(PlayerEntity p) {
        if (p.world.isClient) {
            return !p.world.getEntitiesByClass(FxEntity.class, p.getBoundingBox().expand(3),
                    effect -> effect.kind() == FxEntity.MAGMA && effect.ownerId() == p.getId()).isEmpty();
        }
        Cast c = CASTS.get(p.getUuid());
        return c != null && c.kind == FxEntity.MAGMA;
    }

    static boolean isCasting(ServerPlayerEntity player) { return CASTS.containsKey(player.getUuid()); }
}
