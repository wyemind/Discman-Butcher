package discman.client;

import discman.DiscDeviceEntity;
import discman.Discman;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3f;

final class DiscDeviceRenderer implements BlockEntityRenderer<DiscDeviceEntity> {
    DiscDeviceRenderer(BlockEntityRendererFactory.Context context) {}

    @Override public void render(DiscDeviceEntity device, float delta, MatrixStack matrices,
                                 VertexConsumerProvider buffers, int light, int overlay) {
        if (device.getWorld() == null) return;
        float time = (device.getWorld().getTime() % 12000) + delta;
        var state = device.getCachedState();
        matrices.push();
        matrices.translate(.5, 0, .5);
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-state.get(Properties.HORIZONTAL_FACING).asRotation()));
        Paint paint = new Paint(matrices, buffers);
        if (device.stand()) {
            showCollection(device, paint, matrices, buffers, time, light, overlay);
        } else {
            int disc = device.sceneDisc();
            boolean window = state.get(Properties.ATTACHED);
            if (disc >= 0) {
                if (window) {
                    matrices.translate(0, .166, -.298);
                    matrices.scale(.373f, .472f, .140f);
                } else {
                    matrices.translate(0, .331, 0);
                    matrices.scale(.437f, .455f, .437f);
                }
                DiscScenes.render(paint, disc, time, window);
            } else if (window) {
                paint.box(0, .5, -.348, .744, .744, .02, 0x141C2E);
            }
        }
        paint.flush();
        matrices.pop();
    }

    private static void showCollection(DiscDeviceEntity device, Paint paint, MatrixStack matrices,
                                       VertexConsumerProvider buffers, float time, int light, int overlay) {
        for (int i = 0; i < Discman.DISCS.length; i++) {
            double x = i < 4 ? (i - 1.5) * .172 : (i - 5) * .177;
            double y = i < 4 ? .658 : .345;
            double z = -.299;
            boolean selected = i == device.activeSlot();
            Vec3d center = new Vec3d(x, y, z);
            int color = selected ? Discman.COLORS[i] : 0x273446;
            paint.tube(center.add(0, 0, -.014), center.add(0, 0, .005), .078, .078, 12, color, 255, false);
            if (device.occupied(i)) {
                matrices.push();
                matrices.translate(x, y, z + .009);
                matrices.scale(.9f, .9f, .9f);
                var mesh = new DiscmanRenderer.Mesh(matrices, buffers.getBuffer(
                        RenderLayer.getEntityCutoutNoCull(DiscmanRenderer.WHITE)),
                        selected ? LightmapTextureManager.MAX_LIGHT_COORDINATE : light, overlay);
                SawDiscModels.render(mesh, i, Vec3d.ZERO, 1, selected ? time * .05f : 0, selected ? .29f : 0);
                matrices.pop();
            }
            if (device.complete()) {
                double offset = (i - 3) * .089;
                paint.box(offset, .201, -.222, .055, .025, .02, selected ? Discman.COLORS[i] : 0x335463);
            }
        }
    }

    @Override public int getRenderDistance() { return 36; }
}
