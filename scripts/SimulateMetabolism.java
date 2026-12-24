import java.util.Locale;
import java.util.Random;

/**
 * Monte Carlo copy of the state machine in metabolism/Metabolism.java (one step per second, accident = 1 unit).
 * Prints accidents per hour, the wet:messy ratio and how long every diaper lasts until Wet or Messy is full.
 * Usage: java scripts/SimulateMetabolism.java [toddlerWet toddlerMess newbornWet newbornMess], each as
 * control,interval,controlDecay,intervalDecay,intensity. Keep the defaults below in step with MetabolismPreset and LHConfig.
 */
public class SimulateMetabolism {

    static final double[] WET_TODDLER = { 0.6, 350, -0.0010, 0.5, 0.5 };
    static final double[] WET_NEWBORN = { 0.6, 155, -0.0020, 0.5, 0.5 };
    static double[] MESS_TODDLER = { 0.75, 650, -0.0006, 0.5, 0.5 };
    static double[] MESS_NEWBORN = { 0.75, 325, -0.0012, 0.5, 0.5 };

    static final int NONE = 0, DELAY = 1, RELIEF = 2, MINOR = 3, MAJOR = 4, ACCIDENT = 5;
    static final Random RNG = new Random(1710);

    /** A play style: a meal / drink every so many seconds (0 = never), slept nights every so many seconds. */
    static class Style {

        final String name;
        final int meal, drink, night;
        final double mealScale;

        Style(String name, int meal, double mealScale, int drink, int night) {
            this.name = name;
            this.meal = meal;
            this.mealScale = mealScale;
            this.drink = drink;
            this.night = night;
        }
    }

    static final Style NORMAL = new Style("normal: meal/10 min", 600, 1, 0, 0);
    static final Style[] STYLES = { NORMAL, new Style("nothing eaten", 0, 1, 0, 0),
        new Style("meal + drink/20 min", 600, 1, 1200, 0), new Style("meal + drink/10 min", 600, 1, 600, 0),
        new Style("meal + drink/5 min", 600, 1, 300, 0), new Style("big meal (8)/10 min", 600, 2, 0, 0),
        new Style("normal + sleep every 10 min awake", 600, 1, 0, 600) };

    static class Body {

        final double control, controlDecay, intervalDecay, intensity;
        final int interval;
        final boolean wet;
        int pang, duration, ticks, urge, units;
        double curInterval, curControl, pressure;
        boolean accidentNow;

        Body(double[] p, boolean wet) {
            control = p[0];
            interval = (int) p[1];
            controlDecay = p[2];
            intervalDecay = p[3];
            intensity = p[4];
            this.wet = wet;
            reset();
        }

        void reset() {
            pang = NONE;
            duration = 0;
            ticks = 0;
            curInterval = interval;
            curControl = control;
        }

        void start(int p, int d) {
            pang = p;
            duration = d;
            if (p == ACCIDENT) units++;
        }

        void stop() {
            pang = NONE;
            duration = 0;
        }

        void accident() {
            ticks = 0;
            pressure = 0;
            urge = 0;
            accidentNow = true;
            curInterval = interval;
            curControl = control;
            start(ACCIDENT, 5);
        }

        boolean onInterval() {
            return ticks % Math.max(10, Math.ceil(curInterval)) == 0;
        }

        boolean paused() {
            return pang == DELAY && duration > 0 || pang == ACCIDENT || pang == RELIEF;
        }

