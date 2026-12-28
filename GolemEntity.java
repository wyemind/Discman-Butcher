package discman;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Ездовой голем ветра изумрудного диска. */
public class GolemEntity extends MobEntity {
    private int life = 1200, slam = -1, cooldown;

    public GolemEntity(EntityType<? extends MobEntity> type, World world) {
        super(type, world);
        stepHeight = 1.25f;
    }
    public static DefaultAttributeContainer.Builder attributes() { return MobEntity.createMobAttributes(); }

    @Override public void tick() {
        super.tick();
        if (world.isClient) return;
        if (cooldown > 0) cooldown--;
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
        if (key == 4 && slam < 0) slam = 24;
        if (key == 5 && cooldown == 0) {
            cooldown = 16;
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
