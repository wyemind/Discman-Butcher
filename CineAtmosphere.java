package discman.client;

import com.mojang.blaze3d.systems.RenderSystem;
import discman.FxEntity;
import discman.SolarDive;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Matrix4f;
import net.minecraft.util.math.Vec3f;

/** Дальний фон рисуется до мира, без записи в буфер глубины. */
public final class CineAtmosphere {
    private static final Identifier CLOUDS = texture("cloud_layer");
    private static final double[][][] DOME = dome();
    private CineAtmosphere() {}

    private enum Theme {
        COPPER("copper", 0x7EA4C4, 0x456071, 0.63f, 0.0014f),
        AMETHYST("amethyst", 0xB18CCE, 0x5D4974, 0.30f, 0.00055f),
        GOLD("gold", 0xFFE1AA, 0xB58070, 0.64f, 0.00084f),
        LAPIS("lapis", 0x7E9AB9, 0x3E5269, 0.76f, 0.0021f),
        DIAMOND("diamond", 0xB7DCEB, 0x66849F, 0.40f, 0.00094f),
        EMERALD("emerald", 0xB9D2B9, 0x678677, 0.56f, 0.0012f),
        NETHER("nether", 0xC47560, 0x754849, 0.66f, 0.0018f);

        final Identifier sky;
        final int tint, haze;
        final float strength, speed;

        Theme(String name, int tint, int haze, float strength, float speed) {
            sky = texture(name);
            this.tint = tint;
            this.haze = haze;
            this.strength = strength;
            this.speed = speed;
        }
    }

    private static Theme currentTheme() {
        return switch (CineCamera.activeShot()) {
            case FxEntity.COPPER -> Theme.COPPER;
            case FxEntity.AMETHYST -> Theme.AMETHYST;
            case FxEntity.GOLD -> Theme.GOLD;
            case FxEntity.LAPIS_STAGE -> Theme.LAPIS;
            case FxEntity.DIAMOND_STAGE -> Theme.DIAMOND;
            case FxEntity.EMERALD_STAGE -> Theme.EMERALD;
            case FxEntity.NETHER_STAGE -> Theme.NETHER;
            default -> null;
        };
    }

    public static boolean active() { return currentTheme() != null; }

    public static int fogColor() {
        Theme theme = currentTheme();
        if (theme == null) return -1;
        return theme == Theme.NETHER ? Paint.mix(theme.haze, 0xFFAD67, flash(theme, CineCamera.time())) : theme.haze;
    }

    public static boolean draw(MatrixStack matrices, float delta, Runnable setupFog) {
        Theme theme = currentTheme();
        if (theme == null) return false;
        setupFog.run();
        float t = CineCamera.time() + delta;
        float flash = flash(theme, t);
        matrices.push();
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion(-CineCamera.sceneYaw()));
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.enableTexture();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            Matrix4f matrix = matrices.peek().getPositionMatrix();
            RenderSystem.setShaderColor(0.94f + flash * 0.06f, 0.95f + flash * 0.05f, 0.98f + flash * 0.02f, 1);
            layer(matrix, theme.sky, 0, 0, 0);
            cloudColor(theme.tint, theme.strength * 0.47f, flash);
            layer(matrix, CLOUDS, t * theme.speed * 0.40f + 0.13f, 0.066f, 2);
            cloudColor(theme.tint, theme.strength, flash);
            layer(matrix, CLOUDS, -t * theme.speed + 0.56f, -0.02f, 1);
        } finally {
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.disableBlend();
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            matrices.pop();
        }
        return true;
    }

    private static void cloudColor(int tint, float alpha, float flash) {
        float boost = 1 + flash * 0.53f;
        RenderSystem.setShaderColor(Math.min(1, (tint >> 16 & 255) / 255f * boost),
                Math.min(1, (tint >> 8 & 255) / 255f * boost), Math.min(1, (tint & 255) / 255f * boost), alpha);
    }

    private static float flash(Theme theme, float time) {
        if (theme == Theme.NETHER) {
            float sinceImpact = time - SolarDive.IMPACT;
            return sinceImpact >= 0 ? 0.76f * (float) Math.exp(-sinceImpact / 9.0) : 0;
        }
        if (theme != Theme.COPPER && theme != Theme.LAPIS) return 0;
        float phase = (time + 9) % (theme == Theme.COPPER ? 33 : 50);
        return (float) Math.exp(-Math.abs(phase - 12) * 0.72);
    }

    private static Identifier texture(String name) {
        return new Identifier("discman", "textures/atmosphere/" + name + ".png");
    }

    private static double[][][] dome() {
        double[][][] points = new double[25][49][3];
        for (int row = 0; row <= 24; row++) {
            double latitude = Math.PI * (0.5 - row / 24.0);
            for (int col = 0; col <= 48; col++) {
                double longitude = Math.PI * 2 * col / 48.0;
                points[row][col] = new double[]{54 * Math.cos(latitude) * Math.sin(longitude),
                        54 * Math.sin(latitude), 54 * Math.cos(latitude) * Math.cos(longitude)};
            }
        }
        return points;
    }

    private static void layer(Matrix4f matrix, Identifier texture, float drift, float elevation, int repeat) {
        RenderSystem.setShaderTexture(0, texture);
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        for (int y = 0; y < 24; y++) for (int x = 0; x < 48; x++) {
            float u = (x / 48f * Math.max(1, repeat) + drift);
            float next = u + Math.max(1, repeat) / 48f;
            float v = Math.max(0, Math.min(1, y / 24f + elevation));
            float bottom = Math.max(0, Math.min(1, (y + 1) / 24f + elevation));
            vertex(buffer, matrix, DOME[y][x], u, v);
            vertex(buffer, matrix, DOME[y][x + 1], next, v);
            vertex(buffer, matrix, DOME[y + 1][x + 1], next, bottom);
            vertex(buffer, matrix, DOME[y + 1][x], u, bottom);
        }
        Tessellator.getInstance().draw();
    }

    private static void vertex(BufferBuilder out, Matrix4f matrix, double[] point, float u, float v) {
        out.vertex(matrix, (float) point[0], (float) point[1], (float) point[2]).texture(u, v).next();
    }
}
