package discman.client;

import discman.Discman;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class DiscmanClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        DiscPlayer.setup();
        Discman.CONTROL = DiscPlayer::control;
        BuiltinItemRendererRegistry.INSTANCE.register(Discman.ITEM, new DiscmanRenderer());
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer player) helper.register(new HeldSawFeature(player));
        });
        KeyBinding next = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.discman.track",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M, "category.discman"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            DiscPlayer.tick(client);
            boolean holding = client.player != null && client.player.getMainHandStack().isOf(Discman.ITEM);
            while (next.wasPressed()) if (holding) DiscPlayer.nextTrack();
            if (holding && client.currentScreen == null && client.options.attackKey.isPressed()
                    && client.player.age % 5 == 0) ClientPlayNetworking.send(Discman.SAW, PacketByteBufs.create());
        });
    }
}
