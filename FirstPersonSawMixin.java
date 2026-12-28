package discman.mixin;

import discman.Discman;
import discman.client.DiscPlayer;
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

/** Свой вид от первого лица: пила снизу справа, клинком вперёд. */
@Mixin(HeldItemRenderer.class)
public class FirstPersonSawMixin {
    @Unique private float discman$attack;
    @Unique private long discman$last;
    @Unique private float discman$beatSwing;
    @Unique private boolean discman$wasBeat;

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void discman$saw(AbstractClientPlayerEntity p, float tickDelta, float pitch, Hand hand, float swing,
                             ItemStack item, float equip, MatrixStack m, VertexConsumerProvider v, int light,
                             CallbackInfo ci) {
        if (hand != Hand.MAIN_HAND || !item.isOf(Discman.ITEM)) return;
        ci.cancel();
        long now = Util.getMeasuringTimeMs();
        float step = Math.min(1, (now - discman$last) / 120f);
        discman$last = now;
        boolean cutting = MinecraftClient.getInstance().options.attackKey.isPressed();
        discman$attack += ((cutting ? 1 : 0) - discman$attack) * step; // плавный выпад и возврат
        float a = discman$attack, t = now / 1000f;
        float beat = DiscPlayer.playing() ? DiscPlayer.pulse
                : (float) (0.5 + 0.5 * Math.sin(now * (Math.PI * 2.0 / 500.0)));
        boolean beatEdge = beat > 0.62f && !discman$wasBeat;
        if (cutting && beatEdge) discman$beatSwing = 1.0f;
        discman$wasBeat = cutting && beat > 0.42f;
        discman$beatSwing *= (float) Math.exp(-step * 15.0f);
        float kick = cutting ? discman$beatSwing : 0.0f;
        float change = MathHelper.clamp((now - DiscPlayer.changedAt) / 700f, 0, 1);
        float tilt = MathHelper.sin(change * (float) Math.PI); // наклон при смене песни

        m.push();
        m.translate(0.46 - 0.2 * a - 0.035 * kick - 0.08 * tilt + MathHelper.sin(t * 90) * 0.008 * a,
                -0.43 - equip * 0.6 + 0.04 * a + 0.055 * kick + MathHelper.sin(t * 77) * 0.008 * a,
                -0.82 - 0.2 * a - 0.075 * kick);
        m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(101 + 8 * a + 3 * kick));
        m.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(21 - 10 * a - 13 * kick + MathHelper.sin(t * 9) * 10 * a));
        m.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(-10 * a - 45 * tilt + 24 * kick)); // поворот диском к себе
        m.scale(0.82f, 0.82f, 0.82f);
        MinecraftClient.getInstance().getItemRenderer().renderItem(p, item, ModelTransformation.Mode.NONE, false,
                m, v, p.world, light, OverlayTexture.DEFAULT_UV, p.getId());
        m.pop();
    }
}
