import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.Random;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/**
 * Builds the working sound of the Diaper Factory as a seamless mono 44.1 kHz WAV: a quiet motor with a conveyor belt,
 * and three packs that are wrapped (the crinkles of the mod in many layers) and heat-sealed. Everything but the
 * crinkles is synthesized. Everything wraps around at the end, so the loop has no seam.
 * Usage: java scripts/GenerateFactoryLoop.java crinkle00.wav ... crinkle05.wav factory_loop.wav
 * (the crinkles converted with ffmpeg to 44.1 kHz, 16 bit, mono), then ffmpeg -i factory_loop.wav -c:a libvorbis -q:a 4
 */
public class GenerateFactoryLoop {

    static final int RATE = 44100;
    /** Length of one pack and number of packs until the sound repeats. */
    static final double PACK = 4;
    static final int PACKS = 3;
    static final int N = (int) (RATE * PACK * PACKS);
    static final Random RAND = new Random(2612);

    public static void main(String[] a) throws Exception {
        double[][] crinkles = new double[a.length - 1][];
        for (int i = 0; i < crinkles.length; i++) crinkles[i] = read(new File(a[i]));
        double[] out = new double[N];
        motor(out);
        for (int pack = 0; pack < PACKS; pack++) {
            double t = pack * PACK;
            // Film around the pack: starts slowly, gets busy, one last tug
            double wrap = 1.25 + RAND.nextDouble() * 0.3;
            rustle(out, crinkles, t + 0.2, wrap, 20, 1.0);
            crackle(out, t + 0.2, wrap, 95, 0.42);
            crackle(out, t + 0.35 + wrap, 0.35, 150, 0.5);
            rustle(out, crinkles, t + 0.35 + wrap, 0.2, 5, 1.2);
            // Sealing bar: air, thump, sizzle, air
            double seal = t + 2.15;
            hiss(out, seal - 0.14, 0.16, 3200, 0.16);
            thump(out, seal, 92, 0.42);
            sizzle(out, seal + 0.05, 0.6, 0.075);
            hiss(out, seal + 0.7, 0.3, 4200, 0.13);
            thump(out, seal + 0.74, 130, 0.16);
            // The finished pack drops onto the belt
            rustle(out, crinkles, t + 3.15, 0.3, 4, 0.85);
            crackle(out, t + 3.17, 0.45, 70, 0.32);
            thump(out, t + 3.2, 70, 0.2);
        }
        double peak = 0;
        for (int i = 0; i < N; i++) {
            out[i] = Math.tanh(1.2 * out[i]);
            peak = Math.max(peak, Math.abs(out[i]));
        }
        for (int i = 0; i < N; i++) out[i] *= 0.7 / peak;
        write(out, new File(a[a.length - 1]));
    }

    static void add(double[] out, int i, double value) {
        out[Math.floorMod(i, N)] += value;
    }

    /** Hum with whole numbers of waves per loop, rolling noise and the joints of the belt. */
    static void motor(double[] out) {
        double[][] hum = { { 50, 0.030 }, { 100, 0.034 }, { 150, 0.014 }, { 200, 0.012 }, { 300, 0.006 } };
        double[] roll = noise(N, 420, 0.7);
        for (int i = 0; i < N; i++) {
            double t = (double) i / RATE;
            double load = 1 + 0.12 * Math.sin(2 * Math.PI * t / PACK);
            for (double[] h : hum) out[i] += 0.85 * load * h[1] * Math.sin(2 * Math.PI * h[0] * t + h[0]);
            out[i] += roll[i] * 0.034 * (1 + 0.35 * Math.sin(2 * Math.PI * 4 * t));
        }
        for (double t = 0; t < PACK * PACKS - 0.01; t += 0.5) {
            thump(out, t, 210 + 25 * RAND.nextDouble(), 0.035);
            thump(out, t + 0.11, 260 + 25 * RAND.nextDouble(), 0.022);
        }
    }

    /** Many short pieces of the crinkles at slightly different pitches. */
    static void rustle(double[] out, double[][] crinkles, double start, double length, int pieces, double gain) {
        for (int p = 0; p < pieces; p++) {
            double at = (p + RAND.nextDouble()) / pieces;
            double[] source = crinkles[RAND.nextInt(crinkles.length)];
            double speed = 0.75 + RAND.nextDouble() * 0.45;
            int len = (int) ((0.10 + RAND.nextDouble() * 0.22) * RATE);
            int from = RAND.nextInt(Math.max(1, (int) (source.length - len * speed - 2)));
            double loud = gain * (0.35 + 0.65 * Math.sin(Math.PI * (0.12 + 0.8 * at))) * (0.4 + 0.6 * RAND.nextDouble());
            int to = (int) ((start + at * length) * RATE);
            for (int i = 0; i < len; i++) {
                double pos = from + i * speed;
                int k = (int) pos;
                if (k + 1 >= source.length) break;
                double value = source[k] + (source[k + 1] - source[k]) * (pos - k);
                add(out, to + i, loud * window(i, len, 0.004, 0.05) * value);
            }
        }
    }

