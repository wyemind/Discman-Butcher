package discman.mixin;

import discman.PassiveArmor;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.village.TradeOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MerchantEntity.class)
public abstract class VillagerTradeMixin {
    @Inject(method = "trade", at = @At("TAIL"))
    private void discman$trade(TradeOffer offer, CallbackInfo info) {
        if ((Object) this instanceof VillagerEntity villager && villager.getCustomer() instanceof ServerPlayerEntity player)
            PassiveArmor.trade(player);
    }
}
