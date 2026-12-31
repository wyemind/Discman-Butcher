package discman;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;

/** Меню резака с четырьмя запасными дисками из пояса брони. */
public class DiscHandler extends ScreenHandler {
    private static final int[] BELT_X = {16, 38, 122, 144};
    private static final int FIRST_INVENTORY_SLOT = 1 + DiscArmor.SLOTS - DiscArmor.RECEIVERS;
    private final SimpleInventory discs = new SimpleInventory(FIRST_INVENTORY_SLOT);
    private final int sawSlot;
    private final ItemStack saw, armor;
    private final PlayerEntity owner;
    private boolean exchanging;

    public DiscHandler(int syncId, PlayerInventory inv) {
        super(Discman.HANDLER, syncId);
        owner = inv.player;
        sawSlot = inv.selectedSlot;
        saw = inv.getStack(sawSlot);
        armor = DiscArmor.chest(owner);
        if (!owner.world.isClient) {
            discs.setStack(0, Discman.readDisc(saw.getSubNbt("Disc")));
            if (hasBelt()) for (int i = 1; i < FIRST_INVENTORY_SLOT; i++) {
                discs.setStack(i, DiscArmor.read(armor, armorSlot(i)));
            }
            discs.addListener(changed -> save());
        }

        addSlot(new Slot(discs, 0, 80, 34) {
            @Override public boolean canInsert(ItemStack stack) { return Discman.discIndex(stack.getItem()) >= 0; }
            @Override public int getMaxItemCount() { return 1; }
        });
        for (int i = 0; i < BELT_X.length; i++) addSlot(new Slot(discs, i + 1, BELT_X[i], 34) {
            @Override public boolean isEnabled() { return hasBelt(); }
            @Override public boolean canTakeItems(PlayerEntity player) { return hasBelt(); }
            @Override public boolean canInsert(ItemStack stack) {
                return hasBelt() && Discman.discIndex(stack.getItem()) >= 0;
            }
            @Override public int getMaxItemCount() { return 1; }
        });
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) {
            int index = col;
            addSlot(new Slot(inv, col, 8 + col * 18, 142) {
                @Override public boolean canTakeItems(PlayerEntity p) { return index != sawSlot; }
            });
        }
    }

    private static int armorSlot(int slot) { return DiscArmor.RECEIVERS + slot - 1; }

    public static boolean isBeltSlot(int slot) {
        return slot > 0 && slot < FIRST_INVENTORY_SLOT;
    }

    public boolean hasBelt() {
        ItemStack equipped = DiscArmor.chest(owner);
        return equipped.isOf(DiscArmor.CHESTPLATE) && (owner.world.isClient || equipped == armor);
    }

    private void save() {
        if (exchanging || !canUse(owner)) return;
        int previous = Discman.inserted(saw);
        Discman.writeDisc(saw, discs.getStack(0));
        if (hasBelt()) for (int i = 1; i < FIRST_INVENTORY_SLOT; i++) {
            DiscArmor.write(armor, armorSlot(i), discs.getStack(i));
        }
        owner.getInventory().markDirty();
        if (previous != Discman.inserted(saw) && owner instanceof ServerPlayerEntity player)
            SawAudio.discChanged(player, saw);
    }

    @Override public boolean canUse(PlayerEntity player) {
        return player.world.isClient || player.isAlive() && !player.isSpectator()
                && player.getInventory().getStack(sawSlot) == saw && saw.isOf(Discman.ITEM)
                && (armor.isOf(DiscArmor.CHESTPLATE) ? hasBelt() : !DiscArmor.chest(player).isOf(DiscArmor.CHESTPLATE));
    }

    @Override public void onSlotClick(int slot, int button, SlotActionType type, PlayerEntity player) {
        if (!canUse(player) || type == SlotActionType.SWAP && button == sawSlot) return;
        if (isBeltSlot(slot)) {
            if (!hasBelt()) return;
            if (type == SlotActionType.QUICK_MOVE) {
                if (getCursorStack().isEmpty()) swapBeltWithSaw(slot);
                return;
            }
        }
        super.onSlotClick(slot, button, type, player);
    }

    private void swapBeltWithSaw(int slot) {
        ItemStack active = discs.getStack(0), stored = discs.getStack(slot);
        if (active.isEmpty() && stored.isEmpty()) return;
        exchanging = true;
        try {
            discs.setStack(0, stored);
            discs.setStack(slot, active);
        } finally {
            exchanging = false;
        }
        discs.markDirty();
    }

    @Override public ItemStack transferSlot(PlayerEntity player, int index) {
        if (!canUse(player) || index < 0 || index >= slots.size() || isBeltSlot(index)) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack() || !slot.canTakeItems(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack(), copy = stack.copy();
        if (index == 0) {
            if (!insertItem(stack, FIRST_INVENTORY_SLOT, slots.size(), true)) return ItemStack.EMPTY;
        } else if (Discman.discIndex(stack.getItem()) < 0 || !insertItem(stack, 0, 1, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return copy;
    }
}
