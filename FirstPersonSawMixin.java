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

/** Пила от первого лица с тремя полноценными типами взмаха на музыкальный бит. */
@Mixin(HeldItemRenderer.class)
public class FirstPersonSawMixin {
    @Unique private float discman$attack;
    @Unique private long discman$last;

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void discman$saw(AbstractClientPlayerEntity p, float tickDelta, float pitch, Hand hand, float swing,
                             ItemStack item, float equip, MatrixStack m, VertexConsumerProvider v, int light,
                             CallbackInfo ci) {
        if (hand != Hand.MAIN_HAND || !item.isOf(Discman.ITEM)) return;
        ci.cancel();

        long now = Util.getMeasuringTimeMs();
        float step = Math.min(1.0f, (now - discman$last) / 120.0f);
        discman$last = now;
        boolean cutting = MinecraftClient.getInstance().options.attackKey.isPressed();
        discman$attack += ((cutting ? 1.0f : 0.0f) - discman$attack) * step;

        float idle = discman$attack;
        float hit = cutting ? SawSwing.amount() : 0.0f;
        int type = SawSwing.style();
        float time = now / 1000.0f;
        float motor = cutting ? 1.0f : 0.25f;
        float x = 0.46f - 0.10f * idle;
        float y = -0.43f - equip * 0.6f + 0.025f * idle;
        float z = -0.82f - 0.08f * idle;
        float yaw = 101.0f + 5.0f * idle;
        float roll = 18.0f - 5.0f * idle;
        float pitchRot = -8.0f * idle;

        if (hit > 0.001f) {
            if (type == 0) { // широкий рубящий взмах по диагонали
                x -= 0.34f * hit;
                y += 0.12f * hit;
                z -= 0.07f * hit;
                yaw -= 34.0f * hit;
                roll += 66.0f * hit;
                pitchRot += 34.0f * hit;
            } else if (type == 1) { // мощный замах снизу вверх
                x -= 0.13f * hit;
                y += 0.42f * hit;
                z += 0.02f * hit;
                yaw -= 12.0f * hit;
                roll -= 72.0f * hit;
                pitchRot -= 42.0f * hit;
            } else { // прямой укол вперёд
                x -= 0.035f * hit;
                y += 0.015f * hit;
                z += 0.52f * hit;
                yaw -= 7.0f * hit;
                roll -= 5.0f * hit;
                pitchRot -= 14.0f * hit;
            }
        }

        float trackTilt = MathHelper.sin(MathHelper.clamp((now - DiscPlayer.changedAt) / 700.0f, 0, 1) * (float) Math.PI);
        float motorWobble = (float) Math.sin(time * 48.0) * 0.006f * motor;
        m.push();
        m.translate(x + motorWobble, y + MathHelper.sin(time * 19.0f) * 0.006f * motor, z);
        m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(yaw));
        m.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(roll));
        m.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(pitchRot - 42.0f * trackTilt));
        float scale = 0.90f + hit * 0.07f;
        m.scale(scale, scale, scale);
        MinecraftClient.getInstance().getItemRenderer().renderItem(p, item, ModelTransformation.Mode.NONE, false,
                m, v, p.world, light, OverlayTexture.DEFAULT_UV, p.getId());
        m.pop();
    }
}
