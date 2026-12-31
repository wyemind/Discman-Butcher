package discman;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ScreenHandlerRegistry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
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
    public static final int START = 0, DATA = 1, STOP = 2, MAX_BYTES = 10_000_000, CHUNK = 30_000;

    /** Идентификаторы дисков и их основные цвета. */
    public static final String[] DISCS = {"amethyst", "diamond", "copper", "gold", "netherite", "lapis", "emerald"};
    public static final int[] COLORS = {0xA45CE8, 0x45E6E0, 0xE07A4A, 0xFFD23C, 0x6B5A66, 0x2E5BE0, 0x2FE06A};
    private static final String DISC_PREFIX = "discman:disc_";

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
            } else if (user instanceof ServerPlayerEntity player) SawAudio.control(player, stack);
            return TypedActionResult.consume(stack);
        }
    };

    public static int discIndex(Item item) {
        for (int i = 0; i < DISC_ITEMS.length; i++) if (DISC_ITEMS[i] == item) return i;
        return -1;
    }

    static int discIndex(NbtCompound stack) {
        if (stack == null || stack.getByte("Count") <= 0) return -1;
        String id = stack.getString("id");
        if (!id.startsWith(DISC_PREFIX)) return -1;
        for (int i = 0; i < DISCS.length; i++) if (id.length() == DISC_PREFIX.length() + DISCS[i].length()
                && id.endsWith(DISCS[i])) return i;
        return -1;
    }

    static ItemStack readDisc(NbtCompound stack) {
        if (discIndex(stack) < 0) return ItemStack.EMPTY;
        ItemStack disc = ItemStack.fromNbt(stack);
        disc.setCount(1);
        return disc;
    }

    static void writeDisc(ItemStack saw, ItemStack disc) {
        if (disc.isEmpty()) saw.removeSubNbt("Disc");
        else saw.setSubNbt("Disc", disc.writeNbt(new NbtCompound()));
    }
    /** Номер вставленного диска или -1. */
    public static int inserted(ItemStack saw) {
        return discIndex(saw.getSubNbt("Disc"));
    }

    public static final EntityType<FxEntity> FX = Registry.register(Registry.ENTITY_TYPE, new Identifier("discman", "fx"),
            FabricEntityTypeBuilder.create(SpawnGroup.MISC, FxEntity::new)
                    .dimensions(EntityDimensions.fixed(0.5f, 0.5f)).trackRangeBlocks(128).trackedUpdateRate(1).build());

    public static final EntityType<GolemEntity> GOLEM = Registry.register(Registry.ENTITY_TYPE,
            new Identifier("discman", "golem"), FabricEntityTypeBuilder.create(SpawnGroup.MISC, GolemEntity::new)
                    .dimensions(EntityDimensions.fixed(2.0f, 2.8f)).build());

    @Override
    public void onInitialize() {
        software.bernie.geckolib3.GeckoLib.initialize();
        FabricDefaultAttributeRegistry.register(FX, FxEntity.attributes());
        FabricDefaultAttributeRegistry.register(GOLEM, GolemEntity.attributes());
        Skills.register();
        GoldStatue.register();
        PassiveArmor.register();
        for (int i = 0; i < DISCS.length; i++) {
            DISC_ITEMS[i] = new DiscRecordItem(new Item.Settings().group(ItemGroup.MISC).maxCount(1));
            Registry.register(Registry.ITEM, new Identifier("discman", "disc_" + DISCS[i]), DISC_ITEMS[i]);
        }
        Registry.register(Registry.ITEM, new Identifier("discman", "discman_butcher"), ITEM);
        DiscArmor.register();
        DiscDevices.register();
        PalaceTrials.register();
        RecordAbilities.register();
        HANDLER = ScreenHandlerRegistry.registerSimple(new Identifier("discman", "disc"), DiscHandler::new);
        ServerPlayNetworking.registerGlobalReceiver(SAW, (server, player, handler, buf, sender) ->
                server.execute(() -> saw(player)));
        SawAudio.register();
    }

    private static void saw(ServerPlayerEntity p) {
        if (!p.getMainHandStack().isOf(ITEM) || p.isSpectator() || GoldStatue.active(p)) return;
        if (Skills.bigBeam(p)) return;
        Vec3d eye = p.getEyePos(), look = p.getRotationVector();
        for (LivingEntity e : p.getWorld().getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(4),
                x -> x != p && x.isAlive() && !(x instanceof FxEntity))) {
            Vec3d to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() > 4 || to.normalize().dotProduct(look) < 0.6 || !p.canSee(e)) continue;
            if (PassiveArmor.strike(p, e, DamageSource.player(p), 6 * Skills.boost(p))) {
                Skills.sawEffect(p, e);
            }
        }
        p.world.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLOCK_GRINDSTONE_USE,
                p.getSoundCategory(), 0.7f, 1.6f);
    }
}
