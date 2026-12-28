package discman;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.PlayState;
import software.bernie.geckolib3.core.builder.AnimationBuilder;
import software.bernie.geckolib3.core.builder.ILoopType;
import software.bernie.geckolib3.core.controller.AnimationController;
import software.bernie.geckolib3.core.event.predicate.AnimationEvent;
import software.bernie.geckolib3.core.manager.AnimationData;
import software.bernie.geckolib3.core.manager.AnimationFactory;
import software.bernie.geckolib3.util.GeckoLibUtil;

/** Ездовой голем ветра изумрудного диска. */
public class GolemEntity extends MobEntity implements IAnimatable {
    public static final int PUNCH = 1, SLAM = 2, BUILD = 3;
    private static final TrackedData<Integer> ACTION = DataTracker.registerData(GolemEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private final AnimationFactory factory = GeckoLibUtil.createFactory(this);
    private int actionTicks;
    private int life = 1200, slam = -1, cooldown;

    public GolemEntity(EntityType<? extends MobEntity> type, World world) {
        super(type, world);
        stepHeight = 1.25f;
    }
    public static DefaultAttributeContainer.Builder attributes() { return MobEntity.createMobAttributes(); }

    @Override protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(ACTION, 0);
    }
    public void act(int action, int ticks) {
        dataTracker.set(ACTION, action);
        actionTicks = ticks;
    }

    private <E extends IAnimatable> PlayState movement(AnimationEvent<E> event) {
        event.getController().setAnimation(new AnimationBuilder().addAnimation(
                event.isMoving() ? "animation.golem.walk" : "animation.golem.idle", ILoopType.EDefaultLoopTypes.LOOP));
        return PlayState.CONTINUE;
    }
    private <E extends IAnimatable> PlayState action(AnimationEvent<E> event) {
        int action = dataTracker.get(ACTION);
        if (action == 0) {
            event.getController().markNeedsReload();
            return PlayState.STOP;
        }
        String name = action == PUNCH ? "animation.golem.punch" : action == SLAM ? "animation.golem.slam" : "animation.golem.build";
        event.getController().setAnimation(new AnimationBuilder().addAnimation(name, ILoopType.EDefaultLoopTypes.HOLD_ON_LAST_FRAME));
        return PlayState.CONTINUE;
    }
    @Override public void registerControllers(AnimationData data) {
        data.addAnimationController(new AnimationController<GolemEntity>(this, "movement", 4, this::movement));
        data.addAnimationController(new AnimationController<GolemEntity>(this, "action", 0, this::action));
    }
    @Override public AnimationFactory getFactory() { return factory; }

    @Override public void tick() {
        super.tick();
        if (world.isClient) return;
        if (cooldown > 0) cooldown--;
        if (actionTicks > 0 && --actionTicks == 0) dataTracker.set(ACTION, 0);
        if (--life <= 0) { removeAllPassengers(); discard(); return; }
        if (slam > 0 && --slam == 0) {
            slam = -1;
            strike(6, 24, 0.7);
            ServerWorld w = (ServerWorld) world;
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI / 24;
                w.spawnParticles(ParticleTypes.CLOUD, getX() + Math.cos(a) * 5, getY() + 0.2, getZ() + Math.sin(a) * 5, 3, 0.2, 0.1, 0.2, 0.05);
            }
            playSound(SoundEvents.ENTITY_GENERIC_EXPLODE, 1.5f, 1.3f);
        }
    }

    /** key 4: прыжок (волна при приземлении), key 5: подбросить. */
    public void command(int key) {
        if (key == 4 && slam < 0) {
            slam = 24;
            act(SLAM, 32);
        }
        if (key == 5 && cooldown == 0) {
            cooldown = 16;
            act(PUNCH, 14);
            strike(4.5, 18, 1.0);
            playSound(SoundEvents.ENTITY_IRON_GOLEM_ATTACK, 1.5f, 1f);
        }
    }
    private void strike(double range, float damage, double up) {
        if (!(getFirstPassenger() instanceof PlayerEntity rider)) return;
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(range - 1),
                x -> x != this && x != rider && x.isAlive() && !(x instanceof FxEntity))) {
            e.timeUntilRegen = 0;
            e.damage(DamageSource.player(rider), damage);
            e.addVelocity(0, up, 0);
            e.velocityModified = true;
        }
    }

    @Override public Entity getPrimaryPassenger() { return getFirstPassenger(); }
    @Override public boolean canBeControlledByRider() { return getFirstPassenger() instanceof PlayerEntity; }
    @Override public double getMountedHeightOffset() { return 2.5; }
    @Override public void travel(Vec3d input) {
        if (hasPassengers() && getPrimaryPassenger() instanceof PlayerEntity rider) {
            setYaw(rider.getYaw());
            prevYaw = getYaw();
            bodyYaw = headYaw = getYaw();
            if (isLogicalSideForUpdatingMovement()) {
                setMovementSpeed(0.3f);
                super.travel(new Vec3d(rider.sidewaysSpeed * 0.5, input.y, rider.forwardSpeed));
            } else setVelocity(Vec3d.ZERO);
            return;
        }
        super.travel(input);
    }
    @Override public boolean damage(DamageSource source, float amount) { return false; }
    @Override public boolean handleFallDamage(float distance, float multiplier, DamageSource source) { return false; }
    @Override public boolean shouldSave() { return false; }
}
