package discman.mixin;

import discman.Discman;
import discman.client.DiscPlayer;
import discman.client.SawMotion;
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
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Свой вид от первого лица: пила снизу справа, клинком вперёд. */
@Mixin(HeldItemRenderer.class)
public class FirstPersonSawMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void discman$saw(AbstractClientPlayerEntity p, float tickDelta, float pitch, Hand hand, float swing,
                             ItemStack item, float equip, MatrixStack m, VertexConsumerProvider v, int light,
                             CallbackInfo ci) {
        if (hand == Hand.MAIN_HAND) discman.client.PassiveArmorFeature.firstPerson(p, m, v, p.age + tickDelta);
        if (hand != Hand.MAIN_HAND || !item.isOf(Discman.ITEM)) return;
        ci.cancel();
        long now = Util.getMeasuringTimeMs();
        SawMotion.Pose pose = SawMotion.firstPerson(SawMotion.local(now));
        float change = MathHelper.clamp((now - DiscPlayer.changedAt) / 700f, 0, 1);
        float tilt = MathHelper.sin(change * (float) Math.PI); // наклон при смене песни

        SawMotion.trail(m, v, now, equip, Discman.inserted(item));
        m.push();
        m.translate(pose.x() - .08 * tilt, pose.y() - equip * .6, pose.z());
        m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(pose.yaw()));
        m.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(pose.roll()));
        m.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(pose.pitch() - 45 * tilt));
        m.scale(.84f, .84f, .84f);
        MinecraftClient.getInstance().getItemRenderer().renderItem(p, item, ModelTransformation.Mode.NONE, false,
                m, v, p.world, light, OverlayTexture.DEFAULT_UV, p.getId());
        m.pop();
    }
}
