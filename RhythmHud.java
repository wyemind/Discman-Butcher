package discman.client;

import com.mojang.blaze3d.systems.RenderSystem;
import discman.Discman;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Matrix4f;

public final class RhythmHud {
    private static final Identifier COMBO = new Identifier("discman", "textures/hud/combo.png");
    private static final Identifier DIGITS = new Identifier("discman", "textures/hud/digits.png");
    private static final String GLYPHS = "0123456789+x.";
    private static final int GLYPH_W = 80, GLYPH_H = 110;
    private static final float[] OFFSETS = {0, .079f, .29f, .53f, .72f};

    private RhythmHud() {}

    private static boolean holding(MinecraftClient client) {
        return client.player != null && client.player.isAlive() && !client.player.isSpectator()
                && client.player.getMainHandStack().isOf(Discman.ITEM);
    }

    static void render(MatrixStack matrices, float delta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!holding(client) || client.options.hudHidden || client.currentScreen != null || CineCamera.activeShot() != 0) return;
        int width = client.getWindow().getScaledWidth(), height = client.getWindow().getScaledHeight();
        long now = Util.getMeasuringTimeMs();
        float pulse = DiscPlayer.pulse;
        int tier = ComboDisplay.tier(client.player.getId());
        int count = DiscPlayer.bandCount();
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        BufferBuilder buffer = begin();
        for (int i = 0; i < count; i++) {
            float y = height * (i + .5f) / count;
            float band = DiscPlayer.band(i);
            float beat = pulse * (1 - i * .085f);
            float energy = Math.min(1, band * .66f + beat * .88f);
            float half = height / (2f * count) * (.70f + energy * .29f);
            float reaches = width / 6f * (.15f + .85f * energy);
            int color = color(i);
            float opacity = .09f + energy * .21f;
            sideBand(buffer, matrix, 0, 1, y, half, reaches, color, opacity);
            sideBand(buffer, matrix, width, -1, y, half, reaches * (.85f + .15f * band), color, opacity);
        }
        if (tier > 0 && client.options.getPerspective().isFirstPerson()) {
            float glow = (0.068f + .048f * tier) * (.83f + .17f * MathHelper.sin(now % 4400 / 700f) + pulse * .23f);
            for (float direction : new float[]{1, -1}) {
                float edge = direction > 0 ? 0 : width;
                quad(buffer, matrix, edge, 0, edge + direction * width * (.021f + tier * .006f), height,
                        color(4), color(1), glow, 0, glow * .32f, 0);
            }
            float reach = height * (.025f + tier * .009f);
            quad(buffer, matrix, 0, height - reach, width, height, color(3), color(0), 0, 0, glow * .65f, glow * .52f);
        }
        end();
        float alpha = ComboDisplay.alpha(now);
        if (alpha > 0) combo(matrices, width, height, now, alpha);
    }

    private static void sideBand(BufferBuilder buffer, Matrix4f matrix, float x, float direction, float y, float half,
                                 float length, int color, float alpha) {
        float mid = x + direction * length * .66f, end = x + direction * length;
        vertex(buffer, matrix, x, y - half, color, alpha);
        vertex(buffer, matrix, mid, y - half * .82f, color, alpha * .70f);
        vertex(buffer, matrix, mid, y + half * .83f, color, alpha * .57f);
        vertex(buffer, matrix, x, y + half, color, alpha * .76f);
        vertex(buffer, matrix, mid, y - half * .82f, color, alpha * .70f);
        vertex(buffer, matrix, end, y - half * .55f, color, 0);
        vertex(buffer, matrix, end, y + half * .60f, color, 0);
        vertex(buffer, matrix, mid, y + half * .83f, color, alpha * .57f);
    }

    public static void hotbar(MatrixStack matrices) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!holding(client) || CineCamera.activeShot() != 0) return;
        int x = client.getWindow().getScaledWidth() / 2 - 90, y = client.getWindow().getScaledHeight() - 21;
        int selected = client.player.getInventory().selectedSlot;
        float time = (Util.getMeasuringTimeMs() % 3600L) / 3600f;
        float pulse = DiscPlayer.pulse;
        matrices.push();
        matrices.translate(0, 0, -89);
        BufferBuilder buffer = begin();
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        for (int slot = 0; slot < 9; slot++) {
            float wave = .5f + .5f * MathHelper.sin((time * 2 - slot / 9f) * 2 * (float) Math.PI);
            float beat = Math.max(pulse * (.6f + .4f * wave), DiscPlayer.band(slot % OFFSETS.length) * .55f);
            float position = x + slot * 20;
            int left = hotbarColor(time, slot), right = hotbarColor(time, slot + 1);
            float fill = .22f + .09f * wave + .27f * beat + (slot == selected ? .13f : 0);
            quad(buffer, matrix, position + 1, y + 1, position + 19, y + 19,
                    left, right, fill, fill * .83f, fill * .56f, fill);
            float edge = .48f + wave * .19f + beat * .28f;
            quad(buffer, matrix, position, y, position + 20, y + 1.5f,
                    left, right, edge, edge, edge * .72f, edge * .72f);
            quad(buffer, matrix, position, y + 18.5f, position + 20, y + 20,
                    left, right, edge * .65f, edge * .65f, edge, edge);
        }
        end();
        matrices.pop();
    }

    private static int hotbarColor(float time, int slot) {
        float hue = DiscPlayer.visualHue() + time + slot * .105f;
        return MathHelper.hsvToRgb(hue - MathHelper.floor(hue), .87f, .99f);
    }

    public static void inventorySlot(MatrixStack matrices, Slot slot) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!holding(client) || slot.inventory != client.player.getInventory()) return;
        BufferBuilder buffer = begin();
        trim(buffer, matrices.peek().getPositionMatrix(), slot.x - 1, slot.y - 1, 18, 18, slot.getIndex(),
                .33f + .25f * Math.max(DiscPlayer.pulse, DiscPlayer.band(slot.getIndex() % OFFSETS.length)));
        end();
    }

    private static void trim(BufferBuilder buffer, Matrix4f matrix, float x, float y, float w, float h, int slot, float alpha) {
        int left = color(slot), right = color(slot + 1);
        quad(buffer, matrix, x, y, x + w, y + 1, left, right, alpha, alpha * .7f, alpha, alpha * .7f);
        quad(buffer, matrix, x, y + 1, x + w, y + 4, left, right, alpha * .30f, alpha * .28f, 0, 0);
        quad(buffer, matrix, x, y + h - 1, x + w, y + h, right, left, alpha * .43f, alpha, alpha * .43f, alpha);
        quad(buffer, matrix, x, y + 1, x + 1, y + h - 1, left, left, alpha * .65f, alpha * .65f, alpha * .44f, alpha * .44f);
    }

    private static void combo(MatrixStack matrices, int screenWidth, int screenHeight, long now, float alpha) {
        float scale = Math.min(.95f, Math.min(screenWidth / 360f, screenHeight / 235f));
        float bounce = ComboDisplay.bounce(now);
        float heading = 122;
        matrices.push();
        matrices.translate(screenWidth * .5, Math.max(3, screenHeight * .025f), 0);
        matrices.scale(scale, scale, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, alpha);
        texture(matrices, COMBO, -heading / 2, 0, heading * (1 + bounce * .04f), 48, 0, 520, 200);
        float h = 43 + 4 * bounce;
        String score = Long.toString(ComboDisplay.shown(now));
        float width = digitWidth(score, h);
        digits(matrices, score, -width / 2, 42 - bounce * 2, h);
        int multiplier = ComboDisplay.multiplier();
        if (multiplier > 10) {
            RenderSystem.setShaderColor(.59f, 1, .95f, alpha);
            digits(matrices, "x" + multiplier / 10 + "." + multiplier % 10, width / 2 + 5, 59, 21);
        }
        float age = ComboDisplay.burstAge(now);
        if (age < 1) {
            RenderSystem.setShaderColor(.98f, .63f, .86f, alpha * Math.min(1, (1 - age) * 2.8f));
            String burst = "+" + ComboDisplay.burst();
            float size = 22 + 4 * (1 - age);
            digits(matrices, burst, -digitWidth(burst, size) / 2, 86 - age * 8, size);
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        matrices.pop();
    }

    private static float digitWidth(String value, float height) { return value.length() * height * .60f + height * .08f; }

    private static void digits(MatrixStack matrices, String value, float x, float y, float size) {
        for (int i = 0; i < value.length(); i++) {
            int glyph = GLYPHS.indexOf(value.charAt(i));
            texture(matrices, DIGITS, x, y, size * GLYPH_W / GLYPH_H, size, glyph * GLYPH_W, GLYPH_W, GLYPH_H);
            x += size * .60f;
        }
    }

    private static void texture(MatrixStack matrices, Identifier texture, float x, float y, float w, float h,
                                int u, int tw, int th) {
        matrices.push();
        matrices.translate(x, y, 0);
        matrices.scale(w / tw, h / th, 1);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, texture);
        int sheetWidth = texture.equals(DIGITS) ? GLYPHS.length() * GLYPH_W : tw;
        DrawableHelper.drawTexture(matrices, 0, 0, u, 0, tw, th, sheetWidth, th);
        matrices.pop();
    }

    static int color(int band) {
        float hue = DiscPlayer.visualHue() + OFFSETS[Math.floorMod(band, OFFSETS.length)];
        return MathHelper.hsvToRgb(hue - MathHelper.floor(hue), .68f, .96f);
    }

    private static BufferBuilder begin() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        return buffer;
    }

    private static void end() {
        Tessellator.getInstance().draw();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void quad(BufferBuilder buffer, Matrix4f matrix, float x1, float y1, float x2, float y2,
                             int left, int right, float tl, float tr, float bl, float br) {
        vertex(buffer, matrix, x1, y1, left, tl);
        vertex(buffer, matrix, x2, y1, right, tr);
        vertex(buffer, matrix, x2, y2, right, br);
        vertex(buffer, matrix, x1, y2, left, bl);
    }

    private static void vertex(BufferBuilder buffer, Matrix4f matrix, float x, float y, int color, float alpha) {
        buffer.vertex(matrix, x, y, 0).color((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f,
                (color & 255) / 255f, MathHelper.clamp(alpha, 0, 1)).next();
    }
}