        void step() {
            ticks++;
            accidentNow = false;
            if (pressure > 0) pressure = Math.max(0, pressure - 1.0 / 1200);
            if (pang == NONE) {
                if (onInterval()) start(intensity > curControl ? MAJOR : MINOR, 10);
            } else if (duration > 0) {
                duration--;
            } else if (pang == DELAY) {
                start(MINOR, 10);
            } else if (pang == RELIEF) {
                reset();
                start(DELAY, 60);
            } else if (pang == ACCIDENT) {
                start(RELIEF, 5);
            } else {
                boolean hit = pang == MAJOR && RNG.nextDouble() > curControl;
                stop();
                if (hit) accident();
            }
            if (!accidentNow && !paused()) {
                double decayed = Math.max(0, controlDecay * ticks + control);
                if (decayed <= 0) accident();
                else curControl = Math.max(0, decayed - pressure);
            }
            if (!accidentNow && !paused() && onInterval()) {
                double next = curInterval * (1 - intervalDecay);
                if (next <= 10) accident();
                else curInterval = next;
            }
            if (!accidentNow && urge > 0 && --urge == 0 && pang == NONE) {
                start(intensity > curControl ? MAJOR : MINOR, 10);
            }
        }

        void consume(boolean drink, double scale) {
            double add = (wet ? (drink ? 0.10 : 0.05) : (drink ? 0.02 : 0.08)) * scale;
            pressure = Math.min(1, pressure + add);
            if (add < 0.04) return;
            int delay = 30 + RNG.nextInt(61);
            if (!wet) delay *= 2;
            if (urge <= 0 || delay < urge) urge = delay;
        }

        void sleep() {
            if (RNG.nextFloat() >= (wet ? 0.75F : 0.40F)) return;
            units += 1 + RNG.nextInt(2);
            reset();
            pressure = 0;
            urge = 0;
        }
    }

    static void second(Body w, Body m, Style s, long t, int[] phase) {
        w.step();
        m.step();
        if (s.meal > 0 && (t + phase[0]) % s.meal == 0) {
            w.consume(false, s.mealScale);
            m.consume(false, s.mealScale);
        }
        if (s.drink > 0 && (t + phase[1]) % s.drink == 0) {
            w.consume(true, 1);
            m.consume(true, 1);
        }
        if (s.night > 0 && t % s.night == 0) {
            w.sleep();
            m.sleep();
        }
    }

    static int[] phase(Style s) {
        return new int[] { s.meal > 0 ? RNG.nextInt(s.meal) : 0, s.drink > 0 ? RNG.nextInt(s.drink) : 0 };
    }

    static double[] rates(double[] wet, double[] mess, Style s) {
        Body w = new Body(wet, true);
        Body m = new Body(mess, false);
        long seconds = 0;
        // Fresh meal times every 10 hours, so no lucky phase decides the result.
        for (int run = 0; run < 400; run++) {
            int[] phase = phase(s);
            for (int i = 0; i < 36000; i++) second(w, m, s, ++seconds, phase);
        }
        return new double[] { w.units * 3600.0 / seconds, m.units * 3600.0 / seconds };
    }

    /** Accident times (seconds) of one long game: {wet, messy}. A diaper put on at a random second sees normal play. */
    static int[][] stream(double[] wet, double[] mess, Style s, int hours) {
        Body w = new Body(wet, true);
        Body m = new Body(mess, false);
        int[][] out = new int[2][hours * 60];
        int[] n = new int[2];
        int[] phase = phase(s);
        for (int t = 1; t <= hours * 3600; t++) {
            if (t % 36000 == 0) phase = phase(s);
            int w0 = w.units, m0 = m.units;
            second(w, m, s, t, phase);
            for (; w0 < w.units; w0++) out[0][n[0]++] = t;
            for (; m0 < m.units; m0++) out[1][n[1]++] = t;
        }
        return new int[][] { java.util.Arrays.copyOf(out[0], n[0]), java.util.Arrays.copyOf(out[1], n[1]) };
    }

    static int firstAfter(int[] times, int t) {
        int i = java.util.Arrays.binarySearch(times, t);
        if (i < 0) return -i - 1;
        while (i < times.length && times[i] <= t) i++;
        return i;
    }

