package discman.client;

import discman.FxEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib3.model.AnimatedGeoModel;

final class AbilityGeoModel extends AnimatedGeoModel<FxEntity> {
    @Override public Identifier getModelLocation(FxEntity e) { return e.model().geometry; }
    @Override public Identifier getTextureLocation(FxEntity e) { return e.model().texture; }
    @Override public Identifier getAnimationFileLocation(FxEntity e) { return e.model().animation; }
}
