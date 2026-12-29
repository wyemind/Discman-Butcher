package discman.client;

import discman.Discman;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.sound.sampled.*;
import javazoom.jl.decoder.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.LiteralText;
import net.minecraft.util.Util;

/** Плеер mp3: своя музыка из .minecraft/discman и музыка игроков рядом. */
public final class DiscPlayer {
    private static final int MAX_SONGS = 5;
    private static int disc = -1, track;
    private static volatile Playback current;
    private static final Map<UUID, Playback> REMOTE = new HashMap<>();
    private static final Map<UUID, byte[]> INCOMING = new HashMap<>();
    private static final Map<UUID, Integer> FILLED = new HashMap<>();
    private static byte[] upload;
    private static int uploaded;

    // то, что читает рендер пилы
    public static volatile float hue = 0.96f, pulse = 0;
    public static volatile long changedAt = 0;
    private static final float[] bands = new float[RhythmMeter.BANDS];
    private static float[] targetBands = bands.clone();
    private static long visualTime;
    private static float colorPhase = .96f;
    private record Beat(long frame, float hue) {}
    private record Spectrum(long frame, float[] levels) {}

    private static final class Playback extends Thread {
        final byte[] mp3;
        final float base;
        final ConcurrentLinkedQueue<Beat> beats = new ConcurrentLinkedQueue<>();
        final ConcurrentLinkedQueue<Spectrum> spectra = new ConcurrentLinkedQueue<>();
        volatile boolean stop, paused, finished;
        volatile float volume = 0;
        volatile SourceDataLine line;

        Playback(byte[] mp3, float base) {
            super("discman-player");
            this.mp3 = mp3;
            this.base = base;
            setDaemon(true);
        }

        void halt() {
            stop = true;
            SourceDataLine l = line;
            if (l != null) { l.stop(); l.flush(); }
        }

        @Override public void run() {
            try {
                Bitstream stream = new Bitstream(new ByteArrayInputStream(mp3));
                Decoder decoder = new Decoder();
                RhythmMeter meter = null;
                long written = 0;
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
                        meter = new RhythmMeter(rate);
                    }
                    int frames = length / channels;
                    if (this == current) {
                        RhythmMeter.Reading reading = meter.read(data, length, channels, written);
                        spectra.add(new Spectrum(written, reading.bands()));
                        if (reading.beat()) {
                            shift = (shift + .074f) % 1;
                            beats.add(new Beat(written, (base + shift) % 1));
                        }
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
                System.err.println("[discman] не удалось проиграть mp3: " + e);
            } finally {
                if (line != null) line.close();
            }
        }
    }

    private static Path root() { return MinecraftClient.getInstance().runDirectory.toPath().resolve("discman"); }

    private static void folder(String name) {
        try {
            Files.createDirectories(root().resolve(name));
            Path readme = root().resolve("README.txt");
            if (!Files.exists(readme)) Files.writeString(readme,
                    "Папка каждого диска появляется после крафта. Положи в неё до 5 файлов .mp3\n", StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[discman] " + e);
        }
    }

    private static List<Path> songs(Path dir) {
        try (Stream<Path> s = Files.list(dir)) {
            return s.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mp3"))
                    .sorted().limit(MAX_SONGS).collect(Collectors.toList());
        } catch (IOException e) {
            return List.of();
        }
    }

    private static void say(String text) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (c.player != null) c.player.sendMessage(new LiteralText(text), true);
    }

    private static float hueOf(int index) {
        int c = Discman.COLORS[index];
        return java.awt.Color.RGBtoHSB(c >> 16 & 255, c >> 8 & 255, c & 255, null)[0];
    }

