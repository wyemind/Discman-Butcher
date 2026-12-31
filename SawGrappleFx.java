package discman.client;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import discman.Discman;
import discman.FxEntity;
import discman.SawGrapple;
import discman.Skills;
import discman.Skills2;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

final class SawGrappleFx {
    private static final Vec3d UP = new Vec3d(0, 1, 0);
    private static final double TURN = Math.PI * 2;

    private record Style(int metal, int light, double length, double width, double gauge, int sides) {}
    private record Material(int disc, Style style, float time) {}
    private record Chain(Vec3d start, Vec3d entry, Vec3d center, double sag, double radius, double angle) {
        Vec3d line(double f) {
            return start.lerp(entry, f).add(0, -sag * Math.sin(Math.PI * f), 0);
        }

        Vec3d loop(double f) {
            double turn = angle + f * 1.24 * TURN;
            return center.add(Math.cos(turn) * radius, (f - .5) * radius * .62, Math.sin(turn) * radius);
        }
    }

    private static final Style AMETHYST = new Style(0x9E60E4, 0xF5CFFF, .22, .102, .028, 6);
    private static final Style DIAMOND = new Style(0x47BFEA, 0xE2FFFF, .27, .144, .037, 4);
    private static final Style COPPER = new Style(0xC36940, 0x91E6FF, .14, .065, .018, 6);
    private static final Style GOLD = new Style(0xD0911D, 0xFFE99C, .215, .144, .041, 8);
    private static final Style NETHERITE = new Style(0x372B3E, 0xFF7424, .265, .147, .055, 6);
    private static final Style LAPIS = new Style(0x254375, 0x6FEDFF, .255, .13, .036, 10);
    private static final Style EMERALD = new Style(0x247557, 0x9EFFCA, .163, .097, .034, 8);
    private static final Style STEEL = new Style(0x655263, 0xFF567C, .207, .093, .032, 6);

    private SawGrappleFx() {}

    private static final Set<ItemStack> DEPLOYED = Collections.newSetFromMap(new IdentityHashMap<>());

    static void collect(MinecraftClient client) {
        DEPLOYED.clear();
        if (client.world == null) return;
        for (Entity entity : client.world.getEntities()) {
            if (entity instanceof FxEntity fx && fx.kind() == FxEntity.SAW_GRAPPLE
                    && client.world.getEntityById(fx.ownerId()) instanceof LivingEntity owner)
                DEPLOYED.add(owner.getMainHandStack());
        }
    }

    static boolean chainOut(ItemStack saw) { return DEPLOYED.contains(saw); }

    static void render(FxEntity effect, Paint p, Vec3d origin, float time, float delta) {
        if (!(effect.world.getEntityById(effect.ownerId()) instanceof PlayerEntity owner)
                || owner.isInvisible() || !owner.getMainHandStack().isOf(Discman.ITEM)) return;
        Entity target = effect.world.getEntityById(effect.targetId());
        int retract = effect.grappleRetractTick();
        boolean winding = retract >= 0;
        float phase = winding ? retract : time;
        Vec3d start = blade(owner, delta).subtract(origin);
        Vec3d center = target != null && !winding
                ? target.getLerpedPos(delta).add(0, target.getHeight() * .5, 0).subtract(origin) : Vec3d.ZERO;
        float flight = Math.max(1, effect.length());
        double extension = MathHelper.clamp(phase / flight, 0, 1);
        double rewind = winding ? MathHelper.clamp((time - retract) / SawGrapple.RETRACT_TICKS, 0, 1) : 0;
        double wrap = target != null ? MathHelper.clamp((phase - flight) / SawGrapple.WRAP_TICKS, 0, 1)
                * (1 - Math.min(1, rewind * 3)) : 0;
        double radius = target == null ? 0 : target.getWidth() * .66 + .11;
        Vec3d nearSide = start.subtract(center);
        double angle = Math.atan2(nearSide.z, nearSide.x);
        Vec3d entry = target == null ? center : center.add(radius * Math.cos(angle), -.31 * radius, radius * Math.sin(angle));
        if (winding) extension *= 1 - Math.max(0, (rewind - wrap * .30) / (1 - wrap * .30));

        double slack = start.distanceTo(entry) * (1 - wrap) * .065;
        Chain chain = new Chain(start, entry, center, Math.min(.95, slack), radius, angle);
        Material material = new Material(effect.style(), style(effect.style()), time);
        Vec3d tip = section(p, material, chain, extension, false, 0);
        if (wrap > 0) tip = section(p, material, chain, wrap, true, start.distanceTo(entry));
        if (tip.distanceTo(start) > .08) head(p, material, tip, wrap);
    }

