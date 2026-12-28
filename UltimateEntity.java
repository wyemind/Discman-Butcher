package discman;

import net.minecraft.entity.EntityType;
import net.minecraft.world.World;
import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.PlayState;
import software.bernie.geckolib3.core.builder.AnimationBuilder;
import software.bernie.geckolib3.core.builder.ILoopType;
import software.bernie.geckolib3.core.controller.AnimationController;
import software.bernie.geckolib3.core.manager.AnimationData;
import software.bernie.geckolib3.core.manager.AnimationFactory;
import software.bernie.geckolib3.util.GeckoLibUtil;

public final class UltimateEntity extends FxEntity implements IAnimatable {
    private final AnimationFactory factory = GeckoLibUtil.createFactory(this);

    public UltimateEntity(EntityType<? extends UltimateEntity> type, World world) {
        super(type, world);
    }

    public Ultimate ultimate() { return Ultimate.fromKind(kind()); }

    @Override public void registerControllers(AnimationData data) {
        data.addAnimationController(new AnimationController<UltimateEntity>(this, "cast", 0, event -> {
            Ultimate ult = ultimate();
            if (ult == null) return PlayState.STOP;
            event.getController().setAnimation(new AnimationBuilder().addAnimation(
                    "animation." + ult.asset + ".cast", ILoopType.EDefaultLoopTypes.HOLD_ON_LAST_FRAME));
            return PlayState.CONTINUE;
        }));
    }

    @Override public AnimationFactory getFactory() { return factory; }
}
