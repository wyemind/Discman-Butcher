package discman.client;

/** Five broad frequency bands and an onset detector, fed with unscaled PCM. */
final class RhythmMeter {
    static final int BANDS = 5;
    private static final double[] CROSSOVERS = {110, 340, 1150, 3900};
    private final double[] filters = new double[CROSSOVERS.length * 2];
    private final double[] coefficients = new double[CROSSOVERS.length];
    private final double[] floors = new double[BANDS];
    private final int sampleRate;
    private double baseline, previous;
    private long lastBeat = -1;

    record Reading(float[] bands, boolean beat) {}

    RhythmMeter(int sampleRate) {
        this.sampleRate = sampleRate;
        for (int i = 0; i < CROSSOVERS.length; i++)
            coefficients[i] = 1 - Math.exp(-2 * Math.PI * CROSSOVERS[i] / sampleRate);
    }

    Reading read(short[] pcm, int length, int channels, long frame) {
        double[] squares = new double[BANDS];
        int samples = Math.max(1, length / channels);
        for (int channel = 0; channel < channels; channel++) {
            for (int i = channel; i < length; i += channels) {
                double input = pcm[i] / 32768.0;
                double bottom = 0;
                for (int band = 0; band < BANDS; band++) {
                    double top = input;
                    if (band < coefficients.length) {
                        int tap = band * channels + channel;
                        top = filter(tap, band, input);
                    }
                    double signal = top - bottom;
                    squares[band] += signal * signal;
                    bottom = top;
                }
            }
        }
        float[] bands = new float[BANDS];
        double[] rms = new double[BANDS];
        for (int band = 0; band < BANDS; band++) {
            rms[band] = Math.sqrt(squares[band] / (samples * channels));
            floors[band] += (rms[band] - floors[band]) * (rms[band] > floors[band] ? .025 : .008);
            double sensitivity = 0.017 + floors[band] * 1.65;
            bands[band] = (float) Math.min(1, Math.sqrt(rms[band] / sensitivity) * .69);
        }
        double accent = rms[0] * .7 + rms[1] * .5 + rms[2] * .22;
        boolean beat = accent > Math.max(.028, baseline * 1.34)
                && accent - previous > .009 && (lastBeat < 0 || frame - lastBeat > sampleRate * .23);
        if (beat) lastBeat = frame;
        baseline += (accent - baseline) * .049;
        previous = accent;
        return new Reading(bands, beat);
    }

    private double filter(int tap, int band, double input) {
        return filters[tap] += (input - filters[tap]) * coefficients[band];
    }
}
