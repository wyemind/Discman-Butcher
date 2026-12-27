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

/** Видимая часть способностей: молнии, шар, лучи и декорации ульт. */
public class FxEntity extends MobEntity {
    public static final int BOLT = 1, ORB = 2, BEAM = 3, BIG_BEAM = 4, COPPER = 5, AMETHYST = 6, GOLD = 7;
    private static final TrackedData<Integer> KIND = DataTracker.registerData(FxEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> OWNER = DataTracker.registerData(FxEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> TARGET = DataTracker.registerData(FxEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> YAW = DataTracker.registerData(FxEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> PITCH = DataTracker.registerData(FxEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> LENGTH = DataTracker.registerData(FxEntity.class, TrackedDataHandlerRegistry.FLOAT);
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
    }
    public int kind() { return dataTracker.get(KIND); }
    public int ownerId() { return dataTracker.get(OWNER); }
    public int targetId() { return dataTracker.get(TARGET); }
    public float aimYaw() { return dataTracker.get(YAW); }
    public float aimPitch() { return dataTracker.get(PITCH); }
    public float length() { return dataTracker.get(LENGTH); }
    public void set(int kind, int owner, int target, int life) {
        dataTracker.set(KIND, kind);
        dataTracker.set(OWNER, owner);
        dataTracker.set(TARGET, target);
        this.life = life;
    }
    public void aim(float yaw, float pitch, float length) {
        dataTracker.set(YAW, yaw);
        dataTracker.set(PITCH, pitch);
        dataTracker.set(LENGTH, length);
    }

    @Override public void tick() {
        super.tick();
        if (world.isClient) return;
        if (--life <= 0) { discard(); return; }
        if (velocity != Vec3d.ZERO) setPosition(getX() + velocity.x, getY() + velocity.y, getZ() + velocity.z);
    }
    @Override public boolean damage(DamageSource source, float amount) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean collides() { return false; }
    @Override public boolean shouldSave() { return false; }
}
