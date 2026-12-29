package discman;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

/** Меню пилы: один слот для диска и инвентарь игрока. */
public class DiscHandler extends ScreenHandler {
    private final SimpleInventory disc = new SimpleInventory(1);
    private final int sawSlot;
    private final ItemStack saw;

    public DiscHandler(int syncId, PlayerInventory inv) {
        super(Discman.HANDLER, syncId);
        sawSlot = inv.selectedSlot;
        saw = inv.getStack(sawSlot);
        disc.setStack(0, Discman.readDisc(saw.getSubNbt("Disc")));
        disc.addListener(changed -> save(inv.player));

        addSlot(new Slot(disc, 0, 80, 34) {
            @Override public boolean canInsert(ItemStack s) { return Discman.discIndex(s.getItem()) >= 0; }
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

    private void save(PlayerEntity player) {
        if (player.world.isClient || !saw.isOf(Discman.ITEM)) return;
        int previous = Discman.inserted(saw);
        Discman.writeDisc(saw, disc.getStack(0));
        if (previous != Discman.inserted(saw) && player instanceof net.minecraft.server.network.ServerPlayerEntity serverPlayer)
            SawAudio.discChanged(serverPlayer, saw);
    }

    @Override public boolean canUse(PlayerEntity player) { return player.getInventory().getStack(sawSlot) == saw; }

    @Override public void onSlotClick(int slot, int button, SlotActionType type, PlayerEntity player) {
        if (type == SlotActionType.SWAP && button == sawSlot) return; // пилу не сдвинуть цифрой
        super.onSlotClick(slot, button, type, player);
    }

    @Override public ItemStack transferSlot(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasStack() || !slot.canTakeItems(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack(), copy = stack.copy();
        if (index == 0) {
            if (!insertItem(stack, 1, slots.size(), true)) return ItemStack.EMPTY;
        } else if (Discman.discIndex(stack.getItem()) < 0 || !insertItem(stack, 0, 1, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return copy;
    }
}