    /**
     * Diapers put on at random moments of the stream. Result: 0 Wet full alone, 1 Messy full alone, 2 change time (all
     * seconds), 3 wet first, 4 messy first, 5 same (within a minute), 6 free units of the other value, 7 the same in %.
     */
    static double[] wear(int[][] st, int maxWet, int maxMess, int runs) {
        double[] r = new double[8];
        int end = Math.min(st[0][st[0].length - 1], st[1][st[1].length - 1]) - 100000;
        for (int n = 0; n < runs; n++) {
            int t = RNG.nextInt(end);
            int wi = firstAfter(st[0], t), mi = firstAfter(st[1], t);
            int tw = st[0][wi + maxWet - 1] - t, tm = st[1][mi + maxMess - 1] - t;
            int first = Math.min(tw, tm);
            r[0] += tw;
            r[1] += tm;
            r[2] += first;
            r[Math.abs(tw - tm) <= 60 ? 5 : tw < tm ? 3 : 4] += 100;
            boolean wetFull = tw <= tm;
            int max = wetFull ? maxMess : maxWet;
            int used = wetFull ? firstAfter(st[1], t + first) - mi : firstAfter(st[0], t + first) - wi;
            double free = Math.max(0, max - used);
            r[6] += free;
            r[7] += 100 * free / max;
        }
        for (int i = 0; i < 8; i++) r[i] /= runs;
        return r;
    }

    static double[] parse(String s) {
        String[] p = s.split(",");
        double[] out = new double[5];
        for (int i = 0; i < 5; i++) out[i] = Double.parseDouble(p[i]);
        return out;
    }

    static final String[] TYPES = { "Pull-Up", "Cloth", "Double Cloth", "Plastic", "Double Plastic", "SAP", "Double SAP",
        "Night", "Double Night", "Nano", "Double Nano" };
    static final int[][] CAPS = { { 2, 1 }, { 4, 2 }, { 6, 3 }, { 7, 4 }, { 11, 6 }, { 9, 5 }, { 14, 8 }, { 11, 6 },
        { 17, 9 }, { 13, 7 }, { 20, 11 } };

    public static void main(String[] a) {
        Locale.setDefault(Locale.ROOT);
        double[][][] presets = { { WET_TODDLER, MESS_TODDLER }, { WET_NEWBORN, MESS_NEWBORN } };
        if (a.length > 3) {
            for (int i = 0; i < 4; i++) presets[i / 2][i % 2] = parse(a[i]);
        }
        String[] names = { "Toddler", "Newborn" };
        for (int p = 0; p < 2; p++) {
            for (Style s : STYLES) {
                double[] r = rates(presets[p][0], presets[p][1], s);
                System.out.printf("%-8s %-36s wet %.2f/h (every %.2f min)  messy %.2f/h (every %.2f min)  ratio %.3f%n",
                    names[p], s.name, r[0], 60 / r[0], r[1], 60 / r[1], r[0] / r[1]);
            }
        }
        for (int p = 0; p < 2; p++) {
            int[][] st = stream(presets[p][0], presets[p][1], NORMAL, 100000);
            int[][] dr = stream(presets[p][0], presets[p][1], STYLES[3], 100000);
            System.out.println(names[p]
                + ": cap | wet full, messy full, min | min per unit wet, messy | change min | first wet/messy/same % | free units, % | with drink/10 min: change min, first wet/messy/same %");
            for (int i = 0; i < TYPES.length; i++) {
                double[] r = wear(st, CAPS[i][0], CAPS[i][1], 200000);
                double[] d = wear(dr, CAPS[i][0], CAPS[i][1], 200000);
                System.out.printf(
                    "%-15s %2d/%-2d | %6.1f %6.1f | %5.2f %5.2f | %6.1f | %3.0f %3.0f %3.0f | %.2f %3.0f%% | %6.1f  %3.0f %3.0f %3.0f%n",
                    TYPES[i], CAPS[i][0], CAPS[i][1], r[0] / 60, r[1] / 60, r[0] / 60 / CAPS[i][0],
                    r[1] / 60 / CAPS[i][1], r[2] / 60, r[3], r[4], r[5], r[6], r[7], d[2] / 60, d[3], d[4], d[5]);
            }
        }
    }
}
