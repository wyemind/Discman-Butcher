package discman;

import java.util.List;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.KeybindText;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

final class DiscRecordItem extends Item {
    DiscRecordItem(Settings settings) { super(settings); }

    @Override public void appendTooltip(ItemStack stack, World world, List<Text> lines, TooltipContext context) {
        if (!RecordAbilities.unlocked(stack)) {
            lines.add(new TranslatableText("item.discman.record.locked").formatted(Formatting.GRAY));
            return;
        }
        int disc = Discman.discIndex(this);
        lines.add(new TranslatableText(RecordAbilities.reverse(stack) ? "item.discman.record.b" : "item.discman.record.a",
                RecordAbilities.title(disc)).formatted(Formatting.LIGHT_PURPLE));
        lines.add(new TranslatableText("item.discman.record.controls", new KeybindText("key.discman.record_flip"),
                new KeybindText("key.discman.record_play"), new KeybindText("key.discman.record_play")).formatted(Formatting.GRAY));
    }
}
