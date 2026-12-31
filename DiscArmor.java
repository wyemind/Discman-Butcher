package discman;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ScreenHandlerRegistry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterials;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.registry.Registry;
import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.manager.AnimationData;
import software.bernie.geckolib3.core.manager.AnimationFactory;
import software.bernie.geckolib3.util.GeckoLibUtil;

public final class DiscArmor extends ArmorItem implements IAnimatable {
    public static final Identifier CONTROL = new Identifier("discman", "armor_control");
    public static final int RECEIVERS = 2, SLOTS = 6, STORAGE_SLOTS = 12;
    private static final String STORAGE = "ArmorStorage";
    private static final String DISCS = "ArmorDiscs";
    private static final String[] SLOT_KEYS = {"Left", "Right", "Belt1", "Belt2", "Belt3", "Belt4"};
    public static final DiscArmor HELMET = new DiscArmor(EquipmentSlot.HEAD);
    public static final DiscArmor CHESTPLATE = new DiscArmor(EquipmentSlot.CHEST);
    public static final DiscArmor LEGGINGS = new DiscArmor(EquipmentSlot.LEGS);
    public static final DiscArmor BOOTS = new DiscArmor(EquipmentSlot.FEET);
    public static ScreenHandlerType<ArmorDiscHandler> HANDLER;

    private final AnimationFactory animations = GeckoLibUtil.createFactory(this);

    private DiscArmor(EquipmentSlot slot) {
        super(ArmorMaterials.NETHERITE, slot, new Item.Settings().group(ItemGroup.COMBAT).fireproof());
    }

    static void register() {
        Registry.register(Registry.ITEM, new Identifier("discman", "rhythm_helmet"), HELMET);
        Registry.register(Registry.ITEM, new Identifier("discman", "rhythm_chestplate"), CHESTPLATE);
        Registry.register(Registry.ITEM, new Identifier("discman", "rhythm_leggings"), LEGGINGS);
        Registry.register(Registry.ITEM, new Identifier("discman", "rhythm_boots"), BOOTS);
        HANDLER = ScreenHandlerRegistry.registerSimple(new Identifier("discman", "armor_discs"), ArmorDiscHandler::new);
        ServerPlayNetworking.registerGlobalReceiver(CONTROL, (server, player, handler, buffer, sender) -> {
            boolean open = buffer.readBoolean();
            server.execute(() -> control(player, open));
        });
    }

    public static ItemStack chest(PlayerEntity player) {
        return player.getEquippedStack(EquipmentSlot.CHEST);
    }

    static ItemStack read(ItemStack armor, int slot) {
        NbtCompound contents = armor.getSubNbt(DISCS);
        if (contents == null || !contents.contains(SLOT_KEYS[slot], NbtElement.COMPOUND_TYPE)) return ItemStack.EMPTY;
        return Discman.readDisc(contents.getCompound(SLOT_KEYS[slot]));
    }

    public static int disc(ItemStack armor, int slot) {
        NbtCompound contents = armor.getSubNbt(DISCS);
        return contents == null ? -1 : Discman.discIndex(contents.getCompound(SLOT_KEYS[slot]));
    }

    static void write(ItemStack armor, int slot, ItemStack disk) {
        if (disk.isEmpty()) {
            NbtCompound contents = armor.getSubNbt(DISCS);
            if (contents != null) {
                contents.remove(SLOT_KEYS[slot]);
                if (contents.isEmpty()) armor.removeSubNbt(DISCS);
            }
        } else {
            armor.getOrCreateSubNbt(DISCS).put(SLOT_KEYS[slot], disk.writeNbt(new NbtCompound()));
        }
    }

    static DefaultedList<ItemStack> readStorage(ItemStack armor) {
        DefaultedList<ItemStack> slots = DefaultedList.ofSize(STORAGE_SLOTS, ItemStack.EMPTY);
        NbtCompound storage = armor.getSubNbt(STORAGE);
        if (storage != null) Inventories.readNbt(storage, slots);
        return slots;
    }

    static void writeStorage(ItemStack armor, DefaultedList<ItemStack> slots) {
        NbtCompound storage = Inventories.writeNbt(new NbtCompound(), slots, false);
        if (storage.isEmpty()) armor.removeSubNbt(STORAGE);
        else armor.setSubNbt(STORAGE, storage);
    }

    static int countStored(ItemStack armor, Item item) {
        if (!armor.isOf(CHESTPLATE)) return 0;
        NbtCompound storage = armor.getSubNbt(STORAGE);
        if (storage == null) return 0;
        NbtList stacks = storage.getList("Items", NbtElement.COMPOUND_TYPE);
        String id = Registry.ITEM.getId(item).toString();
        int count = 0;
        for (int i = 0; i < stacks.size(); i++) {
            NbtCompound stack = stacks.getCompound(i);
            if ((stack.getByte("Slot") & 255) < STORAGE_SLOTS && id.equals(stack.getString("id")))
                count += Math.max(0, stack.getByte("Count"));
        }
        return count;
    }

    public static boolean hasPassive(PlayerEntity player, int type) {
        if (Skills.disc(player) == type) return true;
        ItemStack armor = chest(player);
        return armor.isOf(CHESTPLATE) && (disc(armor, 0) == type || disc(armor, 1) == type);
    }

    private static void control(ServerPlayerEntity player, boolean open) {
        if (!player.isAlive() || player.isSpectator() || GoldStatue.active(player)
                || player.currentScreenHandler != player.playerScreenHandler) return;
        ItemStack armor = chest(player);
        if (!armor.isOf(CHESTPLATE)) {
            player.sendMessage(new TranslatableText("message.discman.equip_chestplate"), true);
            return;
        }
        if (open) {
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (id, inventory, owner) -> new ArmorDiscHandler(id, inventory), new TranslatableText("screen.discman.armor")));
            return;
        }
        ItemStack saw = player.getMainHandStack();
        if (!saw.isOf(Discman.ITEM)) {
            player.sendMessage(new TranslatableText("message.discman.hold_saw"), true);
            return;
        }
        if (Skills.isCasting(player)) {
            player.sendMessage(new TranslatableText("message.discman.casting"), true);
            return;
        }
        ItemStack left = read(armor, 0), right = read(armor, 1);
        if (left.isEmpty() && right.isEmpty()) {
            player.sendMessage(new TranslatableText("message.discman.empty_receivers"), true);
            return;
        }
        ItemStack current = Discman.readDisc(saw.getSubNbt("Disc"));
        ItemStack next = right.isEmpty() ? left : right;
        if (right.isEmpty()) write(armor, 0, current);
        else if (left.isEmpty()) write(armor, 1, current);
        else {
            write(armor, 0, current);
            write(armor, 1, left);
        }
        Discman.writeDisc(saw, next);
        player.getInventory().markDirty();
        SawAudio.discChanged(player, saw);
        player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_COPPER_PLACE, player.getSoundCategory(), .55f, 1.65f);
        player.sendMessage(new TranslatableText("message.discman.swapped", next.getName()), true);
    }

    @Override public void registerControllers(AnimationData data) {}
    @Override public AnimationFactory getFactory() { return animations; }
}
