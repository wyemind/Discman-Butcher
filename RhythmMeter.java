package discman.client;

/** Five broad frequency bands and an onset detector, fed with unscaled PCM. */
final class RhythmMeter {
    static final int BANDS = 5;
    private static final double[] CROSSOVERS = {110, 340, 1150, 3900};
    private final double[] filters = new double[CROSSOVERS.length * 2];
    private final double[] coefficients = new double[CROSSOVERS.length];
    private final double[] floors = new double[BANDS];
    private final double[] recent = new double[BANDS];
    private static final double[] WEIGHTS = {.48, .30, .14, .06, .02};
    private final int sampleRate;
    private double fluxAverage;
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
        double flux = 0;
        double body = 0;
        for (int band = 0; band < BANDS; band++) {
            double rms = Math.sqrt(squares[band] / (samples * channels));
            floors[band] += (rms - floors[band]) * .026;
            double reference = .023 + floors[band] * 1.05;
            double rise = Math.max(0, rms - recent[band]);
            double level = rms / reference;
            bands[band] = (float) Math.min(1, level * .33 + rise / reference * .66);
            flux += WEIGHTS[band] * rise / reference;
            body += WEIGHTS[band] * rms;
            recent[band] += (rms - recent[band]) * .46;
        }
        boolean beat = body > .012 && flux > Math.max(.105, fluxAverage * 2.25)
                && (lastBeat < 0 || frame - lastBeat > sampleRate * .19);
        if (beat) lastBeat = frame;
        fluxAverage += (flux - fluxAverage) * .061;
        return new Reading(bands, beat);
    }

    private double filter(int tap, int band, double input) {
        return filters[tap] += (input - filters[tap]) * coefficients[band];
    }
}
