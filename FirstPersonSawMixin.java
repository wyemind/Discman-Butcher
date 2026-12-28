package discman.mixin;

import discman.Discman;
import discman.client.DiscPlayer;
import discman.client.SawSwing;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Three clear beat attacks: right cut, overhead chop, left cut. */
@Mixin(HeldItemRenderer.class)
public class FirstPersonSawMixin {
    @Unique private long discman$last;

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void discman$saw(AbstractClientPlayerEntity p, float tickDelta, float pitch, Hand hand, float swing,
                             ItemStack item, float equip, MatrixStack m, VertexConsumerProvider v, int light,
                             CallbackInfo ci) {
        if (hand != Hand.MAIN_HAND || !item.isOf(Discman.ITEM)) return;
        ci.cancel();

        long now = Util.getMeasuringTimeMs();
        boolean cutting = MinecraftClient.getInstance().options.attackKey.isPressed();
        float hit = cutting ? SawSwing.amount() : 0.0f;
        int style = SawSwing.style();
        float time = now / 1000.0f;
        float motor = cutting ? 1.0f : 0.25f;

        float x = 0.46f, y = -0.43f - equip * 0.6f, z = -0.82f;
        float yaw = 101.0f, roll = 18.0f, pitchRot = 0.0f;
        if (hit > 0.001f) {
            if (style == 0) { // slash from the right across the body
                x -= 0.48f * hit;
                yaw -= 34.0f * hit;
                roll += 72.0f * hit;
                pitchRot += 34.0f * hit;
                z -= 0.05f * hit;
            } else if (style == 1) { // overhead chop: raise, then drive down
                x -= 0.06f * hit;
                y -= 0.43f * hit;
                z += 0.12f * hit;
                yaw -= 5.0f * hit;
                roll -= 12.0f * hit;
                pitchRot += 88.0f * hit;
            } else { // slash from the left across to the right
                x += 0.48f * hit;
                yaw += 34.0f * hit;
                roll -= 72.0f * hit;
                pitchRot += 34.0f * hit;
                z -= 0.05f * hit;
            }
        }

        float trackTilt = MathHelper.sin(MathHelper.clamp((now - DiscPlayer.changedAt) / 700.0f, 0, 1) * (float) Math.PI);
        float motorWobble = (float) Math.sin(time * 48.0) * 0.006f * motor;
        m.push();
        m.translate(x + motorWobble, y, z);
        m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(yaw));
        m.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(roll));
        m.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(pitchRot - 42.0f * trackTilt));
        float scale = 0.92f + hit * 0.10f;
        m.scale(scale, scale, scale);
        MinecraftClient.getInstance().getItemRenderer().renderItem(p, item, ModelTransformation.Mode.NONE, false,
                m, v, p.world, light, OverlayTexture.DEFAULT_UV, p.getId());
        m.pop();
    }
}
