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
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Matrix4f;

public final class RhythmHud {
    private static final float[] OFFSETS = {0, .079f, .29f, .53f, .72f};

    private RhythmHud() {}

    private static boolean holding(MinecraftClient client) {
        return client.player != null && client.player.isAlive() && !client.player.isSpectator()
                && client.player.getMainHandStack().isOf(Discman.ITEM);
    }

    static void render(MatrixStack matrices, float delta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !client.player.isAlive() || client.player.isSpectator()
                || client.options.hudHidden || client.currentScreen != null || CineCamera.activeShot() != 0) return;
        int width = client.getWindow().getScaledWidth(), height = client.getWindow().getScaledHeight();
        float pulse = DiscPlayer.pulse;
        int state = discman.PassiveArmor.visual(client.player);
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        BufferBuilder buffer = begin();
        if (holding(client)) for (int i = 0; i < DiscPlayer.bandCount(); i++) {
            int count = DiscPlayer.bandCount();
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
        int water = discman.PassiveArmor.level(state, discman.PassiveArmor.WATER);
        if (water > 0 && client.options.getPerspective().isFirstPerson()) {
            float intensity = water / 31f * (.12f + .15f * pulse);
            float top = height * (1 - water / 31f);
            float inset = width * .051f;
            quad(buffer, matrix, 0, top, inset, height, 0x4ACEFF, 0x305CF8, 0, 0, intensity, 0);
            quad(buffer, matrix, width - inset, top, width, height, 0x305CF8, 0x4ACEFF, 0, 0, 0, intensity);
        }
        int leap = discman.PassiveArmor.level(state, discman.PassiveArmor.JUMP);
        if (leap > 0 && client.options.getPerspective().isFirstPerson()) {
            float strength = leap / 7f;
            float y = height * (1 - .37f * strength);
            float reach = width * .16f;
            quad(buffer, matrix, 0, y, reach, height, 0xFF883D, 0xEC3C20, 0, 0, .52f * strength, 0);
            quad(buffer, matrix, width - reach, y, width, height, 0xEC3C20, 0xFF883D, 0, 0, 0, .52f * strength);
        }
        end();
        int points = discman.PassiveArmor.level(state, discman.PassiveArmor.SHIELD);
        if (points > 0 && !client.interactionManager.hasCreativeInventory())
            shieldHearts(matrices, width / 2 - 91, height - 60, points);
    }

    private static void shieldHearts(MatrixStack matrices, int x, int y, int points) {
        String[] heart = {"0110110", "1111111", "1111111", "0111110", "0011100", "0001000"};
        for (int i = 0; i < (points + 1) / 2; i++) {
            int fill = i * 2 + 2 <= points ? 7 : 4;
            for (int row = 0; row < heart.length; row++) for (int col = 0; col < 7; col++) {
                if (heart[row].charAt(col) != '1') continue;
                int color = col >= fill ? 0xFF32254C : row <= 1 ? 0xFFEDBFFF : 0xFFA85DEB;
                int left = x + i * 8 + col;
                DrawableHelper.fill(matrices, left, y + row, left + 1, y + row + 1, color);
            }
        }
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
