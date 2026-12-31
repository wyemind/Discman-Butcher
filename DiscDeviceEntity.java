package discman;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class DiscDeviceEntity extends BlockEntity {
    private final DefaultedList<ItemStack> records;
    private int selected = -1;
    private boolean projecting = true;

    public DiscDeviceEntity(BlockPos pos, BlockState state) {
        super(DiscDevices.DEVICE, pos, state);
        records = DefaultedList.ofSize(state.isOf(DiscDevices.STAND) ? Discman.DISCS.length : 1, ItemStack.EMPTY);
    }

    public boolean stand() { return records.size() > 1; }
    DefaultedList<ItemStack> contents() { return records; }
    public boolean occupied(int slot) { return !records.get(slot).isEmpty(); }
    public int activeSlot() { return selected; }
    public boolean complete() { return stand() && records.stream().noneMatch(ItemStack::isEmpty); }
    int power() { return complete() && selected >= 0 ? 1 + selected * 2 : 0; }

    public int sceneDisc() {
        if (stand()) return selected < 0 ? -1 : Discman.discIndex(records.get(selected).getItem());
        if (!projecting) return -1;
        if (occupied(0)) return Discman.discIndex(records.get(0).getItem());
        if (world == null) return -1;
        for (Direction side : Direction.values()) {
            if (world.getBlockEntity(pos.offset(side)) instanceof DiscDeviceEntity panel && panel.complete())
                return panel.sceneDisc();
        }
        return -1;
    }

    void insert(PlayerEntity player, ItemStack stack, int disc) {
        int slot = stand() ? disc : 0;
        if (occupied(slot)) {
            player.sendMessage(new TranslatableText("message.discman.display_occupied"), true);
            return;
        }
        records.set(slot, stack.split(1));
        selected = slot;
        projecting = true;
        changed();
        status(player);
    }

    void eject(PlayerEntity player) {
        int slot = selected;
        if (slot < 0) {
            for (int i = 0; i < records.size(); i++) {
                if (occupied(i)) { slot = i; break; }
            }
        }
        if (slot < 0) return;
        ItemStack record = records.set(slot, ItemStack.EMPTY);
        if (!player.getInventory().insertStack(record)) ItemScatterer.spawn(world, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, record);
        selected = -1;
        if (stand()) advance();
        changed();
    }

    void next(PlayerEntity player) {
        if (stand()) advance();
        else projecting = !projecting;
        changed();
        status(player);
    }

    private void advance() {
        for (int i = selected + 1; i < records.size(); i++) {
            if (occupied(i)) {
                selected = i;
                return;
            }
        }
        if (complete()) {
            selected = -1;
            return;
        }
        for (int i = 0; i < records.size(); i++) {
            if (occupied(i)) {
                selected = i;
                return;
            }
        }
        selected = -1;
    }

    private void status(PlayerEntity player) {
        int disc = sceneDisc();
        player.sendMessage(disc < 0
                ? new TranslatableText(stand() || !projecting ? "message.discman.display_off" : "message.discman.projector_hint")
                : new TranslatableText("message.discman.display_active", Discman.DISC_ITEMS[disc].getName()), true);
    }

    private void changed() {
        markDirty();
        if (world instanceof ServerWorld server) {
            server.getChunkManager().markForUpdate(pos);
            if (stand()) {
                server.updateNeighborsAlways(pos, getCachedState().getBlock());
                server.updateComparators(pos, getCachedState().getBlock());
            }
            server.playSound(null, pos, SoundEvents.BLOCK_COPPER_HIT, SoundCategory.BLOCKS, .55f, 1.25f);
        }
    }

    @Override protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        Inventories.writeNbt(nbt, records);
        nbt.putInt("Selected", selected);
        nbt.putBoolean("Projecting", projecting);
    }

    @Override public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        records.clear();
        Inventories.readNbt(nbt, records);
        for (int i = 0; i < records.size(); i++) {
            ItemStack item = records.get(i);
            int disc = Discman.discIndex(item.getItem());
            if (disc < 0 || stand() && disc != i) records.set(i, ItemStack.EMPTY);
            else item.setCount(1);
        }
        projecting = !nbt.contains("Projecting") || nbt.getBoolean("Projecting");
        selected = nbt.contains("Selected") ? nbt.getInt("Selected") : -1;
        if (selected < 0 || selected >= records.size() || !occupied(selected)) selected = -1;
    }

    @Override public NbtCompound toInitialChunkDataNbt() { return createNbt(); }
    @Override public BlockEntityUpdateS2CPacket toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
