package discman.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;

/** Temporarily forces third-person view while the netherite phase move is active. */
public final class PhaseCamera {
    private static boolean active;
    private static Perspective previous = Perspective.FIRST_PERSON;
    private static int startedAt;

    private PhaseCamera() {}

    public static void setActive(boolean value) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (value) {
            if (client.player == null) return;
            if (!active) previous = client.options.getPerspective();
            active = true;
            startedAt = client.player.age;
            client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
        } else {
            restore(client);
        }
    }

    public static void tick(MinecraftClient client) {
        if (!active) return;
        if (client.player == null || client.world == null || client.player.age - startedAt > 190) {
            restore(client);
        } else if (client.options.getPerspective() != Perspective.THIRD_PERSON_BACK) {
            client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
        }
    }

    public static boolean isActive() { return active; }

    private static void restore(MinecraftClient client) {
        if (!active) return;
        active = false;
        client.options.setPerspective(previous);
    }
}