    private static Vec3d blade(PlayerEntity owner, float delta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getCameraEntity() == owner && client.options.getPerspective().isFirstPerson()) {
            Vec3d front = owner.getRotationVec(delta), right = front.crossProduct(UP).normalize();
            Vec3d up = right.crossProduct(front);
            Vec3d point = SawMotion.firstPerson(SawMotion.local(Util.getMeasuringTimeMs())).blade(.84, 0);
            return client.gameRenderer.getCamera().getPos().add(right.multiply(point.x))
                    .add(up.multiply(point.y)).add(front.multiply(-point.z));
        }
        Vec3d front = Vec3d.fromPolar(0, owner.bodyYaw);
        Vec3d right = front.crossProduct(UP);
        return owner.getLerpedPos(delta).add(0, owner.getHeight() * .60, 0)
                .add(right.multiply(owner.getMainArm() == Arm.RIGHT ? .37 : -.37)).add(front.multiply(.62));
    }

    private static Style style(int disc) {
        return switch (disc) {
            case Skills.AMETHYST -> AMETHYST;
            case Skills2.DIAMOND -> DIAMOND;
            case Skills.COPPER -> COPPER;
            case Skills.GOLD -> GOLD;
            case Skills2.NETHERITE -> NETHERITE;
            case Skills2.LAPIS -> LAPIS;
            case Skills2.EMERALD -> EMERALD;
            default -> STEEL;
        };
    }

    private static Vec3d section(Paint p, Material m, Chain chain, double progress, boolean looping, double offset) {
        Vec3d end = looping ? chain.loop(progress) : chain.line(progress);
        double distance = progress * (looping ? chain.radius * TURN * 1.24 : chain.start.distanceTo(chain.entry));
        if (distance < .02) return end;
        int count = MathHelper.clamp((int) Math.ceil(distance / (m.style.length * 1.52)), 1, 68);
        Vec3d a = looping ? chain.loop(0) : chain.start;
        for (int i = 0; i < count; i++) {
            double f = progress * (i + 1) / count;
            Vec3d b = looping ? chain.loop(f) : chain.line(f);
            if (a.squaredDistanceTo(b) > 1e-6) {
                double position = offset + distance * i / count;
                link(p, m, a, b, i, position);
            }
            a = b;
        }
        return end;
    }

    private static void link(Paint p, Material m, Vec3d a, Vec3d b, int index, double position) {
        Style s = m.style;
        Vec3d axis = b.subtract(a).normalize();
        Vec3d side = axis.crossProduct(Math.abs(axis.y) > .93 ? new Vec3d(1, 0, 0) : UP).normalize();
        Vec3d other = axis.crossProduct(side);
        Vec3d center = a.lerp(b, .5);
        double phase = m.time * .69 - position * 4.7;
        double shine = Math.pow(.5 + .5 * Math.cos(phase), 3);
        if (m.disc == Skills.COPPER) {
            Vec3d twist = side.multiply(Math.cos(position * 18)).add(other.multiply(Math.sin(position * 18))).multiply(.036);
            Vec3d next = side.multiply(Math.cos(position * 18 + 1.8)).add(other.multiply(Math.sin(position * 18 + 1.8))).multiply(.036);
            p.tube(a.add(twist), b.add(next), .017, .017, 5, s.metal, 255, false);
            p.tube(a.subtract(twist), b.subtract(next), .015, .015, 5, 0x753D36, 255, false);
            p.tube(center.subtract(axis.multiply(.036)), center.add(axis.multiply(.036)), .042, .042, 6, 0xCED8DC, 255, false);
            if (shine > .32) p.link(a.add(twist.multiply(1.7)), b.subtract(next.multiply(1.7)), .028, s.light);
            return;
        }

        if (m.disc == Skills2.EMERALD) {
            center = center.add(side.multiply(Math.sin(index * 2.4 + m.time * .42) * .036));
            Vec3d front = center.add(axis.multiply(.115)), back = center.subtract(axis.multiply(.115));
            p.tube(back, center, .019, .096, 4, s.metal, 255, false);
            p.tube(center, front, .096, .018, 4, Paint.mix(0x168D61, s.light, shine * .78), 255, false);
            p.tube(a, b, .018, .018, 5, 0xD7BB68, 255, false);
            return;
        }

        if ((index & 1) != 0) side = other;
        if (m.disc == Skills.AMETHYST || m.disc == Skills2.DIAMOND) {
            side = side.rotateY((float) (.27 * Math.sin(phase)));
        }
        double size = Math.min(1, a.distanceTo(b) / .16);
        int color = Paint.mix(s.metal, s.light, (m.disc == Skills2.NETHERITE ? .065 : .31) * shine);
        int alpha = m.disc == Skills.AMETHYST ? 179 : m.disc == Skills2.DIAMOND ? 158 : 255;
        double length = Math.max(s.length * .65, a.distanceTo(b) * .64);
        rim(p, center, axis, side, length, s.width * size, s.gauge * size, s.sides, color, alpha);
        if (m.disc == Skills2.NETHERITE) {
            Vec3d crack = center.add(side.multiply(s.width * size));
            p.link(crack.subtract(axis.multiply(length * .51)), crack.add(axis.multiply(length * .43)),
                    .016 + .015 * shine, Paint.mix(0xA6312D, 0xFFAE45, shine));
        } else if (m.disc == Skills2.LAPIS) {
            Vec3d crest = center.add(side.multiply((.095 + .036 * Math.sin(phase)) * size));
            p.ribbon(a, b, crest.subtract(center), other.multiply(.071 * size), s.light, s.metal,
                    70 + (int) (125 * shine), 125);
        } else if (m.disc != Skills2.DIAMOND && m.disc != Skills.AMETHYST) {
            Vec3d joint = center.add(side.multiply(s.width * size));
            p.tube(joint, joint.add(axis.multiply(.071)), .02 * size, .008 * size, 4, s.light, 255, false);
        } else {
            Vec3d glint = center.add(side.multiply(s.width * size));
            p.ribbon(glint.subtract(axis.multiply(length * .52)), glint.add(axis.multiply(length * .43)),
                    other.multiply(.022), other.multiply(.014), s.light, s.metal, 120, 55 + (int) (150 * shine));
        }
    }

    private static void rim(Paint p, Vec3d center, Vec3d axis, Vec3d side,
                            double length, double width, double gauge, int sides, int color, int alpha) {
        Vec3d normal = axis.crossProduct(side).normalize().multiply(gauge * .55);
        for (int i = 0; i < sides; i++) {
            double a = TURN * i / sides, b = TURN * (i + 1) / sides;
            Vec3d outerA = oval(center, axis, side, length, width, a);
            Vec3d outerB = oval(center, axis, side, length, width, b);
            Vec3d innerA = oval(center, axis, side, length - gauge, width - gauge, a);
            Vec3d innerB = oval(center, axis, side, length - gauge, width - gauge, b);
            Vec3d topA = outerA.add(normal), topB = outerB.add(normal);
            Vec3d bottomA = outerA.subtract(normal), bottomB = outerB.subtract(normal);
            p.quad(topA, topB, innerB.add(normal), innerA.add(normal), color, alpha);
            p.quad(bottomA, bottomB, innerB.subtract(normal), innerA.subtract(normal), color, alpha);
            p.quad(topA, topB, bottomB, bottomA, Paint.shade(color, .78f), alpha);
            p.quad(innerA.add(normal), innerB.add(normal), innerB.subtract(normal), innerA.subtract(normal), color, alpha);
        }
    }

    private static Vec3d oval(Vec3d center, Vec3d axis, Vec3d side, double length, double width, double angle) {
        return center.add(axis.multiply(length * Math.cos(angle))).add(side.multiply(width * Math.sin(angle)));
    }

    private static void head(Paint p, Material m, Vec3d tip, double wrap) {
        double close = 1 - wrap * .66;
        if (m.disc == Skills.GOLD) {
            p.box(tip.x, tip.y, tip.z, .19, .14, .17, m.style.metal);
            for (int i = 0; i < 4; i++) {
                Vec3d knuckle = tip.add((i - 1.5) * .048, -.055, .074);
                Vec3d curl = knuckle.add(0, -.089, .071 * close);
                p.tube(knuckle, curl, .025, .02, 5, m.style.light, 255, false);
                p.tube(curl, curl.add(0, -.046, -.067), .02, .014, 5, m.style.metal, 255, false);
            }
            p.tube(tip.add(-.09, -.015, .04), tip.add(-.125 * close, -.102, .117), .03, .019, 6, m.style.light, 255, false);
        } else {
            Vec3d hook = tip.add(0, -.105, 0);
            p.tube(tip.add(0, .13, 0), hook, .057, .065, m.style.sides, m.style.metal, 255, false);
            for (int sign : new int[]{-1, 1}) {
                Vec3d elbow = hook.add(sign * .128 * close, -.037, 0);
                p.tube(hook, elbow, .047, .034, 5, m.style.metal, 255, false);
                p.tube(elbow, elbow.add(-sign * .018, .103, 0), .034, .004, 5, m.style.light, 255, false);
            }
        }
    }
}
