package discman.client;

import discman.Discman;
import discman.DiscDevices;
import discman.PalaceTrials;
import discman.RecordAbilities;
import discman.DiscArmor;
import discman.SawAudio;
import discman.SawGrapple;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class DiscmanClient implements ClientModInitializer {
    static void send(int key) {
        if (net.minecraft.client.MinecraftClient.getInstance().player == null) return;
        var buf = PacketByteBufs.create();
        buf.writeInt(key);
        ClientPlayNetworking.send(discman.Skills.KEY, buf);
    }

    @Override
    public void onInitializeClient() {
        ScreenRegistry.register(Discman.HANDLER, DiscScreen::new);
        ScreenRegistry.register(DiscArmor.HANDLER, ArmorDiscScreen::new);
        DiscArmorRenderer.register();
        BlockEntityRendererRegistry.register(DiscDevices.DEVICE, DiscDeviceRenderer::new);
        BlockEntityRendererRegistry.register(PalaceTrials.ENTITY, PalaceRenderer::new);
        ClientTickEvents.END_CLIENT_TICK.register(DiscCompanions::tick);
        ClientTickEvents.START_WORLD_TICK.register(RecordClientFields::collect);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> RecordClientFields.clear());
        WorldRenderEvents.AFTER_ENTITIES.register(DiscCompanions::world);
        HudRenderCallback.EVENT.register(DiscCompanions::hud);
        HudRenderCallback.EVENT.register(RhythmHud::render);
        WorldRenderEvents.START.register(context -> {
            DiscPlayer.updateVisuals();
            SawMotion.update(net.minecraft.client.MinecraftClient.getInstance());
            SawGrappleFx.collect(net.minecraft.client.MinecraftClient.getInstance());
        });
        WorldRenderEvents.AFTER_ENTITIES.register(PassiveArmorFeature::firstPersonFloe);
        BuiltinItemRendererRegistry.INSTANCE.register(Discman.ITEM, new DiscmanRenderer());
        for (int i = 0; i < Discman.DISC_ITEMS.length; i++) {
            int disc = i;
            BuiltinItemRendererRegistry.INSTANCE.register(Discman.DISC_ITEMS[i],
                    (stack, mode, matrices, buffers, light, overlay) ->
                            SawDiscModels.renderItem(disc, matrices, buffers, light, overlay, RecordAbilities.reverse(stack)));
        }
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer player) {
                helper.register(new HeldSawFeature(player));
                helper.register(new PassiveArmorFeature(player));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(Discman.AUDIO_DOWN, (client, handler, buf, sender) -> {
            int type = buf.readByte();
            java.util.UUID id = buf.readUuid();
            if (type == SawAudio.CONTROL) {
                int disc = buf.readVarInt();
                client.execute(() -> DiscPlayer.control(id, disc));
                return;
            }
            if (type == SawAudio.DISC_CHANGED) {
                int disc = buf.readVarInt();
                client.execute(() -> DiscPlayer.discChanged(id, disc));
                return;
            }
            if (type == SawAudio.POSITION) {
                Vec3d position = buf.readBoolean() ? new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble()) : null;
                client.execute(() -> DiscPlayer.position(id, position));
                return;
            }
            int length = type == Discman.START ? buf.readVarInt() : 0;
            byte[] data = type == Discman.DATA ? buf.readByteArray(Discman.CHUNK) : null;
            client.execute(() -> DiscPlayer.receive(type, id, length, data));
        });
        net.fabricmc.fabric.api.client.rendereregistry.v1.EntityRendererRegistry.INSTANCE.register(Discman.FX, FxRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(discman.Skills.CINE, (client, handler, buf, sender) -> {
            int kind = buf.readInt(), subject = buf.readInt(), target = buf.readInt(), ticks = buf.readInt();
            client.execute(() -> CineCamera.start(kind, subject, target, ticks));
        });
        KeyBinding skill = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.discman.skill",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Y, "category.discman"));
        KeyBinding ult = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.discman.ult",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_U, "category.discman"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            CineCamera.tick(client);
            while (skill.wasPressed()) send(1);
            while (ult.wasPressed()) send(2);
        });
        net.fabricmc.fabric.api.client.rendereregistry.v1.EntityRendererRegistry.INSTANCE.register(Discman.GOLEM, GolemRenderer::new);
        KeyBinding skill2 = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.discman.skill2",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_I, "category.discman"));
        KeyBinding grapple = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.discman.golemjump",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.discman"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Passives.tick(client);
            while (skill2.wasPressed()) send(3);
            while (grapple.wasPressed()) {
                if (client.player == null || client.currentScreen != null || client.player.isSpectator()) continue;
                if (client.player.getVehicle() instanceof discman.GolemEntity) Passives.golemJump(client);
                else if (client.player.getMainHandStack().isOf(Discman.ITEM)) send(SawGrapple.KEY);
            }
            if (client.player != null && client.player.getVehicle() instanceof discman.GolemEntity
                    && client.currentScreen == null && client.options.attackKey.isPressed() && client.player.age % 4 == 0) send(5);
        });
        KeyBinding flipRecord = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.discman.record_flip",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "category.discman"));
        KeyBinding playRecord = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.discman.record_play",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.discman"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (flipRecord.wasPressed()) sendRecord(client, RecordAbilities.FLIP);
            while (playRecord.wasPressed()) sendRecord(client,
                    client.options.sneakKey.isPressed() ? RecordAbilities.EDIT : RecordAbilities.PLAY);
        });
        KeyBinding next = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.discman.track",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M, "category.discman"));
        KeyBinding armor = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.discman.armor",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.discman"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            DiscPlayer.tick(client);
            boolean holding = client.player != null && client.player.getMainHandStack().isOf(Discman.ITEM);
            while (next.wasPressed()) if (holding && DiscPlayer.controls(client.player.getMainHandStack())) DiscPlayer.nextTrack();
            while (armor.wasPressed()) {
                if (client.player == null || client.currentScreen != null || !ClientPlayNetworking.canSend(DiscArmor.CONTROL)) continue;
                var packet = PacketByteBufs.create();
                packet.writeBoolean(client.options.sneakKey.isPressed());
                ClientPlayNetworking.send(DiscArmor.CONTROL, packet);
            }
            if (holding && client.currentScreen == null && client.options.attackKey.isPressed()) {
                if (client.player.age % 5 == 0) ClientPlayNetworking.send(Discman.SAW, PacketByteBufs.create());
            }
        });
    }

    private static void sendRecord(net.minecraft.client.MinecraftClient client, int action) {
        if (client.player == null || client.currentScreen != null || RecordAbilities.held(client.player).isEmpty()
                || !ClientPlayNetworking.canSend(RecordAbilities.CONTROL)) return;
        var packet = PacketByteBufs.create();
        packet.writeByte(action);
        ClientPlayNetworking.send(RecordAbilities.CONTROL, packet);
    }

}