    private static void play() {
        stop();
        if (disc < 0) return;
        String name = Discman.DISCS[disc];
        folder(name);
        List<Path> list = songs(root().resolve(name));
        if (list.isEmpty()) { say("Положи mp3 в папку discman/" + name); return; }
        Path song = list.get(Math.floorMod(track, list.size()));
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(song);
        } catch (IOException e) {
            say("Не удалось прочитать файл");
            return;
        }
        hue = hueOf(disc);
        colorPhase = hue;
        Arrays.fill(targetBands, 0);
        current = new Playback(bytes, hue);
        current.start();
        changedAt = Util.getMeasuringTimeMs();
        say("♪ " + song.getFileName());
        MinecraftClient c = MinecraftClient.getInstance();
        if (c.world != null && c.world.getPlayers().size() > 1 && ClientPlayNetworking.canSend(Discman.AUDIO_UP)) {
            if (bytes.length > Discman.MAX_BYTES) say("Файл больше 10 МБ: слышно только тебе");
            else {
                PacketByteBuf buf = PacketByteBufs.create();
                buf.writeByte(Discman.START);
                buf.writeInt(bytes.length);
                ClientPlayNetworking.send(Discman.AUDIO_UP, buf);
                upload = bytes;
                uploaded = 0;
            }
        }
    }

    public static void stop() {
        Playback p = current;
        current = null;
        upload = null;
        Arrays.fill(targetBands, 0);
        if (p == null) return;
        p.halt();
        if (MinecraftClient.getInstance().player != null && ClientPlayNetworking.canSend(Discman.AUDIO_UP)) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeByte(Discman.STOP);
            ClientPlayNetworking.send(Discman.AUDIO_UP, buf);
        }
    }

    public static void control(ItemStack saw) {
        int index = Discman.inserted(saw);
        if (index < 0) { say("Нет диска: Shift + ПКМ, чтобы вставить"); return; }
        if (current != null) { stop(); say("Стоп"); return; }
        if (index != disc) track = 0;
        disc = index;
        play();
    }
    public static void nextTrack() { track++; play(); }
    public static boolean playing() { return current != null; }
    static int bandCount() { return bands.length; }
    static float band(int index) { return bands[index]; }
    public static float visualHue() { return colorPhase; }

    static long nextBeatDelay() {
        Playback p = current;
        if (p == null || p.line == null || p.paused) return -1;
        long frame = p.line.getLongFramePosition();
        for (Beat beat : p.beats) {
            if (beat.frame() >= frame)
                return Math.round((beat.frame() - frame) * 1000 / (double) p.line.getFormat().getFrameRate());
        }
        return -1;
    }

    static void updateVisuals() {
        long now = Util.getMeasuringTimeMs();
        float delta = Math.min(70, now - visualTime);
        if (delta <= 0) return;
        visualTime = now;
        if (MinecraftClient.getInstance().isPaused()) return;
        pulse *= (float) Math.exp(-delta / 155);
        Playback p = current;
        if (p != null && p.line != null) {
            long frame = p.line.getLongFramePosition();
            Spectrum reading;
            while ((reading = p.spectra.peek()) != null && reading.frame() <= frame) {
                targetBands = p.spectra.poll().levels();
            }
            Beat beat;
            while ((beat = p.beats.peek()) != null && beat.frame() <= frame) {
                hue = p.beats.poll().hue();
                pulse = 1;
            }
        }
        for (int i = 0; i < bands.length; i++) {
            float speed = targetBands[i] > bands[i] ? 42 : 180;
            bands[i] += (targetBands[i] - bands[i]) * (1 - (float) Math.exp(-delta / speed));
        }
        float target = playing() ? hue : (now % 9000L) / 9000f;
        float advance = target - colorPhase + .5f;
        advance -= (float) Math.floor(advance);
        colorPhase += (advance - .5f) * (1 - (float) Math.exp(-delta / 92));
        colorPhase -= (float) Math.floor(colorPhase);
    }

    /** Пакет с чужой музыкой. */
    public static void receive(int type, UUID from, int length, byte[] data) {
        if (type == Discman.START && length > 0 && length <= Discman.MAX_BYTES) {
            INCOMING.put(from, new byte[length]);
            FILLED.put(from, 0);
        } else if (type == Discman.DATA && INCOMING.containsKey(from)) {
            byte[] all = INCOMING.get(from);
            int at = FILLED.get(from);
            if (at + data.length > all.length) return;
            System.arraycopy(data, 0, all, at, data.length);
            FILLED.put(from, at + data.length);
            if (at + data.length == all.length) {
                Playback p = new Playback(all, 0.6f);
                REMOTE.put(from, p);
                INCOMING.remove(from);
                p.start();
            }
            return;
        }
        Playback old = REMOTE.remove(from);
        if (old != null) old.halt();
        if (type == Discman.STOP) INCOMING.remove(from);
    }

    public static void tick(MinecraftClient c) {
        if (c.player == null || c.world == null) {
            stop();
            REMOTE.values().forEach(Playback::halt);
            REMOTE.clear();
            INCOMING.clear();
            return;
        }
        // папка появляется, как только диск оказался в инвентаре (после крафта)
        if (c.player.age % 20 == 0) for (int i = 0; i < c.player.getInventory().size(); i++) {
            int index = Discman.discIndex(c.player.getInventory().getStack(i).getItem());
            if (index >= 0) folder(Discman.DISCS[index]);
        }
        for (int i = 0; i < 2 && upload != null; i++) {
            int size = Math.min(Discman.CHUNK, upload.length - uploaded);
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeByte(Discman.DATA);
            buf.writeByteArray(Arrays.copyOfRange(upload, uploaded, uploaded + size));
            ClientPlayNetworking.send(Discman.AUDIO_UP, buf);
            uploaded += size;
            if (uploaded >= upload.length) upload = null;
        }
        if (current != null && !c.player.isAlive()) stop();
        float volume = c.options.getSoundVolume(SoundCategory.MASTER) * c.options.getSoundVolume(SoundCategory.RECORDS);

        REMOTE.entrySet().removeIf(e -> {
            Playback p = e.getValue();
            PlayerEntity owner = c.world.getPlayerByUuid(e.getKey());
            p.volume = owner == null ? 0 : volume * Math.max(0, 1 - c.player.distanceTo(owner) / 48f);
            p.paused = c.isPaused();
            return p.finished || !p.isAlive();
        });
        boolean heard = REMOTE.values().stream().anyMatch(p -> p.volume > 0);
        if (current != null || heard) c.getMusicTracker().stop(); // музыка игры уступает пиле

        // диск в пиле поменяли: сразу переключаемся на его песни
        if (current != null && c.player.getMainHandStack().isOf(Discman.ITEM)) {
            int now = Discman.inserted(c.player.getMainHandStack());
            if (now != disc) {
                if (now < 0) stop();
                else { disc = now; track = 0; play(); }
            }
        }
        Playback p = current;
        if (p == null) return;
        p.paused = c.isPaused();
        p.volume = volume;
        if (p.finished) nextTrack();
        else if (!p.isAlive()) stop();
    }
}
