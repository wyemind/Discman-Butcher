package discman;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

public final class ArmorDiscHandler extends ScreenHandler {
    private final ItemStack armor;

    public ArmorDiscHandler(int syncId, PlayerInventory playerInventory) {
        super(DiscArmor.HANDLER, syncId);
        PlayerEntity player = playerInventory.player;
        armor = DiscArmor.chest(player);
        SimpleInventory discs = new SimpleInventory(DiscArmor.SLOTS);
        if (!player.world.isClient) {
            for (int i = 0; i < DiscArmor.SLOTS; i++) discs.setStack(i, DiscArmor.read(armor, i));
            discs.addListener(changed -> {
                if (!canUse(player)) return;
                for (int i = 0; i < DiscArmor.SLOTS; i++) DiscArmor.write(armor, i, discs.getStack(i));
                playerInventory.markDirty();
            });
        }
        for (int i = 0; i < DiscArmor.SLOTS; i++) {
            int x = i < DiscArmor.RECEIVERS ? 54 + 52 * i : 40 + 22 * (i - DiscArmor.RECEIVERS) + (i >= 4 ? 12 : 0);
            addSlot(new Slot(discs, i, x, i < DiscArmor.RECEIVERS ? 33 : 78) {
                @Override public boolean canInsert(ItemStack stack) { return Discman.discIndex(stack.getItem()) >= 0; }
                @Override public int getMaxItemCount() { return 1; }
            });
        }
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(new Slot(playerInventory, 9 + row * 9 + col, 8 + col * 18, 123 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(playerInventory, col, 8 + col * 18, 181));
    }

    @Override public boolean canUse(PlayerEntity player) {
        return player.world.isClient || armor.isOf(DiscArmor.CHESTPLATE) && DiscArmor.chest(player) == armor
                && player.isAlive() && !player.isSpectator();
    }

    @Override public void onSlotClick(int slot, int button, SlotActionType type, PlayerEntity player) {
        if (canUse(player)) super.onSlotClick(slot, button, type, player);
    }

    @Override public ItemStack transferSlot(PlayerEntity player, int index) {
        if (!canUse(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack() || !slot.canTakeItems(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack(), original = stack.copy();
        if (index < DiscArmor.SLOTS) {
            if (!insertItem(stack, DiscArmor.SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (Discman.discIndex(stack.getItem()) < 0 || !insertItem(stack, DiscArmor.RECEIVERS, DiscArmor.SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return original;
    }
}
