import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.Random;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/**
 * Synthesizes the flush of the Dunny (rush of water, swirl, gurgling end) as a mono 44.1 kHz WAV. No recordings used.
 * Usage: java scripts/GenerateDunnyFlush.java flush.wav
 * Then convert it to OGG Vorbis with scripts/wav_to_ogg.py (uses the encoder that comes with Blender).
 */
public class GenerateDunnyFlush {

    static final int RATE = 44100;
    static final double LENGTH = 2.8;
    static final Random RAND = new Random(1710);

    public static void main(String[] a) throws Exception {
        int n = (int) (RATE * LENGTH);
        double[] out = new double[n];
        rush(out);
        // Small bubbles in the rushing water
        for (double t = 0.15; t < 2.0; t += 0.008 + RAND.nextDouble() * 0.03) {
            bubble(out, t, 500 + RAND.nextDouble() * 1300, 0.012 + RAND.nextDouble() * 0.02, 0.10 * curve(t, RUSH));
        }
        // Gurgle while the bowl runs empty: large bubbles that get slower and deeper
        double gap = 0.055;
        for (double t = 1.35; t < 2.55; t += gap * (0.7 + RAND.nextDouble() * 0.6)) {
            double p = (t - 1.35) / 1.2;
            bubble(out, t, (420 - 230 * p) * (0.8 + RAND.nextDouble() * 0.5), 0.035 + 0.03 * p, 0.34 * curve(t, GURGLE));
            gap = 0.055 + 0.075 * p;
        }
        finish(out);
        write(out, new File(a[0]));
    }

    /** Envelopes and filter curves as time, value, time, value ... */
    static final double[] RUSH = { 0, 0, 0.10, 0.75, 0.35, 1, 1.10, 0.9, 1.70, 0.38, 2.20, 0.10, 2.80, 0 };
    static final double[] GURGLE = { 1.35, 0.2, 1.75, 1, 2.20, 0.9, 2.60, 0.4, 2.80, 0 };
    static final double[] CENTER = { 0, 450, 0.35, 1250, 1.10, 1000, 1.80, 520, 2.80, 300 };

    static double curve(double t, double[] c) {
        if (t <= c[0]) return c[1];
        for (int i = 2; i < c.length; i += 2) {
            if (t <= c[i]) return c[i - 1] + (c[i + 1] - c[i - 1]) * (t - c[i - 2]) / (c[i] - c[i - 2]);
        }
        return c[c.length - 1];
    }

    /** Noise through a moving band-pass (rush and swirl) plus a low-pass (body of the water). */
    static void rush(double[] out) {
        double low = 0, band = 0, body = 0, body2 = 0, phase = 0;
        for (int i = 0; i < out.length; i++) {
            double t = (double) i / RATE;
            double noise = RAND.nextDouble() * 2 - 1;
            phase += 2 * Math.PI * (2.5 + 2.2 * t) / RATE; // the swirl gets faster
            double swirl = Math.sin(phase) * Math.min(1, t / 0.6);
            double f = 2 * Math.sin(Math.PI * curve(t, CENTER) * (1 + 0.28 * swirl) / RATE);
            low += f * band;
            double high = noise - low - 0.9 * band;
            band += f * high;
            body += 0.045 * (noise - body);
            body2 += 0.045 * (body - body2);
            out[i] += curve(t, RUSH) * (1 + 0.25 * swirl) * (0.75 * band + 1.1 * body2 + 0.012 * high);
        }
    }

    /** A decaying sine with rising pitch, the sound of an air bubble in water. */
    static void bubble(double[] out, double start, double freq, double decay, double gain) {
        double phase = 0;
        int from = (int) (start * RATE);
        int len = (int) (decay * 6 * RATE);
        for (int i = 0; i < len && from + i < out.length; i++) {
            double t = (double) i / RATE;
            phase += 2 * Math.PI * freq * (1 + 0.5 * t / decay / 6) / RATE;
            out[from + i] += gain * Math.min(1, t / 0.004) * Math.exp(-t / decay) * Math.sin(phase);
        }
    }

    /** Removes rumble, softens peaks, fades out and sets the loudness. */
    static void finish(double[] out) {
        double slow = 0, peak = 0;
        for (int i = 0; i < out.length; i++) {
            slow += 0.009 * (out[i] - slow);
            out[i] = Math.tanh(1.6 * (out[i] - slow));
            double left = (double) (out.length - 1 - i) / RATE;
            if (left < 0.35) out[i] *= 0.5 - 0.5 * Math.cos(Math.PI * left / 0.35);
            peak = Math.max(peak, Math.abs(out[i]));
        }
        for (int i = 0; i < out.length; i++) out[i] *= 0.6 / peak;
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
