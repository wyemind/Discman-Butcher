package discman.client;

import discman.DiscHandler;
import discman.Discman;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.LiteralText;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.Formatting;

public class DiscScreen extends HandledScreen<DiscHandler> {
    public DiscScreen(DiscHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Override
    protected void drawBackground(MatrixStack m, float delta, int mouseX, int mouseY) {
        int index = Discman.discIndex(handler.getSlot(0).getStack().getItem());
        int neon = 0xFF000000 | (index < 0 ? 0xD0103A : Discman.COLORS[index]);
        fill(m, x - 2, y - 2, x + backgroundWidth + 2, y + backgroundHeight + 2, neon); // неоновая рамка
        fill(m, x, y, x + backgroundWidth, y + backgroundHeight, 0xFFC6C6C6);
        fill(m, x + 7, y + 16, x + backgroundWidth - 7, y + 70, 0xFF1C1B22);
        fill(m, x + 75, y + 29, x + 101, y + 55, neon);
        for (var slot : handler.slots) {
            if (!slot.isEnabled()) continue;
            int left = x + slot.x, top = y + slot.y;
            if (DiscHandler.isBeltSlot(slot.id)) {
                int disc = Discman.discIndex(slot.getStack().getItem());
                int frame = disc >= 0 ? 0xFF000000 | Discman.COLORS[disc] : 0xFF535A6B;
                fill(m, left - 1, top - 1, left + 17, top + 17, frame);
                fillGradient(m, left, top, left + 16, top + 16, 0xFF252833, 0xFF141720);
            } else {
                fill(m, left - 1, top - 1, left + 17, top + 17, 0xFF8B8B8B);
            }
        }
    }

    @Override public List<Text> getTooltipFromItem(ItemStack stack) {
        List<Text> lines = new ArrayList<>(super.getTooltipFromItem(stack));
        if (focusedSlot != null && DiscHandler.isBeltSlot(focusedSlot.id)) {
            lines.add(new TranslatableText("screen.discman.belt_inactive").formatted(Formatting.GRAY));
            lines.add(new TranslatableText("screen.discman.belt_swap").formatted(Formatting.AQUA));
        }
        return lines;
    }

    @Override
    public void render(MatrixStack m, int mouseX, int mouseY, float delta) {
        renderBackground(m);
        super.render(m, mouseX, mouseY, delta);
        int index = Discman.discIndex(handler.getSlot(0).getStack().getItem());
        Text hint = new LiteralText(index < 0 ? "Вставь диск" : "Папка: " + Discman.DISCS[index]);
        textRenderer.draw(m, hint, x + (backgroundWidth - textRenderer.getWidth(hint)) / 2f, y + 59, 0xFFFFFF);
        if (handler.hasBelt()) {
            Text belt = new TranslatableText("screen.discman.belt");
            textRenderer.draw(m, belt, x + (backgroundWidth - textRenderer.getWidth(belt)) / 2f, y + 19, 0xFFB7BCCA);
        }
        drawMouseoverTooltip(m, mouseX, mouseY);
        if (focusedSlot != null && DiscHandler.isBeltSlot(focusedSlot.id) && !focusedSlot.hasStack()
                && handler.getCursorStack().isEmpty())
            renderTooltip(m, new TranslatableText("screen.discman.belt_swap"), mouseX, mouseY);
    }
}
