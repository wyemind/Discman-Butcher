package discman.mixin;

import discman.RecordAbilities;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class RecordCameraMixin {
    @Shadow protected abstract void setPos(double x, double y, double z);

    @Inject(method = "update", at = @At("TAIL"))
    private void discman$ceilingCamera(BlockView area, Entity focus, boolean thirdPerson, boolean inverseView,
                                      float delta, CallbackInfo info) {
        if (!(focus instanceof PlayerEntity player) || !RecordAbilities.inverted(player)) return;
        Camera camera = (Camera) (Object) this;
        Vec3d at = camera.getPos();
        double shift = .21 - player.getStandingEyeHeight();
        setPos(at.x, at.y + shift, at.z);
        camera.getRotation().hamiltonProduct(Vec3f.POSITIVE_Z.getDegreesQuaternion(180));
    }
}
