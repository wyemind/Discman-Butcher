package discman.client;

import discman.GolemEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3f;

public class GolemRenderer extends EntityRenderer<GolemEntity> {
    public GolemRenderer(EntityRendererFactory.Context ctx) { super(ctx); }
    @Override
    public void render(GolemEntity e, float yaw, float delta, MatrixStack m, VertexConsumerProvider v, int light) {
        m.push();
        m.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-yaw));
        Fx2.golem(new Paint(m, v), e.age + delta, 1);
        m.pop();
        super.render(e, yaw, delta, m, v, light);
    }
    @Override public Identifier getTexture(GolemEntity e) { return PlayerScreenHandler.BLOCK_ATLAS_TEXTURE; }
}
