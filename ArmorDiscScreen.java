package discman.client;

import discman.ArmorDiscHandler;
import discman.DiscArmor;
import discman.Discman;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.Formatting;

final class ArmorDiscScreen extends HandledScreen<ArmorDiscHandler> {
    ArmorDiscScreen(ArmorDiscHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundHeight = 234;
        playerInventoryTitleY = ArmorDiscHandler.INVENTORY_TOP - 12;
    }

    @Override protected void drawBackground(MatrixStack matrices, float delta, int mouseX, int mouseY) {
        fill(matrices, x - 1, y - 1, x + backgroundWidth + 1, y + backgroundHeight + 1, 0xFF080B13);
        fillGradient(matrices, x, y, x + backgroundWidth, y + backgroundHeight, 0xFF343E50, 0xFF1F2735);
        fill(matrices, x + 7, y + 17, x + backgroundWidth - 7, y + 87, 0xFF101722);
        fill(matrices, x + 7, y + 91, x + backgroundWidth - 7, y + 140, 0xFF101722);
        for (var slot : handler.slots) {
            int sx = x + slot.x, sy = y + slot.y;
            int color = 0xFF445264;
            if (slot.id < DiscArmor.RECEIVERS) {
                int disk = Discman.discIndex(slot.getStack().getItem());
                color = disk < 0 ? 0xFF427782 : 0xFF000000 | Discman.COLORS[disk];
                fill(matrices, sx - 5, sy - 4, sx + 21, sy + 21, 0xFF253344);
                fill(matrices, sx - 4, sy + 19, sx + 20, sy + 20, color);
            }
            fill(matrices, sx - 1, sy - 1, sx + 17, sy + 17, color);
            fill(matrices, sx, sy, sx + 16, sy + 16, 0xFF111721);
        }
        if (handler.getSlot(0).getStack().isEmpty()) emptyDisc(matrices, x + 54, y + 32);
        if (handler.getSlot(1).getStack().isEmpty()) emptyDisc(matrices, x + 106, y + 32);
    }

    private void emptyDisc(MatrixStack matrices, int x, int y) {
        fill(matrices, x + 5, y + 3, x + 11, y + 13, 0xFF2A4254);
        fill(matrices, x + 3, y + 5, x + 13, y + 11, 0xFF2A4254);
        fill(matrices, x + 7, y + 7, x + 9, y + 9, 0xFF111721);
    }

    @Override protected void drawForeground(MatrixStack matrices, int mouseX, int mouseY) {
        textRenderer.draw(matrices, title, titleX, titleY, 0xECF5FB);
        textRenderer.draw(matrices, playerInventoryTitle, playerInventoryTitleX, playerInventoryTitleY, 0xBAC9DA);
        caption(matrices, "screen.discman.receivers", 21, 0x83DAE0);
        caption(matrices, "screen.discman.belt", 55, 0xA7B3C9);
        caption(matrices, "screen.discman.storage", 93, 0xA7B3C9);
    }

    private void caption(MatrixStack matrices, String key, int top, int color) {
        Text label = new TranslatableText(key);
        textRenderer.draw(matrices, label, (backgroundWidth - textRenderer.getWidth(label)) / 2f, top, color);
    }

    @Override public List<Text> getTooltipFromItem(ItemStack stack) {
        List<Text> tooltip = new ArrayList<>(super.getTooltipFromItem(stack));
        int disc = Discman.discIndex(stack.getItem());
        if (disc >= 0) {
            if (focusedSlot != null && focusedSlot.id >= DiscArmor.RECEIVERS && focusedSlot.id < DiscArmor.SLOTS + DiscArmor.STORAGE_SLOTS)
                tooltip.add(new TranslatableText(focusedSlot.id < DiscArmor.SLOTS
                        ? "screen.discman.belt_inactive" : "screen.discman.storage_inactive").formatted(Formatting.GRAY));
            tooltip.add(new TranslatableText("passive.discman." + Discman.DISCS[disc]).formatted(Formatting.AQUA));
        }
        return tooltip;
    }

    @Override public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        renderBackground(matrices);
        super.render(matrices, mouseX, mouseY, delta);
        drawMouseoverTooltip(matrices, mouseX, mouseY);
        if (focusedSlot != null && !focusedSlot.hasStack() && focusedSlot.id < DiscArmor.SLOTS
                && handler.getCursorStack().isEmpty())
            renderTooltip(matrices, new TranslatableText(focusedSlot.id < DiscArmor.RECEIVERS
                    ? "screen.discman.receiver_empty" : "screen.discman.belt_inactive"), mouseX, mouseY);
    }
}
