package discman.client;

import discman.GolemEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import software.bernie.geckolib3.model.AnimatedGeoModel;
import software.bernie.geckolib3.renderers.geo.GeoEntityRenderer;

/** Голем: модель, текстура и анимации лежат в ресурсах и правятся в Blockbench. */
public class GolemRenderer extends GeoEntityRenderer<GolemEntity> {
    public GolemRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new Model());
        shadowRadius = 1.1f;
    }

    private static class Model extends AnimatedGeoModel<GolemEntity> {
        @Override public Identifier getModelLocation(GolemEntity e) { return new Identifier("discman", "geo/golem.geo.json"); }
        @Override public Identifier getTextureLocation(GolemEntity e) { return new Identifier("discman", "textures/entity/golem.png"); }
        @Override public Identifier getAnimationFileLocation(GolemEntity e) {
            return new Identifier("discman", "animations/golem.animation.json");
        }
    }
}
