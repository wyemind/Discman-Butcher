package discman.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import discman.client.CineAtmosphere;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BackgroundRenderer.class)
public abstract class CineFogMixin {
    @Shadow private static float red;
    @Shadow private static float green;
    @Shadow private static float blue;

    @Inject(method = "render", at = @At("RETURN"))
    private static void discman$color(Camera camera, float delta, ClientWorld world, int viewDistance,
                                      float skyDarkness, CallbackInfo info) {
        int color = CineAtmosphere.fogColor();
        if (color < 0) return;
        red = (color >> 16 & 255) / 255f;
        green = (color >> 8 & 255) / 255f;
        blue = (color & 255) / 255f;
        RenderSystem.clearColor(red, green, blue, 0);
    }

    @Inject(method = "applyFog", at = @At("RETURN"))
    private static void discman$terrain(Camera camera, BackgroundRenderer.FogType type, float distance,
                                        boolean thickFog, CallbackInfo info) {
        if (type != BackgroundRenderer.FogType.FOG_TERRAIN || !CineAtmosphere.active()) return;
        RenderSystem.setShaderFogStart(Math.min(42, distance * .62f));
        RenderSystem.setShaderFogEnd(Math.min(92, distance * .92f));
    }
}
