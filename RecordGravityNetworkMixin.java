package discman.mixin;

import discman.RecordAbilities;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayNetworkHandler.class)
abstract class RecordGravityNetworkMixin {
    @Shadow public ServerPlayerEntity player;
    @Shadow private boolean floating;

    @Inject(method = "onPlayerMove", at = @At("TAIL"))
    private void discman$ceilingSupport(PlayerMoveC2SPacket packet, CallbackInfo info) {
        if (RecordAbilities.inverted(player)) floating = false;
    }
}
