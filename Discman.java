package discman;

import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ScreenHandlerRegistry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.LiteralText;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.World;

/** Discman Butcher: пила-плеер. */
public class Discman implements ModInitializer {
    public static final Identifier SAW = new Identifier("discman", "saw");
    public static final Identifier AUDIO_UP = new Identifier("discman", "audio_up");
    public static final Identifier AUDIO_DOWN = new Identifier("discman", "audio_down");
    public static final Identifier SCORE = new Identifier("discman", "score");
    public static final int START = 0, DATA = 1, STOP = 2, MAX_BYTES = 10_000_000, CHUNK = 30_000;

    /** Клиент подставляет сюда плеер. */
    public static Consumer<ItemStack> CONTROL = stack -> {};

    /** id диска и его цвет. Способности добавим позже. */
    public static final String[] DISCS = {"amethyst", "diamond", "copper", "gold", "netherite", "lapis", "emerald"};
    public static final int[] COLORS = {0xA45CE8, 0x45E6E0, 0xE07A4A, 0xFFD23C, 0x6B5A66, 0x2E5BE0, 0x2FE06A};

    public static final Item[] DISC_ITEMS = new Item[DISCS.length];
    public static ScreenHandlerType<DiscHandler> HANDLER;

    public static final Item ITEM = new SwordItem(ToolMaterials.NETHERITE, 8, -2.4f,
            new Item.Settings().group(ItemGroup.COMBAT).fireproof()) {
        @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (hand != Hand.MAIN_HAND) return TypedActionResult.pass(stack);
            if (user.isSneaking()) { // меню диска
                if (!world.isClient) user.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                        (id, inv, p) -> new DiscHandler(id, inv), new LiteralText("Discman Butcher")));
            } else if (world.isClient) CONTROL.accept(stack);
            return TypedActionResult.consume(stack);
        }
    };

    public static int discIndex(Item item) {
        for (int i = 0; i < DISC_ITEMS.length; i++) if (DISC_ITEMS[i] == item) return i;
        return -1;
    }
    /** Номер вставленного диска или -1. */
    public static int inserted(ItemStack saw) {
        if (saw.getSubNbt("Disc") == null) return -1;
        return discIndex(ItemStack.fromNbt(saw.getSubNbt("Disc")).getItem());
    }

    public static final EntityType<FxEntity> FX = Registry.register(Registry.ENTITY_TYPE, new Identifier("discman", "fx"),
            FabricEntityTypeBuilder.create(SpawnGroup.MISC, FxEntity::new)
                    .dimensions(EntityDimensions.fixed(0.5f, 0.5f)).trackRangeBlocks(128).trackedUpdateRate(1).build());

    public static final EntityType<GolemEntity> GOLEM = Registry.register(Registry.ENTITY_TYPE,
            new Identifier("discman", "golem"), FabricEntityTypeBuilder.create(SpawnGroup.MISC, GolemEntity::new)
                    .dimensions(EntityDimensions.fixed(2.0f, 2.8f)).build());

    private static final Map<UUID, Set<UUID>> LISTENERS = new HashMap<>();
    private static final Map<UUID, SawScore> SAW_SCORES = new HashMap<>();

    /** Server-authoritative score and continuous target tracking for the saw HUD. */
    private static final class SawScore {
        int points, combo, bestCombo;
        int lastHitTick = -10000;
        int targetSince = -10000;
        UUID activeTarget;
    }
    private static final Map<UUID, Integer> SENT = new HashMap<>();

    @Override
    public void onInitialize() {
        software.bernie.geckolib3.GeckoLib.initialize();
        FabricDefaultAttributeRegistry.register(FX, FxEntity.attributes());
        FabricDefaultAttributeRegistry.register(GOLEM, GolemEntity.attributes());
        Skills.register();
        for (int i = 0; i < DISCS.length; i++) {
            DISC_ITEMS[i] = new Item(new Item.Settings().group(ItemGroup.MISC).maxCount(1));
            Registry.register(Registry.ITEM, new Identifier("discman", "disc_" + DISCS[i]), DISC_ITEMS[i]);
        }
        Registry.register(Registry.ITEM, new Identifier("discman", "discman_butcher"), ITEM);
        HANDLER = ScreenHandlerRegistry.registerSimple(new Identifier("discman", "disc"), DiscHandler::new);
        ServerPlayNetworking.registerGlobalReceiver(SAW, (server, player, handler, buf, sender) ->
                server.execute(() -> saw(player)));
        // музыка: сервер только пересылает её игрокам рядом, нигде не сохраняет
        ServerPlayNetworking.registerGlobalReceiver(AUDIO_UP, (server, player, handler, buf, sender) -> {
            int type = buf.readByte();
            int length = type == START ? buf.readInt() : 0;
            byte[] data = type == DATA ? buf.readByteArray(CHUNK) : new byte[0];
            server.execute(() -> relay(player, type, length, data));
        });
    }

    private static void relay(ServerPlayerEntity from, int type, int length, byte[] data) {
        UUID id = from.getUuid();
        if (type == START) {
            stopFor(from);
            if (length <= 0 || length > MAX_BYTES) return;
            Set<UUID> near = new HashSet<>();
            for (ServerPlayerEntity p : from.getWorld().getPlayers())
                if (p != from && p.distanceTo(from) < 64 && ServerPlayNetworking.canSend(p, AUDIO_DOWN)) near.add(p.getUuid());
            LISTENERS.put(id, near);
            SENT.put(id, 0);
        } else if (type == DATA) {
            int total = SENT.getOrDefault(id, 0) + data.length;
            if (total > MAX_BYTES) return;
            SENT.put(id, total);
        }
        for (UUID listener : LISTENERS.getOrDefault(id, Set.of())) {
            ServerPlayerEntity p = from.getServer().getPlayerManager().getPlayer(listener);
            if (p != null) send(p, id, type, length, data);
        }
        if (type == STOP) LISTENERS.remove(id);
    }
    private static void stopFor(ServerPlayerEntity from) {
        for (UUID listener : LISTENERS.getOrDefault(from.getUuid(), Set.of())) {
            ServerPlayerEntity p = from.getServer().getPlayerManager().getPlayer(listener);
            if (p != null) send(p, from.getUuid(), STOP, 0, new byte[0]);
        }
    }
    private static void send(ServerPlayerEntity to, UUID from, int type, int length, byte[] data) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeByte(type);
        buf.writeUuid(from);
        if (type == START) buf.writeInt(length);
        if (type == DATA) buf.writeByteArray(data);
        ServerPlayNetworking.send(to, AUDIO_DOWN, buf);
    }

    private static void saw(ServerPlayerEntity p) {
        if (!p.getMainHandStack().isOf(ITEM) || p.isSpectator()) return;
        if (Skills.bigBeam(p)) return;

        int now = p.getServer().getTicks();
        SawScore score = SAW_SCORES.computeIfAbsent(p.getUuid(), id -> new SawScore());
        if (now - score.lastHitTick > 40) {
            score.combo = 0;
            score.activeTarget = null;
        }

        Vec3d eye = p.getEyePos(), look = p.getRotationVector();
        for (LivingEntity e : p.getWorld().getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(4),
                x -> x != p && x.isAlive() && !(x instanceof FxEntity))) {
            Vec3d to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() > 4 || to.normalize().dotProduct(look) < 0.6 || !p.canSee(e)) continue;

            // The saw is a sustained weapon: each confirmed contact can score, not just the first hit.
            e.timeUntilRegen = 0;
            if (e.damage(DamageSource.player(p), 6 * Skills.boost(p))) {
                if (!e.getUuid().equals(score.activeTarget)) {
                    score.activeTarget = e.getUuid();
                    score.targetSince = now;
                }
                score.combo = now - score.lastHitTick <= 40 ? score.combo + 1 : 1;
                score.bestCombo = Math.max(score.bestCombo, score.combo);
                score.lastHitTick = now;

                int targetTicks = Math.max(0, now - score.targetSince);
                float multiplier = targetTicks >= 200 ? 1.2f : 1.0f;
                int comboBonus = Math.min(10, Math.max(0, (score.combo - 1) / 5));
                score.points += Math.round(10 * multiplier) + comboBonus;
                Skills.sawEffect(p, e);
            }
        }

        int targetTicks = score.activeTarget == null ? 0 : Math.max(0, now - score.targetSince);
        float multiplier = targetTicks >= 200 ? 1.2f : 1.0f;
        PacketByteBuf scoreBuf = PacketByteBufs.create();
        scoreBuf.writeInt(score.points);
        scoreBuf.writeInt(score.combo);
        scoreBuf.writeInt(score.bestCombo);
        scoreBuf.writeFloat(multiplier);
        scoreBuf.writeInt(targetTicks);
        ServerPlayNetworking.send(p, SCORE, scoreBuf);

        p.world.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLOCK_GRINDSTONE_USE,
                p.getSoundCategory(), 0.7f, 1.6f);
    }
}
