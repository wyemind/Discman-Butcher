package discman.client;

import discman.Discman;
import discman.SawAudio;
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
import net.minecraft.client.render.Camera;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.LiteralText;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;

/** Плеер mp3: своя музыка из .minecraft/discman и музыка игроков рядом. */
public final class DiscPlayer {
    private static final int MAX_SONGS = 5;
    private static int disc = -1, track;
    private static volatile Playback current;
    private static UUID emitter;
    private static final Map<UUID, Playback> REMOTE = new HashMap<>();
    private static final Map<UUID, Vec3d> POSITIONS = new HashMap<>();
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
    private static final float[] QUIET_BANDS = new float[RhythmMeter.BANDS];
    record DriveLights(boolean playing, float hue, float pulse, float[] bands) {
        float band(int index) { return bands[index % bands.length]; }
    }

    private static final class Playback extends Thread {
        final byte[] mp3;
        final float base;
        final ConcurrentLinkedQueue<Beat> beats = new ConcurrentLinkedQueue<>();
        final ConcurrentLinkedQueue<Spectrum> spectra = new ConcurrentLinkedQueue<>();
        volatile boolean stop, paused, finished;
        volatile AudioSpace.Stereo gain = AudioSpace.SILENT;
        volatile SourceDataLine line;
        final float[] displayBands = new float[RhythmMeter.BANDS];
        float[] displayTargets = QUIET_BANDS;
        float displayHue, displayPulse;

