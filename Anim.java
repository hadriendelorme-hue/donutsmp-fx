package com.donutfx;

import java.util.Random;

public class Anim {
    public final FxType type;
    public final String subtitle;
    public final double amount; // <0 means "no amount" (orders)
    public final int tier;      // 0 simple, 1 burst, 2 flash+shake+shockwave, 3 CRAZY
    public final float inten;   // 0..1 inside the crazy tier (20M -> 50M)
    public final int duration;  // ms
    public final long start = System.currentTimeMillis();

    public final int N = 700;
    public final float[] px = new float[N], py = new float[N], vx = new float[N], vy = new float[N], life = new float[N], size = new float[N];
    public final int[] col = new int[N];
    private int next = 0;
    public boolean started = false;
    public int fw = 0;
    public long lastFrame = 0;
    public final Random rng = new Random();

    public Anim(FxType type, String subtitle, double amount) {
        this.type = type;
        this.subtitle = subtitle;
        this.amount = amount;
        Config c = Config.INSTANCE;
        int t;
        if (amount < 0) t = 1;
        else if (amount >= c.tier3) t = 3;
        else if (amount >= c.tier2) t = 2;
        else if (amount >= c.tier1) t = 1;
        else t = 0;
        this.tier = t;
        this.inten = t == 3 ? (float) Math.max(0, Math.min(1, (amount - c.tier3) / Math.max(1, c.tierMax - c.tier3))) : 0f;
        this.duration = t == 3 ? 6500 : 4800;
    }

    public void add(float x, float y, float dx, float dy, float lf, float sz, int c) {
        int i = next;
        next = (next + 1) % N;
        px[i] = x; py[i] = y; vx[i] = dx; vy[i] = dy; life[i] = lf; size[i] = sz; col[i] = c;
    }

    /** `ring` particles form an even circle, the rest fly randomly. */
    public void burst(float cx, float cy, int count, int ring, boolean rainbow) {
        for (int k = 0; k < count; k++) {
            boolean isRing = k < ring;
            double ang = isRing ? (Math.PI * 2 * k / Math.max(1, ring)) : rng.nextDouble() * Math.PI * 2;
            float speed = isRing ? 150f : 60f + rng.nextFloat() * 220f;
            int c;
            if (rainbow) c = rainbow(rng.nextFloat());
            else { int r = rng.nextInt(3); c = r == 0 ? 0xFFFFFF : (r == 1 ? type.color : 0xFFD700); }
            add(cx, cy, (float) Math.cos(ang) * speed, (float) Math.sin(ang) * speed - (isRing ? 0 : 60f),
                0.9f + rng.nextFloat() * 1.0f, isRing ? 3 : 1 + rng.nextInt(3), c);
        }
    }

    public static int rainbow(float h) {
        h = h - (float) Math.floor(h);
        float r = Math.max(0f, Math.min(1f, Math.abs(h * 6 - 3) - 1));
        float g = Math.max(0f, Math.min(1f, 2 - Math.abs(h * 6 - 2)));
        float b = Math.max(0f, Math.min(1f, 2 - Math.abs(h * 6 - 4)));
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }
}
