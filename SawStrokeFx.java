package discman.client;

import discman.Skills;
import discman.Skills2;
import net.minecraft.util.math.Vec3d;

final class SawStrokeFx {
    record Edge(Vec3d tip, Vec3d base) {
        Vec3d point(double f) { return tip.lerp(base, f); }
    }

    private SawStrokeFx() {}

    static void segment(Paint p, int disc, Edge a, Edge b, int step, int opacity) {
        Vec3d motion = b.tip.subtract(a.tip);
        Vec3d blade = b.base.subtract(b.tip);
        if (motion.lengthSquared() < 1e-6) return;
        switch (disc) {
            case Skills.AMETHYST -> {
                double offset = .07 + .24 * (step % 3);
                Vec3d low = a.point(offset), high = b.point(offset);
                Vec3d crystal = high.add(blade.multiply(.27)).subtract(motion.multiply(.45));
                p.add(low, high, crystal, low.add(blade.multiply(.11)), 0xD6A4FF, 0x6533EB, opacity, 0);
                if (step % 2 == 0) p.add(low, high, high.add(motion.multiply(.7)), high.add(motion.multiply(.12)).subtract(blade.multiply(.08)),
                        0xA368F4, 0xB55AE4, opacity * 4 / 5, 0);
            }
            case Skills2.DIAMOND -> {
                p.add(a.tip, b.tip, b.point(.51), a.point(.39), 0xB0F8FF, 0x478CE0, opacity, 0);
                if (step % 2 == 0) {
                    Vec3d chip = b.point(.27).add(motion.multiply(.63));
                    p.add(a.point(.44), b.point(.36), chip.subtract(blade.multiply(.24)), chip,
                            0x72D7F2, 0xB5F8FF, opacity / 2, opacity);
                }
            }
            case Skills.COPPER -> {
                Vec3d start = a.point(step % 2 == 0 ? .08 : .19);
                Vec3d end = b.point(step % 2 == 0 ? .19 : .08);
                Vec3d turn = start.lerp(end, .52).add(blade.multiply(.06 * (step % 2 == 0 ? 1 : -1)));
                Vec3d feather = blade.multiply(.055);
                p.ribbon(start, turn, feather, feather, 0x9DEFFF, 0x4156EC, opacity * 3 / 4, opacity);
                p.ribbon(turn, end, feather, feather, 0xB4EAFF, 0x426CF8, opacity, opacity * 3 / 4);
                if (step % 2 == 1) p.ribbon(turn, end.add(blade.multiply(.36)), feather.multiply(.67), Vec3d.ZERO,
                        0x69C3FF, 0x514BE3, opacity * 2 / 3, 0);
            }
            case Skills.GOLD -> {
                p.add(a.point(.04), b.point(.04), b.point(.16), a.point(.16), 0xFFEEAA, 0xE98A2F, opacity, opacity / 5);
                p.add(a.point(.29), b.point(.29), b.point(.42), a.point(.42), 0xFFC768, 0xD86D27, opacity * 3 / 4, 0);
                if (step % 2 == 1) {
                    Vec3d middle = a.point(.23).lerp(b.point(.23), .5);
                    p.glow(middle.add(blade.multiply(.22)), middle.add(motion.multiply(.67)),
                            middle.subtract(blade.multiply(.17)), middle.subtract(motion.multiply(.66)), 0xFFE589, opacity);
                }
            }
            case Skills2.NETHERITE -> {
                Vec3d tongue = b.point(.08).add(motion.multiply(.78)).add(blade.multiply(step % 3 * .13 + .10));
                p.add(a.tip, b.tip, tongue, a.point(.54), 0xFFC260, 0xEF3532, opacity, 0);
                p.add(a.point(.26), b.point(.26), tongue.add(blade.multiply(.08)), a.point(.49),
                        0xFF7034, 0xB12B44, opacity / 2, 0);
            }
            case Skills2.LAPIS -> {
                double curl = .46 + .15 * Math.sin(step * .92);
                p.add(a.point(.09), b.point(.04), b.point(curl), a.point(curl * .86), 0x47DDFC, 0x2858CC, opacity, 0);
                p.add(a.point(.28), b.point(.22), b.point(.36), a.point(.40), 0xACF5EF, 0x637CF8, opacity * 2 / 3, 0);
                if (step % 2 == 0) p.glow(a.tip, b.tip, b.tip.subtract(blade.multiply(.09)), a.tip.add(blade.multiply(.10)),
                        0x8DEFFF, opacity * 3 / 4);
            }
            case Skills2.EMERALD -> {
                p.add(a.point(.18), b.point(.18), b.point(.29), a.point(.28), 0x5DD89A, 0x2F795E, opacity, 0);
                Vec3d root = a.point(.21);
                Vec3d tip = b.point(step % 2 == 0 ? .55 : -.09).add(motion.multiply(.24));
                Vec3d middle = root.lerp(tip, .54);
                p.add(root, middle.add(motion.multiply(.48)), tip, middle.subtract(motion.multiply(.56)),
                        0x458A61, 0x91EFB0, opacity / 2, opacity);
            }
            default -> p.add(a.tip, b.tip, b.point(.39), a.point(.39), 0xF0617D, 0xA72F49, opacity, 0);
        }
    }
}
