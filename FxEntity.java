package discman;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import software.bernie.geckolib3.core.AnimationState;
import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.PlayState;
import software.bernie.geckolib3.core.builder.AnimationBuilder;
import software.bernie.geckolib3.core.builder.ILoopType;
import software.bernie.geckolib3.core.controller.AnimationController;
import software.bernie.geckolib3.core.manager.AnimationData;
import software.bernie.geckolib3.core.manager.AnimationFactory;
import software.bernie.geckolib3.util.GeckoLibUtil;

/** Видимая часть способностей: молнии, шар, лучи и декорации ульт. */
public class FxEntity extends MobEntity implements IAnimatable {
    public static final int BOLT = 1, ORB = 2, BEAM = 3, BIG_BEAM = 4, COPPER = 5, AMETHYST = 6, GOLD = 7,
            SLASH = 8, SHARD = 9, ICEWAVE = 10, CREEPER = 11, PUDDLE = 12, MAGMA = 13, BREATH = 14,
            EMERALD_STAGE = 15, LAPIS_STAGE = 16, DIAMOND_STAGE = 17, NETHER_STAGE = 18, MAGMA_TRAIL = 19,
            MIDAS_HAND = 20, COPPER_DASH = 22, DASH_STRIKE = 23, COPPER_CONTACT = 24, COPPER_FINISH = 25,
            COPPER_WAKE = 26, DISC_FINISH = 27, SAW_GRAPPLE = 28, NETHERITE_LEAP = 29, PALACE_ECHO = 30,
            RECORD_COPPER = 31, RECORD_GOLD = 32, RECORD_DIAMOND = 33, RECORD_LAPIS = 34,
            RECORD_EMERALD = 35, RECORD_NETHERITE = 36;
    public float damage;
    public net.minecraft.entity.LivingEntity homing;
    private final java.util.Set<java.util.UUID> struck = new java.util.HashSet<>();
    private static final TrackedData<Integer> KIND = DataTracker.registerData(FxEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> OWNER = DataTracker.registerData(FxEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> TARGET = DataTracker.registerData(FxEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> YAW = DataTracker.registerData(FxEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> PITCH = DataTracker.registerData(FxEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> LENGTH = DataTracker.registerData(FxEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Integer> START = DataTracker.registerData(FxEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> STYLE = DataTracker.registerData(FxEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> GRAPPLE_RETRACT = DataTracker.registerData(FxEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private final AnimationFactory factory = GeckoLibUtil.createFactory(this);
    private float frameTick;
    public int life = 20;
    public Vec3d velocity = Vec3d.ZERO;

    public FxEntity(EntityType<? extends MobEntity> type, World world) {
        super(type, world);
        noClip = true;
        setNoGravity(true);
    }
    public static DefaultAttributeContainer.Builder attributes() { return MobEntity.createMobAttributes(); }

    @Override protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(KIND, 0);
        dataTracker.startTracking(OWNER, -1);
        dataTracker.startTracking(TARGET, -1);
        dataTracker.startTracking(YAW, 0f);
        dataTracker.startTracking(PITCH, 0f);
        dataTracker.startTracking(LENGTH, 0f);
        dataTracker.startTracking(START, 0);
        dataTracker.startTracking(STYLE, -1);
        dataTracker.startTracking(GRAPPLE_RETRACT, -1);
    }
    public int kind() { return dataTracker.get(KIND); }
    public int ownerId() { return dataTracker.get(OWNER); }
    public int targetId() { return dataTracker.get(TARGET); }
    public float aimYaw() { return dataTracker.get(YAW); }
    public float aimPitch() { return dataTracker.get(PITCH); }
    public float length() { return dataTracker.get(LENGTH); }
    public int style() { return dataTracker.get(STYLE); }
    public int grappleRetractTick() { return dataTracker.get(GRAPPLE_RETRACT); }
    void retractGrapple(int tick) { dataTracker.set(GRAPPLE_RETRACT, tick); }
    public void style(int value) { dataTracker.set(STYLE, value); }
    public void set(int kind, int owner, int target, int life) {
        dataTracker.set(KIND, kind);
        dataTracker.set(OWNER, owner);
        dataTracker.set(TARGET, target);
        dataTracker.set(START, (int) world.getTime());
        this.life = life;
    }
    public void aim(float yaw, float pitch, float length) {
        dataTracker.set(YAW, yaw);
        dataTracker.set(PITCH, pitch);
        dataTracker.set(LENGTH, length);
    }

    public AbilityModel model() { return AbilityModel.of(kind()); }

    public float renderTick(float delta) {
        frameTick = Math.max(0, (int) world.getTime() - dataTracker.get(START)) + delta;
        return frameTick;
    }

    @Override public void registerControllers(AnimationData data) {
        data.addAnimationController(new AnimationController<FxEntity>(this, "cast", 0, event -> {
            AbilityModel model = model();
            if (model == null) return PlayState.STOP;
            event.getController().setAnimation(new AnimationBuilder().addAnimation(model.clip, model.loop
                    ? ILoopType.EDefaultLoopTypes.LOOP : ILoopType.EDefaultLoopTypes.HOLD_ON_LAST_FRAME));
            return PlayState.CONTINUE;
        }) {
            @Override protected double adjustTick(double tick) {
                double elapsed = super.adjustTick(tick);
                // Одноразовые клипы используют время появления эффекта на сервере.
                return getAnimationState() == AnimationState.Running && !model().loop ? frameTick : elapsed;
            }
        });
    }

    @Override public AnimationFactory getFactory() { return factory; }

    @Override public void tick() {
        super.tick();
        if (world.isClient) return;
        if (--life <= 0) { discard(); return; }
        if (velocity != Vec3d.ZERO) setPosition(getX() + velocity.x, getY() + velocity.y, getZ() + velocity.z);
        if (damage > 0 || kind() == CREEPER) attack();
    }
    private void attack() {
        net.minecraft.entity.Entity o = world.getEntityById(ownerId());
        if (!(o instanceof net.minecraft.server.network.ServerPlayerEntity owner)) return;
        if (kind() == CREEPER) { // бежит к цели и взрывается без разрушения блоков
            if (homing == null || !homing.isAlive()) { discard(); return; }
            Vec3d to = homing.getPos().subtract(getPos());
            if (to.length() > 1.3) {
                Vec3d step = to.normalize().multiply(0.3);
                setPosition(getX() + step.x, getY() + step.y, getZ() + step.z);
                setYaw((float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90);
                return;
            }
            ((net.minecraft.server.world.ServerWorld) world).spawnParticles(net.minecraft.particle.ParticleTypes.EXPLOSION,
                    getX(), getY() + 0.5, getZ(), 6, 0.6, 0.6, 0.6, 0);
            playSound(net.minecraft.sound.SoundEvents.ENTITY_GENERIC_EXPLODE, 1, 1.5f);
            homing.timeUntilRegen = 0;
            PassiveArmor.strike(owner, homing, DamageSource.player(owner), 30);
            discard();
            return;
        }
        double reach = kind() == SLASH ? 1.8 : kind() == PUDDLE ? 0.5 : 0.4;
        for (net.minecraft.entity.LivingEntity e : world.getEntitiesByClass(net.minecraft.entity.LivingEntity.class,
                getBoundingBox().expand(reach, kind() == SLASH ? 0.8 : 0.4, reach),
                x -> x != owner && x.isAlive() && !(x instanceof FxEntity))) {
            if (kind() == PUDDLE) {
                if (age % 10 == 0) { PassiveArmor.strike(owner, e, DamageSource.player(owner), damage); e.setOnFireFor(3); }
            } else if (struck.add(e.getUuid())) {
                e.timeUntilRegen = 0;
                PassiveArmor.strike(owner, e, DamageSource.player(owner), damage);
                if (kind() == SHARD) { discard(); return; }
            }
        }
    }
    @Override public boolean damage(DamageSource source, float amount) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean collides() { return false; }
    @Override public boolean shouldSave() { return false; }
}
