package discman.client;

import discman.DiscArmor;
import discman.Discman;
import discman.PassiveArmor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;
import net.minecraft.entity.player.PlayerEntity;
import software.bernie.geckolib3.geo.render.built.GeoBone;
import software.bernie.geckolib3.model.AnimatedGeoModel;
import software.bernie.geckolib3.renderers.geo.GeoArmorRenderer;
import software.bernie.geckolib3.util.RenderUtils;

final class DiscArmorRenderer extends GeoArmorRenderer<DiscArmor> {
    private static final Identifier MODEL = new Identifier("discman", "geo/rhythm_armor.geo.json");
    private static final Identifier TEXTURE = new Identifier("discman", "textures/entity/rhythm_armor.png");
    private static final Identifier GILDED_HANDS = new Identifier("discman", "textures/entity/rhythm_armor.gilded_hands.png");
    private static final Identifier GILDED_TRIM = new Identifier("discman", "textures/entity/rhythm_armor.gilded_trim.png");
    private static final Identifier ANIMATION = new Identifier("discman", "animations/rhythm_armor.animation.json");
    private static final float DISC_SCALE = 1.53f;
    private DiscPlayer.DriveLights signal;

    private DiscArmorRenderer() {
        super(new AnimatedGeoModel<DiscArmor>() {
            @Override public Identifier getModelLocation(DiscArmor item) { return MODEL; }
            @Override public Identifier getTextureLocation(DiscArmor item) { return TEXTURE; }
            @Override public Identifier getAnimationFileLocation(DiscArmor item) { return ANIMATION; }
        });
    }

    static void register() {
        GeoArmorRenderer.registerArmorRenderer(new DiscArmorRenderer(),
                DiscArmor.HELMET, DiscArmor.CHESTPLATE, DiscArmor.LEGGINGS, DiscArmor.BOOTS);
    }

    @Override public void render(MatrixStack matrices, VertexConsumerProvider buffers, ItemStack stack, LivingEntity entity,
                                 EquipmentSlot slot, int light, BipedEntityModel<LivingEntity> model) {
        if (entity.isInvisible()) return;
        signal = entity == MinecraftClient.getInstance().player ? DiscPlayer.localLights() : DiscPlayer.lights(entity.getMainHandStack());
        super.render(matrices, buffers, stack, entity, slot, light, model);
    }

    @Override public Identifier getTextureLocation(DiscArmor item) {
        if (item != DiscArmor.CHESTPLATE || !(entityLiving instanceof PlayerEntity player)) return TEXTURE;
        return switch (PassiveArmor.level(PassiveArmor.visual(player), PassiveArmor.GOLD)) {
            case 2 -> GILDED_HANDS;
            case 3 -> GILDED_TRIM;
            default -> TEXTURE;
        };
    }

    @Override public void renderCubesOfBone(GeoBone bone, MatrixStack matrices, VertexConsumer buffer, int packedLight,
                                            int overlay, float red, float green, float blue, float alpha) {
        if (bone.isHidden()) return;
        String name = bone.getName();
        if (name.equals("receiverLeft") || name.equals("receiverRight")) {
            renderReceiver(bone, matrices, buffer, packedLight, overlay, name.equals("receiverLeft") ? 0 : 1);
        } else if (name.startsWith("beltDisc")) {
            int slot = name.charAt(name.length() - 1) - '0';
            int disc = DiscArmor.disc(itemStack, slot + DiscArmor.RECEIVERS);
            if (disc >= 0) {
                matrices.push();
                RenderUtils.translateToPivotPoint(matrices, bone);
                matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(bone.rotationPointX > 0 ? 90 : -90));
                matrices.scale(.85f, .85f, .5f);
                var mesh = new DiscmanRenderer.Mesh(matrices, buffer, packedLight, overlay);
                SawDiscModels.render(mesh, disc, Vec3d.ZERO, 1, 0, 0);
                matrices.pop();
            }
        } else if (name.startsWith("neon") || name.startsWith("meter")) {
            int band = name.charAt(name.length() - 1) - '0';
            float amount = signal.band(band), pulse = signal.pulse();
            int color = neon(band, amount, pulse);
            if (entityLiving instanceof PlayerEntity player) {
                float water = PassiveArmor.level(PassiveArmor.visual(player), PassiveArmor.WATER) / 31f;
                int layer = switch (armorSlot) {
                    case FEET -> 0;
                    case LEGS -> 1;
                    case CHEST -> 2;
                    case HEAD -> 3;
                    default -> 4;
                };
                double swell = Math.min(1, Math.max(0, water * 4 - layer));
                color = Paint.mix(color, 0xC4FAFF, swell * (.31 + .54 * pulse));
            }
            matrices.push();
            if (name.startsWith("meter")) {
                int receiver = name.startsWith("meterLeft") ? 0 : 1;
                boolean occupied = DiscArmor.disc(itemStack, receiver) >= 0;
                RenderUtils.translateToPivotPoint(matrices, bone);
                matrices.scale(1, occupied ? .38f + .55f * amount + .36f * pulse : .24f, 1);
                RenderUtils.translateAwayFromPivotPoint(matrices, bone);
                if (!occupied) color = 0x253145;
            }
            super.renderCubesOfBone(bone, matrices, buffer, LightmapTextureManager.MAX_LIGHT_COORDINATE, overlay,
                    ((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f, alpha);
            matrices.pop();
        } else {
            super.renderCubesOfBone(bone, matrices, buffer, packedLight, overlay, red, green, blue, alpha);
        }
    }

    private int neon(int band, float amount, float pulse) {
        float phase = signal.hue() + band * .15f + amount * .19f;
        int spectrum = MathHelper.hsvToRgb(phase - (float) Math.floor(phase), .86f, 1f);
        double energy = Math.min(1, pulse * .72 + amount * .47);
        int idle = MathHelper.hsvToRgb((band * .15f + .48f) % 1, .7f, .67f);
        int hue = Paint.mix(idle, spectrum, signal.playing() ? .74 + .26 * energy : .18);
        return Paint.mix(hue, 0xFFF9E6, energy * .41);
    }

    private void renderReceiver(GeoBone bone, MatrixStack matrices, VertexConsumer buffer, int light, int overlay, int slot) {
        int disc = DiscArmor.disc(itemStack, slot);
        matrices.push();
        RenderUtils.translateToPivotPoint(matrices, bone);
        var mesh = new DiscmanRenderer.Mesh(matrices, buffer, light, overlay);
        int rim = disc < 0 ? 0x273440 : neon(slot, signal.band(slot), signal.pulse());
        int n = 20;
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n, b = (i + 1) * Math.PI * 2 / n;
            mesh.pipe(rimPoint(a), rimPoint(b), .007, .007, rim, rim, 4, disc >= 0);
        }
        if (disc >= 0) {
            matrices.scale(DISC_SCALE, DISC_SCALE, .56f);
            float rotation = (entityLiving.age + MinecraftClient.getInstance().getTickDelta()) * .075f;
            SawDiscModels.render(mesh, disc, Vec3d.ZERO, 1, rotation, signal.pulse());
        }
        matrices.pop();
    }

    private static Vec3d rimPoint(double angle) {
        return new Vec3d(Math.cos(angle) * .135, Math.sin(angle) * .135, .001);
    }
}
