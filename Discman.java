package discman;

import java.util.function.Consumer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.World;

/** Discman Butcher: пила-плеер. */
public class Discman implements ModInitializer {
    public static final Identifier SAW = new Identifier("discman", "saw");
    /** Клиент подставляет сюда плеер. true = игрок приседает (сменить диск). */
    public static Consumer<Boolean> CONTROL = sneaking -> {};

    public static final Item ITEM = new SwordItem(ToolMaterials.NETHERITE, 8, -2.4f,
            new Item.Settings().group(ItemGroup.COMBAT).fireproof()) {
        @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            if (world.isClient) CONTROL.accept(user.isSneaking());
            return TypedActionResult.consume(user.getStackInHand(hand));
        }
    };

    @Override
    public void onInitialize() {
        Registry.register(Registry.ITEM, new Identifier("discman", "discman_butcher"), ITEM);
        ServerPlayNetworking.registerGlobalReceiver(SAW, (server, player, handler, buf, sender) ->
                server.execute(() -> saw(player)));
    }

    private static void saw(ServerPlayerEntity p) {
        if (!p.getMainHandStack().isOf(ITEM) || p.isSpectator()) return;
        Vec3d eye = p.getEyePos(), look = p.getRotationVector();
        for (LivingEntity e : p.getWorld().getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(4),
                x -> x != p && x.isAlive())) {
            Vec3d to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() > 4 || to.normalize().dotProduct(look) < 0.6 || !p.canSee(e)) continue;
            if (e.damage(DamageSource.player(p), 6))
                p.getWorld().spawnParticles(ParticleTypes.CRIT, e.getX(), e.getBodyY(0.5), e.getZ(), 8, 0.3, 0.3, 0.3, 0.1);
        }
        p.world.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLOCK_GRINDSTONE_USE,
                p.getSoundCategory(), 0.7f, 1.6f);
    }
}
