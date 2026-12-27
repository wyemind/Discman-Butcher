package discman.client;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.sound.sampled.*;
import javazoom.jl.decoder.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.LiteralText;

/** Плеер mp3 из папки .minecraft/discman и анализ бита. Каждая подпапка = диск. */
public final class DiscPlayer {
    private static final int MAX_SONGS = 5;
    private static int disc, track;
    private static volatile Playback current;

    // то, что читает рендер пилы
    public static volatile float hue = 0.96f, pulse = 0;

    private record Beat(long frame, float hue) {}

    private static final class Playback extends Thread {
        final File file;
        final float base;
        final ConcurrentLinkedQueue<Beat> beats = new ConcurrentLinkedQueue<>();
        volatile boolean stop, paused, finished;
        volatile float volume = 1;
        volatile SourceDataLine line;

        Playback(File file, float base) {
            super("discman-player");
            this.file = file;
            this.base = base;
            setDaemon(true);
        }

        @Override public void run() {
            try (InputStream in = new BufferedInputStream(new FileInputStream(file))) {
                Bitstream stream = new Bitstream(in);
                Decoder decoder = new Decoder();
                double[] history = new double[43];
                int count = 0;
                long written = 0, lastBeat = -100000;
                float shift = 0;
                Header header;
                while (!stop && (header = stream.readFrame()) != null) {
                    SampleBuffer out = (SampleBuffer) decoder.decodeFrame(header, stream);
                    short[] data = out.getBuffer();
                    int length = out.getBufferLength(), channels = out.getChannelCount(), rate = out.getSampleFrequency();
                    if (line == null) {
                        AudioFormat format = new AudioFormat(rate, 16, channels, true, false);
                        SourceDataLine opened = AudioSystem.getSourceDataLine(format);
                        opened.open(format, rate * channels * 2 / 5);
                        opened.start();
                        line = opened;
                    }
                    // «мини-ИИ»: громкость даёт бит, частота переходов через ноль — характер звука
                    double energy = 0;
                    int crossings = 0;
                    for (int i = 0; i < length; i += channels) {
                        double s = data[i] / 32768.0;
                        energy += s * s;
                        if (i >= channels && (data[i] >= 0) != (data[i - channels] >= 0)) crossings++;
                    }
                    int frames = length / channels;
                    energy = Math.sqrt(energy / Math.max(1, frames));
                    double average = 0;
                    for (double h : history) average += h;
                    average /= history.length;
                    history[count++ % history.length] = energy;
                    if (energy > average * 1.3 && energy > 0.04 && written - lastBeat > rate / 5) {
                        float brightness = Math.min(1f, crossings / (float) Math.max(1, frames) * 8);
                        shift = (shift + 0.13f) % 0.4f;
                        // бас уводит в тёплые тона, звонкие звуки в холодные; base свой у каждого диска
                        beats.add(new Beat(written, (base + brightness * 0.45f + shift) % 1f));
                        lastBeat = written;
                    }
                    byte[] bytes = new byte[length * 2];
                    for (int i = 0; i < length; i++) {
                        int s = (int) (data[i] * volume);
                        bytes[i * 2] = (byte) s;
                        bytes[i * 2 + 1] = (byte) (s >> 8);
                    }
                    while (paused && !stop) sleep(50);
                    if (stop) break;
                    line.write(bytes, 0, bytes.length);
                    written += frames;
                    stream.closeFrame();
                }
                if (!stop && line != null) { line.drain(); finished = true; }
            } catch (Exception e) {
                System.err.println("[discman] не удалось проиграть " + file.getName() + ": " + e);
                finished = false; // битый файл: не перескакиваем по кругу
            } finally {
                if (line != null) line.close();
            }
        }
    }

    private static Path root() { return MinecraftClient.getInstance().runDirectory.toPath().resolve("discman"); }

    public static void setup() {
        try {
            Files.createDirectories(root().resolve("disc1"));
            Path readme = root().resolve("README.txt");
            if (!Files.exists(readme)) Files.writeString(readme,
                    "Каждая папка здесь = отдельный диск. Положи в неё до 5 файлов .mp3\n", StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[discman] " + e);
        }
    }

    private static List<Path> list(Path dir, boolean folders) {
        try (Stream<Path> s = Files.list(dir)) {
            return s.filter(p -> folders ? Files.isDirectory(p)
                    : p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mp3"))
                    .sorted().collect(Collectors.toList());
        } catch (IOException e) {
            return List.of();
        }
    }

    private static void say(String text) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (c.player != null) c.player.sendMessage(new LiteralText(text), true);
    }

    private static void play() {
        stop();
        List<Path> discs = list(root(), true);
        if (discs.isEmpty()) { say("Нет дисков: создай папку в .minecraft/discman"); return; }
        Path folder = discs.get(Math.floorMod(disc, discs.size()));
        List<Path> songs = list(folder, false);
        if (songs.isEmpty()) { say("Диск «" + folder.getFileName() + "» пуст: положи туда mp3"); return; }
        Path song = songs.get(Math.floorMod(track, Math.min(MAX_SONGS, songs.size())));
        float base = Math.floorMod(folder.getFileName().toString().hashCode(), 1000) / 1000f;
        hue = base;
        current = new Playback(song.toFile(), base);
        current.start();
        say("♪ " + folder.getFileName() + " — " + song.getFileName());
    }

    public static void stop() {
        Playback p = current;
        current = null;
        if (p != null) {
            p.stop = true;
            SourceDataLine line = p.line;
            if (line != null) { line.stop(); line.flush(); }
        }
    }

    /** ПКМ: играть/стоп. Shift + ПКМ: следующий диск. */
    public static void control(boolean nextDisc) {
        if (nextDisc) { disc++; track = 0; play(); }
        else if (current != null) { stop(); say("Стоп"); }
        else play();
    }
    public static void nextTrack() { track++; play(); }
    public static boolean playing() { return current != null; }

    public static void tick(MinecraftClient c) {
        pulse *= 0.8f;
        Playback p = current;
        if (p == null) return;
        if (c.player == null || !c.player.isAlive()) { stop(); return; }
        p.paused = c.isPaused();
        p.volume = c.options.getSoundVolume(SoundCategory.MASTER) * c.options.getSoundVolume(SoundCategory.RECORDS);
        SourceDataLine line = p.line;
        if (line != null) {
            long now = line.getLongFramePosition();
            while (!p.beats.isEmpty() && p.beats.peek().frame() <= now) {
                hue = p.beats.poll().hue();
                pulse = 1;
            }
        }
        if (p.finished) nextTrack();
    }
}
