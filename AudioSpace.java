package discman.client;

final class AudioSpace {
    static final double RANGE = 48;
    static final Stereo SILENT = new Stereo(0, 0);

    record Stereo(float left, float right) {}

    private AudioSpace() {}

    static Stereo mix(double dx, double dy, double dz, float yaw, float volume) {
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance >= RANGE || volume <= 0) return SILENT;
        double fade = 1 - Math.max(0, distance - 2) / (RANGE - 2);
        float gain = (float) (volume * fade * fade);
        double radians = Math.toRadians(yaw);
        double pan = (-dx * Math.cos(radians) - dz * Math.sin(radians)) / Math.max(1.7, Math.hypot(dx, dz));
        return new Stereo(gain * (1 - .78f * (float) Math.max(0, pan)),
                gain * (1 + .78f * (float) Math.min(0, pan)));
    }
}
