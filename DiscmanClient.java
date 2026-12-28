package discman.client;

import discman.Discman;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

public class DiscmanClient implements ClientModInitializer {
    private static int lastBeatSerial = 0;
    private static int lastFallbackSwingTick = -20;
    static void send(int key) {
        if (net.minecraft.client.MinecraftClient.getInstance().player == null) return;
        var buf = PacketByteBufs.create();
        buf.writeInt(key);
        ClientPlayNetworking.send(discman.Skills.KEY, buf);
    }

    @Override
    public void onInitializeClient() {
        Discman.CONTROL = DiscPlayer::control;
        ScreenRegistry.register(Discman.HANDLER, DiscScreen::new);
        SawHud.register();
        BuiltinItemRendererRegistry.INSTANCE.register(Discman.ITEM, new DiscmanRenderer());
        for (int i = 0; i < Discman.DISC_ITEMS.length; i++) {
            BuiltinItemRendererRegistry.INSTANCE.register(Discman.DISC_ITEMS[i], new DiscItemRenderer(i));
        }
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer player) helper.register(new HeldSawFeature(player));
        });
        ClientPlayNetworking.registerGlobalReceiver(Discman.SCORE, (client, handler, buf, sender) -> {
            int points = buf.readInt(), combo = buf.readInt(), best = buf.readInt();
            float multiplier = buf.readFloat();
            int targetTicks = buf.readInt();
            client.execute(() -> SawHud.update(points, combo, best, multiplier, targetTicks));
        });
        ClientPlayNetworking.registerGlobalReceiver(discman.Skills.PHASE, (client, handler, buf, sender) -> {
            boolean active = buf.readBoolean();
            client.execute(() -> PhaseCamera.setActive(active));
        });
        ClientPlayNetworking.registerGlobalReceiver(Discman.AUDIO_DOWN, (client, handler, buf, sender) -> {
            int type = buf.readByte();
            java.util.UUID from = buf.readUuid();
            int length = type == Discman.START ? buf.readInt() : 0;
            byte[] data = type == Discman.DATA ? buf.readByteArray(Discman.CHUNK) : new byte[0];
            client.execute(() -> DiscPlayer.receive(type, from, length, data));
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
            PhaseCamera.tick(client);
            while (skill.wasPressed()) send(1);
            while (ult.wasPressed()) send(2);
        });
        net.fabricmc.fabric.api.client.rendereregistry.v1.EntityRendererRegistry.INSTANCE.register(Discman.GOLEM, GolemRenderer::new);
        KeyBinding skill2 = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.discman.skill2",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_I, "category.discman"));
        KeyBinding jump = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.discman.golemjump",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.discman"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Passives.tick(client);
            while (skill2.wasPressed()) send(3);
            while (jump.wasPressed()) Passives.golemJump(client);
            if (client.player != null && client.player.getVehicle() instanceof discman.GolemEntity
                    && client.currentScreen == null && client.options.attackKey.isPressed() && client.player.age % 4 == 0) send(5);
        });
        KeyBinding next = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.discman.track",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M, "category.discman"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            DiscPlayer.tick(client);
            boolean holding = client.player != null && client.player.getMainHandStack().isOf(Discman.ITEM);
            while (next.wasPressed()) if (holding && DiscPlayer.playing()) DiscPlayer.nextTrack();
            ComboAura.tick(client);
            if (holding && client.currentScreen == null && client.options.attackKey.isPressed()) {
                if (client.player.age % 5 == 0) ClientPlayNetworking.send(Discman.SAW, PacketByteBufs.create());
                boolean beatSwing = false;
                if (DiscPlayer.playing()) {
                    if (DiscPlayer.beatSerial != lastBeatSerial) {
                        lastBeatSerial = DiscPlayer.beatSerial;
                        beatSwing = true;
                    }
                } else if (client.player.age - lastFallbackSwingTick >= 10) {
                    lastFallbackSwingTick = client.player.age;
                    beatSwing = true;
                }
                if (beatSwing) client.player.swingHand(Hand.MAIN_HAND);
            }
        });
    }
}
