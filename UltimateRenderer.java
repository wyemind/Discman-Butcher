package discman.client;

import discman.UltimateEntity;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import software.bernie.geckolib3.model.AnimatedGeoModel;
import software.bernie.geckolib3.renderers.geo.GeoEntityRenderer;

public final class UltimateRenderer extends GeoEntityRenderer<UltimateEntity> {
    public UltimateRenderer(EntityRendererFactory.Context context) {
        super(context, new Model());
        shadowRadius = 0;
    }

    @Override public boolean shouldRender(UltimateEntity entity, Frustum frustum, double x, double y, double z) {
        return entity.ultimate() != null;
    }

    private static class Model extends AnimatedGeoModel<UltimateEntity> {
        @Override public Identifier getModelLocation(UltimateEntity entity) {
            return new Identifier("discman", "geo/ultimate_" + entity.ultimate().asset + ".geo.json");
        }
        @Override public Identifier getTextureLocation(UltimateEntity entity) {
            return new Identifier("discman", "textures/entity/ultimate_" + entity.ultimate().asset + ".png");
        }
        @Override public Identifier getAnimationFileLocation(UltimateEntity entity) {
            return new Identifier("discman", "animations/ultimate_" + entity.ultimate().asset + ".animation.json");
        }
    }
}