        Playback(byte[] mp3, float base) {
            super("discman-player");
            this.mp3 = mp3;
            this.base = base;
            displayHue = base;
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
                float left = 0, right = 0;
                byte[] bytes = new byte[0];
                Header header;
                while (!stop && (header = stream.readFrame()) != null) {
                    SampleBuffer out = (SampleBuffer) decoder.decodeFrame(header, stream);
                    short[] data = out.getBuffer();
                    int length = out.getBufferLength(), channels = out.getChannelCount(), rate = out.getSampleFrequency();
                    if (line == null) {
                        AudioFormat format = new AudioFormat(rate, 16, 2, true, false);
                        SourceDataLine opened = AudioSystem.getSourceDataLine(format);
                        opened.open(format, rate * 4 * 3 / 20);
                        opened.start();
                        line = opened;
                        meter = new RhythmMeter(rate);
                    }
                    int frames = length / channels;
                    RhythmMeter.Reading reading = meter.read(data, length, channels, written);
                    spectra.add(new Spectrum(written, reading.bands()));
                    if (reading.beat()) {
                        shift = (shift + .19f) % 1;
                        beats.add(new Beat(written, (base + shift) % 1));
                    }
                    if (bytes.length < frames * 4) bytes = new byte[frames * 4];
                    AudioSpace.Stereo target = gain;
                    float leftStep = (target.left() - left) / frames, rightStep = (target.right() - right) / frames;
                    for (int frame = 0, sample = 0; frame < frames; frame++, sample += channels) {
                        left += leftStep;
                        right += rightStep;
                        int l = (int) (data[sample] * left);
                        int r = (int) (data[sample + channels - 1] * right);
                        int i = frame * 4;
                        bytes[i] = (byte) l;
                        bytes[i + 1] = (byte) (l >> 8);
                        bytes[i + 2] = (byte) r;
                        bytes[i + 3] = (byte) (r >> 8);
                    }
                    while (paused && !stop) sleep(50);
                    if (stop) break;
                    line.write(bytes, 0, frames * 4);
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
        if (disc < 0 || emitter == null) return;
        String name = Discman.DISCS[disc];
        folder(name);
        List<Path> list = songs(root().resolve(name));
        if (list.isEmpty()) { stop(); say("Положи mp3 в папку discman/" + name); return; }
        Path song = list.get(Math.floorMod(track, list.size()));
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(song);
        } catch (IOException e) {
            stop();
            say("Не удалось прочитать файл");
            return;
        }
        if (current != null) current.halt();
        upload = null;
        hue = hueOf(disc);
        colorPhase = hue;
        Arrays.fill(targetBands, 0);
        current = new Playback(bytes, hue);
        current.start();
        changedAt = Util.getMeasuringTimeMs();
        say("♪ " + song.getFileName());
        if (ClientPlayNetworking.canSend(Discman.AUDIO_UP)) {
            boolean shareable = bytes.length <= Discman.MAX_BYTES;
            PacketByteBuf buf = packet(Discman.START, emitter);
            buf.writeVarInt(shareable ? bytes.length : 0);
            ClientPlayNetworking.send(Discman.AUDIO_UP, buf);
            if (shareable && MinecraftClient.getInstance().world != null
                    && MinecraftClient.getInstance().world.getPlayers().size() > 1) {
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
        if (p != null) p.halt();
        if (emitter == null) return;
        if (p != null && MinecraftClient.getInstance().player != null && ClientPlayNetworking.canSend(Discman.AUDIO_UP))
            ClientPlayNetworking.send(Discman.AUDIO_UP, packet(Discman.STOP, emitter));
        POSITIONS.remove(emitter);
        emitter = null;
    }

    static void control(UUID id, int index) {
        if (index < 0 || index >= Discman.DISCS.length) return;
        if (current != null && id.equals(emitter)) { stop(); say("Стоп"); return; }
        stop();
        emitter = id;
        if (index != disc) track = 0;
        disc = index;
        play();
    }

    static void discChanged(UUID id, int index) {
        if (current == null || !id.equals(emitter) || index == disc) return;
        if (index < 0 || index >= Discman.DISCS.length) {
            stop();
        } else {
            disc = index;
            track = 0;
            play();
        }
    }
    public static void nextTrack() { track++; play(); }
    public static boolean playing() { return current != null; }
    static boolean controls(ItemStack saw) { return current != null && emitter != null && emitter.equals(SawAudio.id(saw)); }

    static DriveLights lights(ItemStack saw) {
        UUID id = SawAudio.id(saw);
        if (controls(saw)) return new DriveLights(true, colorPhase, pulse, bands);
        Playback remote = id == null ? null : REMOTE.get(id);
        if (remote != null) return new DriveLights(true, remote.displayHue, remote.displayPulse, remote.displayBands);
        return new DriveLights(false, colorPhase, 0, QUIET_BANDS);
    }

    static DriveLights localLights() { return new DriveLights(playing(), colorPhase, pulse, bands); }

    private static PacketByteBuf packet(int type, UUID id) {
        PacketByteBuf packet = PacketByteBufs.create();
        packet.writeByte(type);
        packet.writeUuid(id);
        return packet;
    }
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
        pulse *= (float) Math.exp(-delta / 110);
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
                var player = MinecraftClient.getInstance().player;
                if (player != null && controls(player.getMainHandStack())
                        && discman.DiscArmor.hasPassive(player, discman.Skills.COPPER)
                        && ClientPlayNetworking.canSend(discman.PassiveArmor.BEAT))
                    ClientPlayNetworking.send(discman.PassiveArmor.BEAT, PacketByteBufs.create());
            }
        }
        smoothBands(bands, targetBands, delta);
        for (Playback remote : REMOTE.values()) {
            remote.displayPulse *= (float) Math.exp(-delta / 110);
            if (remote.line == null) continue;
            long frame = remote.line.getLongFramePosition();
            Spectrum reading;
            while ((reading = remote.spectra.peek()) != null && reading.frame() <= frame)
                remote.displayTargets = remote.spectra.poll().levels();
            Beat beat;
            while ((beat = remote.beats.peek()) != null && beat.frame() <= frame) {
                remote.displayHue = remote.beats.poll().hue();
                remote.displayPulse = 1;
            }
            smoothBands(remote.displayBands, remote.displayTargets, delta);
        }
        float target = playing() ? hue + (now % 1800L) / 1800f * .09f : (now % 4200L) / 4200f;
        float advance = target - colorPhase + .5f;
        advance -= (float) Math.floor(advance);
        colorPhase += (advance - .5f) * (1 - (float) Math.exp(-delta / 63));
        colorPhase -= (float) Math.floor(colorPhase);
    }

    private static void smoothBands(float[] display, float[] targets, float delta) {
        for (int i = 0; i < display.length; i++) {
            float speed = targets[i] > display[i] ? 22 : 76;
            display[i] += (targets[i] - display[i]) * (1 - (float) Math.exp(-delta / speed));
        }
    }