    /** Stiff film that buckles: tiny clicks of very different loudness, close together in some moments. */
    static void crackle(double[] out, double start, double length, double perSecond, double gain) {
        double dense = 1;
        for (double t = 0; t < length; t += -Math.log(1 - RAND.nextDouble()) / (perSecond * dense)) {
            if (RAND.nextInt(9) == 0) dense = 0.25 + 2 * RAND.nextDouble();
            double freq = 1800 + 6200 * RAND.nextDouble() * RAND.nextDouble();
            double decay = 0.0004 + 0.0018 * RAND.nextDouble();
            double loud = gain * Math.exp(0.9 * RAND.nextGaussian() - 1.1) * (0.4 + 0.6 * Math.sin(Math.PI * t / length));
            int to = (int) ((start + t) * RATE);
            for (int i = 0; i < decay * 7 * RATE; i++) {
                double u = (double) i / RATE;
                double value = Math.sin(2 * Math.PI * freq * u) + 0.5 * RAND.nextGaussian();
                add(out, to + i, loud * Math.exp(-u / decay) * value);
            }
        }
    }

    static double window(int i, int len, double in, double out) {
        return Math.min(1, Math.min(i / (in * RATE), (len - 1 - i) / (out * RATE)));
    }

    /** Compressed air. */
    static void hiss(double[] out, double start, double length, double freq, double gain) {
        int len = (int) (length * RATE);
        double[] noise = noise(len, freq, 0.9);
        for (int i = 0; i < len; i++) {
            double p = (double) i / len;
            add(out, (int) (start * RATE) + i, gain * window(i, len, 0.012, 0.04) * Math.exp(-2.5 * p) * noise[i]);
        }
    }

    /** Foil melting under the hot bar: fine, irregular crackle. */
    static void sizzle(double[] out, double start, double length, double gain) {
        int len = (int) (length * RATE);
        double[] noise = noise(len, 5600, 0.8);
        double flicker = 0;
        for (int i = 0; i < len; i++) {
            if (i % 90 == 0) flicker = RAND.nextDouble();
            double value = noise[i] * (0.25 + 1.2 * flicker * flicker);
            add(out, (int) (start * RATE) + i, gain * window(i, len, 0.05, 0.2) * value);
        }
    }

    static void thump(double[] out, double start, double freq, double gain) {
        int len = (int) (0.22 * RATE);
        double phase = 0;
        double[] click = noise(len, 1500, 0.8);
        for (int i = 0; i < len; i++) {
            double t = (double) i / RATE;
            phase += 2 * Math.PI * freq * (1 + 0.8 * Math.exp(-t / 0.012)) / RATE;
            double value = Math.exp(-t / 0.045) * Math.sin(phase) + 0.35 * Math.exp(-t / 0.006) * click[i];
            add(out, (int) (start * RATE) + i, gain * Math.min(1, t / 0.0015) * value);
        }
    }

    /** Noise around a frequency, loudness about 1. Filtered twice around, so that it can loop too. */
    static double[] noise(int len, double freq, double damping) {
        double[] white = new double[len];
        for (int i = 0; i < len; i++) white[i] = RAND.nextGaussian();
        double[] result = new double[len];
        double low = 0, band = 0, power = 0;
        double f = 2 * Math.sin(Math.PI * freq / RATE);
        for (int i = 0; i < 2 * len; i++) {
            low += f * band;
            band += f * (white[i % len] - low - damping * band);
            result[i % len] = band;
        }
        for (double value : result) power += value * value / len;
        for (int i = 0; i < len; i++) result[i] /= Math.sqrt(power);
        return result;
    }

    static double[] read(File file) throws Exception {
        try (AudioInputStream in = AudioSystem.getAudioInputStream(file)) {
            AudioFormat format = in.getFormat();
            if (format.getSampleRate() != RATE || format.getChannels() != 1 || format.getSampleSizeInBits() != 16) {
                throw new IllegalArgumentException(file + ": needs 44.1 kHz, 16 bit, mono");
            }
            byte[] pcm = in.readAllBytes();
            double[] result = new double[pcm.length / 2];
            double power = 0;
            for (int i = 0; i < result.length; i++) {
                result[i] = (pcm[2 * i] & 0xFF | pcm[2 * i + 1] << 8) / 32768.0;
                power += result[i] * result[i] / result.length;
            }
            // The recordings are a few loud clicks over a soft rustle: bring the rustle forward.
            for (int i = 0; i < result.length; i++) result[i] = Math.tanh(0.09 * result[i] / Math.sqrt(power));
            return result;
        }
    }

    static void write(double[] out, File file) throws Exception {
        byte[] pcm = new byte[out.length * 2];
        for (int i = 0; i < out.length; i++) {
            int v = (int) Math.round(out[i] * 32767);
            pcm[2 * i] = (byte) v;
            pcm[2 * i + 1] = (byte) (v >> 8);
        }
        AudioFormat format = new AudioFormat(RATE, 16, 1, true, false);
        AudioSystem.write(
            new AudioInputStream(new ByteArrayInputStream(pcm), format, out.length),
            AudioFileFormat.Type.WAVE,
            file);
    }
}
