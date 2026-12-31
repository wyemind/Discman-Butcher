package discman.client;

import discman.Discman;
import discman.PalaceCircuit;
import discman.PalacePanelEntity;
import discman.Skills;
import discman.Skills2;
import java.util.List;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;

final class PalaceRenderer implements BlockEntityRenderer<PalacePanelEntity> {
    PalaceRenderer(BlockEntityRendererFactory.Context context) {}

    @Override public int getRenderDistance() { return 64; }

    @Override public boolean rendersOutsideBoundingBox(PalacePanelEntity panel) { return panel.node() < 0; }

    @Override public void render(PalacePanelEntity panel, float delta, MatrixStack matrices,
                                 VertexConsumerProvider buffers, int light, int overlay) {
        if (panel.getWorld() == null) return;
        int theme = panel.theme(), room = panel.room(), node = panel.node();
        Paint paint = new Paint(matrices, buffers);
        float time = (panel.getWorld().getTime() % 6000) + delta;
        if (room >= 0 && room < 3) {
            PalacePanelEntity master = panel.controller();
            if (master != null) {
                if (theme == Skills2.DIAMOND) {
                    if (node < 0 && (master.activeTrial() || master.done())) {
                        List<BlockPos> path = PalaceCircuit.trace(panel.origin(), room, panel.settings()).points();
                        Vec3d base = Vec3d.of(panel.getPos());
                        for (int i = 1; i < path.size(); i++) {
                            Vec3d a = Vec3d.ofCenter(path.get(i - 1)).subtract(base);
                            Vec3d b = Vec3d.ofCenter(path.get(i)).subtract(base);
                            paint.beam(a, b, .053, 0xD4FBFF, 0x79BDFF);
                            for (int pulse = 0; pulse < 2; pulse++) {
                                double f = (time * .043 + pulse * .5 + i * .12) % 1;
                                Vec3d spark = a.lerp(b, f);
                                paint.ball(spark, .058, .058, .058, 0xFFFFFF, 118, true);
                            }
                        }
                    } else if (node >= 0) {
                        boolean flipped = (master.settings() & 1 << node) != 0;
                        matrices.push();
                        matrices.translate(.5, .47, .5);
                        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(flipped ? 45 : -45));
                        paint.box(0, 0, 0, .74, .83, .103, 0xC5EDF5);
                        paint.box(0, 0, .057, .61, .68, .035, 0x78ABDB);
                        matrices.pop();
                    }
                } else if (node >= 0) {
                    control(paint, theme, node, master, time);
                }
            }
        }
        paint.flush();
    }

    private static void control(Paint p, int theme, int node, PalacePanelEntity master, float time) {
        boolean ready = master.correct(node);
        int color = ready ? Discman.COLORS[theme] : 0x42546B;
        if (theme == Skills.GOLD && node < 3) {
            int amount = master.setting(node);
            for (int j = 0; j < amount; j++) {
                p.box(.50 - .08 * (j & 1), .92 + j * .097, .50, .33, .072, .22, 0xE2B55D);
                p.box(.50 - .08 * (j & 1), .963 + j * .097, .50, .31, .024, .20, 0xFFD890);
            }
        } else if (theme == Skills.COPPER && node < 3) {
            double a = master.setting(node) * Math.PI / 2;
            Vec3d from = new Vec3d(.5, .94, .5);
            Vec3d tip = from.add(Math.sin(a) * .34, 0, -Math.cos(a) * .34);
            p.tube(from.add(0, -.09, 0), from.add(0, .08, 0), .108, .097, 8, 0x95674F, 255, false);
            p.link(from, tip, .084, ready ? 0xAAE7FA : 0xC47A52);
            if (ready && master.activeTrial()) {
                double pulse = .38 + .43 * Math.sin(time * .173 + node);
                Vec3d root = from.add(0, .09, 0);
                Vec3d far = root.add(0, .25 + Math.abs(pulse) * .18, 0);
                p.link(root, root.lerp(far, .52).add(.11 * pulse, 0, .11 * pulse), .032, 0x80DAFF);
                p.link(root.lerp(far, .52).add(.11 * pulse, 0, .11 * pulse), far, .037, 0xE0FCFF);
            }
        } else {
            Vec3d hub = new Vec3d(.5, 1.02, .5);
            p.ball(hub, .114, .094, .114, color, 255, false);
            if (ready) p.ring(hub, .17 + .022 * Math.sin(time * .17), .023, .2, time * .03, color, 160);
        }
    }

    static void echo(Paint p, float yaw, float time) {
        var matrices = p.m;
        matrices.push();
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-yaw));
        double swing = Math.sin(time * .14) * .14;
        int near = 0xBA82F7, rim = 0xE8D0FF;
        p.tube(new Vec3d(0, .67, 0), new Vec3d(0, 1.39, 0), .21, .29, 6, near, 128, false);
        p.tube(new Vec3d(0, 1.43, 0), new Vec3d(0, 1.80, 0), .209, .147, 6, rim, 148, false);
        for (int side : new int[]{-1, 1}) {
            Vec3d shoulder = new Vec3d(side * .272, 1.32, 0);
            p.tube(shoulder, shoulder.add(side * .075, -.54, side * swing), .098, .069, 5, rim, 123, false);
            Vec3d hip = new Vec3d(side * .137, .78, 0);
            p.tube(hip, hip.add(.015, -.67, -side * swing), .104, .082, 5, near, 120, false);
        }
        p.ring(new Vec3d(0, .056, 0), .31 + .037 * Math.sin(time * .11), .028, 0, time * .021, near, 180);
        matrices.pop();
    }
}