    static void receive(int type, UUID id, int length, byte[] data) {
        if (type == Discman.START && length > 0 && length <= Discman.MAX_BYTES) {
            Playback old = REMOTE.remove(id);
            if (old != null) old.halt();
            INCOMING.put(id, new byte[length]);
            FILLED.put(id, 0);
        } else if (type == Discman.DATA && INCOMING.containsKey(id)) {
            byte[] all = INCOMING.get(id);
            int at = FILLED.get(id);
            if (at + data.length > all.length) return;
            System.arraycopy(data, 0, all, at, data.length);
            FILLED.put(id, at + data.length);
            if (at + data.length == all.length) {
                Playback p = new Playback(all, .6f);
                REMOTE.put(id, p);
                INCOMING.remove(id);
                FILLED.remove(id);
                p.start();
            }
        } else if (type == Discman.STOP) {
            if (id.equals(emitter)) {
                if (current != null) current.halt();
                current = null;
                emitter = null;
                upload = null;
                Arrays.fill(targetBands, 0);
            }
            Playback old = REMOTE.remove(id);
            if (old != null) old.halt();
            INCOMING.remove(id);
            FILLED.remove(id);
            POSITIONS.remove(id);
        }
    }

    static void position(UUID id, Vec3d position) {
        if (position == null) POSITIONS.remove(id);
        else POSITIONS.put(id, position);
    }

    private static AudioSpace.Stereo gain(Camera camera, Vec3d source, float volume) {
        if (source == null) return AudioSpace.SILENT;
        Vec3d offset = source.subtract(camera.getPos());
        return AudioSpace.mix(offset.x, offset.y, offset.z, camera.getYaw(), volume);
    }

    public static void tick(MinecraftClient c) {
        if (c.player == null || c.world == null) {
            stop();
            REMOTE.values().forEach(Playback::halt);
            REMOTE.clear();
            INCOMING.clear();
            FILLED.clear();
            POSITIONS.clear();
            return;
        }
        // папка появляется, как только диск оказался в инвентаре (после крафта)
        if (c.player.age % 20 == 0) for (int i = 0; i < c.player.getInventory().size(); i++) {
            int index = Discman.discIndex(c.player.getInventory().getStack(i).getItem());
            if (index >= 0) folder(Discman.DISCS[index]);
        }
        for (int i = 0; i < 2 && upload != null; i++) {
            int size = Math.min(Discman.CHUNK, upload.length - uploaded);
            PacketByteBuf buf = packet(Discman.DATA, emitter);
            buf.writeByteArray(Arrays.copyOfRange(upload, uploaded, uploaded + size));
            ClientPlayNetworking.send(Discman.AUDIO_UP, buf);
            uploaded += size;
            if (uploaded >= upload.length) upload = null;
        }
        float volume = c.options.getSoundVolume(SoundCategory.MASTER) * c.options.getSoundVolume(SoundCategory.RECORDS);
        Camera camera = c.gameRenderer.getCamera();

        REMOTE.entrySet().removeIf(entry -> {
            Playback p = entry.getValue();
            p.gain = gain(camera, POSITIONS.get(entry.getKey()), volume);
            p.paused = c.isPaused();
            return p.finished || !p.isAlive();
        });

        ItemStack held = c.player.getMainHandStack();
        boolean heldEmitter = controls(held);
        if (heldEmitter) {
            int now = Discman.inserted(held);
            if (now != disc) {
                if (now < 0) stop();
                else { disc = now; track = 0; play(); }
            }
        }
        Playback p = current;
        if (p != null) {
            Vec3d source = heldEmitter ? c.player.getEyePos() : POSITIONS.get(emitter);
            p.paused = c.isPaused();
            p.gain = gain(camera, source, volume);
            if (p.finished) nextTrack();
            else if (!p.isAlive()) stop();
        }
        if ((p != null && audible(p)) || REMOTE.values().stream().anyMatch(DiscPlayer::audible))
            c.getMusicTracker().stop();
    }

    private static boolean audible(Playback p) {
        return Math.max(p.gain.left(), p.gain.right()) > .002f;
    }
}
