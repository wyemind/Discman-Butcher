package discman.client;

import discman.DiscArmor;
import discman.DiscHandler;
import discman.Discman;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.LiteralText;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;

public class DiscScreen extends HandledScreen<DiscHandler> {
    private static final int[] BELT_X = {16, 38, 122, 144};
    private static final int BELT_Y = 34;
    private final PlayerInventory inventory;
    public DiscScreen(DiscHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.inventory = inventory;
    }

    @Override
    protected void drawBackground(MatrixStack m, float delta, int mouseX, int mouseY) {
        int index = Discman.discIndex(handler.getSlot(0).getStack().getItem());
        int neon = 0xFF000000 | (index < 0 ? 0xD0103A : Discman.COLORS[index]);
        fill(m, x - 2, y - 2, x + backgroundWidth + 2, y + backgroundHeight + 2, neon); // неоновая рамка
        fill(m, x, y, x + backgroundWidth, y + backgroundHeight, 0xFFC6C6C6);
        fill(m, x + 7, y + 16, x + backgroundWidth - 7, y + 70, 0xFF1C1B22);
        fill(m, x + 75, y + 29, x + 101, y + 55, neon);
        ItemStack armor = DiscArmor.chest(inventory.player);
        if (armor.isOf(DiscArmor.CHESTPLATE)) for (int i = 0; i < BELT_X.length; i++) {
            int left = x + BELT_X[i], top = y + BELT_Y;
            int disc = Discman.discIndex(DiscArmor.beltDisc(armor, i).getItem());
            int frame = disc >= 0 ? 0xFF000000 | Discman.COLORS[disc] : 0xFF535A6B;
            fill(m, left - 1, top - 1, left + 17, top + 17, frame);
            fillGradient(m, left, top, left + 16, top + 16, 0xFF252833, 0xFF141720);
        }
        for (var slot : handler.slots)
            fill(m, x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF8B8B8B);
    }

    @Override
    public void render(MatrixStack m, int mouseX, int mouseY, float delta) {
        renderBackground(m);
        super.render(m, mouseX, mouseY, delta);
        int index = Discman.discIndex(handler.getSlot(0).getStack().getItem());
        Text hint = new LiteralText(index < 0 ? "Вставь диск" : "Папка: " + Discman.DISCS[index]);
        textRenderer.draw(m, hint, x + (backgroundWidth - textRenderer.getWidth(hint)) / 2f, y + 59, 0xFFFFFF);
        drawMouseoverTooltip(m, mouseX, mouseY);
        ItemStack armor = DiscArmor.chest(inventory.player);
        if (armor.isOf(DiscArmor.CHESTPLATE)) drawBelt(m, mouseX, mouseY, armor);
    }

    private void drawBelt(MatrixStack m, int mouseX, int mouseY, ItemStack armor) {
        Text belt = new TranslatableText("screen.discman.belt");
        textRenderer.draw(m, belt, x + (backgroundWidth - textRenderer.getWidth(belt)) / 2f, y + 19, 0xFFB7BCCA);
        ItemStack hovered = null;
        for (int i = 0; i < BELT_X.length; i++) {
            int left = x + BELT_X[i], top = y + BELT_Y;
            ItemStack disc = DiscArmor.beltDisc(armor, i);
            if (!disc.isEmpty()) itemRenderer.renderInGuiWithOverrides(disc, left, top);
            if (mouseX >= left && mouseX < left + 16 && mouseY >= top && mouseY < top + 16) hovered = disc;
        }
        if (hovered == null || !handler.getCursorStack().isEmpty()) return;
        Text storage = new TranslatableText("screen.discman.belt_inactive").formatted(net.minecraft.util.Formatting.GRAY);
        if (hovered.isEmpty()) renderTooltip(m, storage, mouseX, mouseY);
        else renderTooltip(m, java.util.List.of(hovered.getName(), storage), mouseX, mouseY);
    }
}
