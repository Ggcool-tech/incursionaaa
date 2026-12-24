package com.galang.incursion;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Jadwal (detik) dan gerak Bumi. Dipakai server dan client supaya sinkron. */
public final class Timeline {
    public static final float OPEN = 10, EMERGE = 18, COLLAPSE = 40, APPROACH = 48, IMPACT = 145, END = 172;
    public static final float PORTAL_Y = 260, PORTAL_Z = -300, HALF = 48;

    public static float smooth(float a, float b, float t) {
        float k = Math.max(0, Math.min(1, (t - a) / (b - a)));
        return k * k * (3 - 2 * k);
    }

    private static float fall(float t) {
        float k = Math.max(0, Math.min(1, (t - APPROACH) / (IMPACT - APPROACH)));
        return k * k * .6f + k * .4f;
    }

    /** Ukuran membesar terus selama mendekat. */
    public static float scale(float t) { return 1.2f + 2f * fall(t); }

    /** {x, y, z} pusat Bumi, relatif ke titik awal. */
    public static float[] earth(float t) {
        float out = smooth(EMERGE, COLLAPSE - 2, t), k = fall(t);
        float z = PORTAL_Z - 110 + 260 * out - 60 * k;
        float y = PORTAL_Y + (HALF * 3.2f - 10 - PORTAL_Y) * k;
        return new float[]{0, y, z};
    }

    /** Hujan puing acak: {x, z, detik jatuh, radius kawah}. */
    public static List<float[]> meteors(long seed) {
        Random r = new Random(seed);
        List<float[]> list = new ArrayList<>();
        for (float t = 65; t < IMPACT - 5; t += 5 + r.nextFloat() * 10) {
            float x, z;
            do {
                x = r.nextFloat() * 220 - 110;
                z = r.nextFloat() * 200 - 160;
            } while (x * x + z * z < 35 * 35);
            list.add(new float[]{x, z, t, 3 + r.nextInt(6)});
        }
        return list;
    }
}
