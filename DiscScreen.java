package discman.client;

import discman.DiscHandler;
import discman.Discman;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;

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
    }
}
