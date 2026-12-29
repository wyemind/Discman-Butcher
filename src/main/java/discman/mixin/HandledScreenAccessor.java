package discman.mixin;

import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read-only access to the handled screen rectangle for the saw's inventory sheen. */
@Mixin(HandledScreen.class)
public interface HandledScreenAccessor {
    @Accessor("x") int discman$getX();
    @Accessor("y") int discman$getY();
    @Accessor("backgroundWidth") int discman$getBackgroundWidth();
    @Accessor("backgroundHeight") int discman$getBackgroundHeight();
}
