package discman.mixin;

import discman.PassiveArmor;
import discman.RecordAbilities;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class PassiveArmorMixin implements PassiveArmor.Holder, RecordAbilities.Gravity {
    @Unique private static final TrackedData<Integer> DISCMAN_PASSIVES =
            DataTracker.registerData(PlayerEntity.class, TrackedDataHandlerRegistry.INTEGER);
    @Unique private static final TrackedData<Integer> DISCMAN_HALO =
            DataTracker.registerData(PlayerEntity.class, TrackedDataHandlerRegistry.INTEGER);
    @Unique private static final TrackedData<Boolean> DISCMAN_INVERTED =
            DataTracker.registerData(PlayerEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    @Unique private final PassiveArmor discman$state = new PassiveArmor();

    @Inject(method = "initDataTracker", at = @At("TAIL"))
    private void discman$trackPassives(CallbackInfo info) {
        ((PlayerEntity) (Object) this).getDataTracker().startTracking(DISCMAN_PASSIVES, 0);
        ((PlayerEntity) (Object) this).getDataTracker().startTracking(DISCMAN_HALO, 0);
        ((PlayerEntity) (Object) this).getDataTracker().startTracking(DISCMAN_INVERTED, false);
    }

    @Override public PassiveArmor discman$passives() { return discman$state; }

    @Override public int discman$visual() {
        return ((PlayerEntity) (Object) this).getDataTracker().get(DISCMAN_PASSIVES);
    }

    @Override public void discman$visual(int bits) {
        ((PlayerEntity) (Object) this).getDataTracker().set(DISCMAN_PASSIVES, bits);
    }

    @Override public int discman$halo() {
        return ((PlayerEntity) (Object) this).getDataTracker().get(DISCMAN_HALO);
    }

    @Override public void discman$halo(int signal) {
        ((PlayerEntity) (Object) this).getDataTracker().set(DISCMAN_HALO, signal);
    }
    @Override public boolean discman$isInverted() {
        return ((PlayerEntity) (Object) this).getDataTracker().get(DISCMAN_INVERTED);
    }

    @Override public void discman$invert(boolean inverted) {
        ((PlayerEntity) (Object) this).getDataTracker().set(DISCMAN_INVERTED, inverted);
    }

}
