package discman.client;

import discman.EmeraldHalo;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;

final class EmeraldHaloRenderer {
    private static final int[] ORBIT_SLOTS = {0, 3, 6, 1, 4, 7, 2, 5};
    private static final float[][] CUT = {
            {-.70f, -1}, {.70f, -1}, {1, -.68f}, {1, .68f},
            {.70f, 1}, {-.70f, 1}, {-1, .68f}, {-1, -.68f}
    };
    private static final int[] FACETS = {
            0x3BDF96, 0x137856, 0x19A87B, 0x064C40, 0x117A57, 0x2BB48B, 0x075542, 0x6CEBB2
    };

    private EmeraldHaloRenderer() {}

    static void render(Paint paint, MatrixStack matrices, int signal, float age, float delta) {
        int count = EmeraldHalo.stones(signal);
        int fall = EmeraldHalo.fallTime(signal);
        for (int i = 0; i < count; i++) {
            float arrive = MathHelper.clamp((EmeraldHalo.revealTime(signal) + delta - i * EmeraldHalo.ARRIVAL_SPACING)
                    / EmeraldHalo.ARRIVAL_LENGTH, 0, 1);
            if (arrive <= 0) continue;
            float grow = arrive * arrive * (3 - 2 * arrive);
            float drop = fall == 0 ? 0 : Math.max(0, fall + delta - i * 1.65f);
            float fading = 1 - MathHelper.clamp((drop - 14) / 13f, 0, 1);
            if (fading <= 0) continue;
            double orbit = (age - drop) * .066 + Math.PI * ORBIT_SLOTS[i] / 4;
            double radius = .387 + .060 * (1 - grow) + drop * .014;
            double bob = Math.sin((age - drop) * .091 + i * 1.62) * .034;
            double height = -.633 + bob + .215 * (1 - grow) + drop * drop * .0035;
            double scale = (.76 + (i % 3) * .115) * grow;
            matrices.push();
            matrices.translate(Math.cos(orbit) * radius, height, Math.sin(orbit) * radius);
            matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion((age - drop) * (4 + i % 2) + i * 51 + drop * 9));
            matrices.multiply(Vec3f.POSITIVE_Z.getDegreesQuaternion(11 * MathHelper.sin(age * .055f + i) + drop * (i % 2 == 0 ? 13 : -16)));
            matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(9 + drop * 6));
            matrices.scale((float) scale, (float) scale, (float) scale);
            gem(paint, age, i, (int) (254 * fading * grow));
            matrices.pop();
        }
    }

    private static void gem(Paint p, float age, int index, int alpha) {
        Vec3d front = new Vec3d(0, 0, -.046);
        Vec3d back = new Vec3d(0, 0, .046);
        for (int i = 0; i < CUT.length; i++) {
            int k = (i + 1) % CUT.length;
            Vec3d rimA = bevel(i, 1, 0), rimB = bevel(k, 1, 0);
            Vec3d topA = bevel(i, .70, -.038), topB = bevel(k, .70, -.038);
            Vec3d baseA = bevel(i, .49, .043), baseB = bevel(k, .49, .043);
            double sheen = Math.pow(.5 + .5 * Math.cos(age * .082 + index * 1.31 + i * .79), 4);
            int tint = FACETS[i];
            int ridge = Paint.mix(tint, 0xADFFD3, .15 + sheen * .46);
            int table = Paint.mix(0x146B51, 0x70DDB0, .26 + sheen * .45);
            p.quad4(rimB, rimA, topA, topB, Paint.shade(tint, .69f), tint, ridge, ridge, alpha);
            p.quad4(rimA, rimB, baseB, baseA, Paint.shade(tint, .64f), tint, tint, 0x097153, alpha);
            p.quad4(front, topB, topA, front, 0x267F65, ridge, table, 0x267F65, alpha);
            p.quad4(back, baseA, baseB, back, 0x093629, ridge, tint, 0x093629, alpha);
        }
    }

    private static Vec3d bevel(int point, double inset, double depth) {
        return new Vec3d(CUT[point][0] * .054 * inset, CUT[point][1] * .072 * inset, depth);
    }
}
