package com.donutfx;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

import java.util.Iterator;

public class Hud {
    private static final int[] BANNER_COUNT = {20, 90, 140, 100};
    private static final int[] BANNER_RING = {0, 28, 40, 40};

    public static void render(DrawContext ctx, RenderTickCounter tc) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || DonutFxClient.ACTIVE.isEmpty()) return;
        long now = System.currentTimeMillis();
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        int slot = 0;
        Iterator<Anim> it = DonutFxClient.ACTIVE.iterator();
        while (it.hasNext()) {
            Anim a = it.next();
            float t = (now - a.start) / (float) a.duration;
            if (t >= 1f) { it.remove(); continue; }
            draw(ctx, mc.textRenderer, a, t, now, sw, sh, slot++);
        }
    }

    private static void draw(DrawContext ctx, TextRenderer tr, Anim a, float t, long now, int sw, int sh, int slot) {
        final int w = 240, h = 60;
        boolean crazy = a.tier == 3;
        float in = t < 0.10f ? easeOutBack(t / 0.10f) : 1f;
        float out = t > 0.90f ? easeInCubic((t - 0.90f) / 0.10f) : 0f;
        float vis = in - out;
        int x = (sw - w) / 2;
        int y = (int) (-h + (h + 12 + slot * (h + 8)) * vis);
        int rgb = crazy ? Anim.rainbow((now % 1500) / 1500f) : a.type.color;

        // ----- screen flash (tier 2+; crazy gets a second pulse)
        if (a.tier >= 2) {
            float f1 = t < 0.2f ? 1f - t / 0.2f : 0f;
            float f2 = crazy && t > 0.25f && t < 0.4f ? 0.7f * (1f - (t - 0.25f) / 0.15f) : 0f;
            int al = (int) ((crazy ? 120 : 60) * Math.max(f1, f2));
            if (al > 2) ctx.fill(0, 0, sw, sh, (al << 24) | rgb);
        }

        // ----- light beams (crazy)
        if (crazy && t < 0.75f) {
            float env = Math.min(clamp(t / 0.1f), clamp((0.75f - t) / 0.2f));
            for (int i = 0; i < 5; i++) {
                float pulse = 0.5f + 0.5f * (float) Math.sin(now / 90.0 + i * 1.7);
                int al = (int) (80 * pulse * env);
                int bx = (int) (sw * (0.1f + 0.2f * i));
                int c = Anim.rainbow(((now % 2000) / 2000f) + i * 0.2f);
                ctx.fillGradient(bx, 0, bx + 8, sh, (al << 24) | c, c);
            }
        }

        // ----- shockwave rings (tier 2: one, crazy: three)
        if (a.tier >= 2) {
            int rings = crazy ? 3 : 1;
            for (int k = 0; k < rings; k++) {
                float st = 0.1f + k * 0.12f, dur = 0.3f;
                if (t < st || t > st + dur) continue;
                float p = (t - st) / dur;
                int r = (int) (easeOutCubic(p) * sw * 0.55f);
                int al = (int) (200 * (1f - p));
                int c = (al << 24) | (crazy ? Anim.rainbow(p + k * 0.3f) : rgb);
                int cx0 = sw / 2, cy0 = y + h / 2;
                ctx.fill(cx0 - r, cy0 - r, cx0 + r, cy0 - r + 2, c);
                ctx.fill(cx0 - r, cy0 + r - 2, cx0 + r, cy0 + r, c);
                ctx.fill(cx0 - r, cy0 - r, cx0 - r + 2, cy0 + r, c);
                ctx.fill(cx0 + r - 2, cy0 - r, cx0 + r, cy0 + r, c);
            }
        }

        // ----- banner shake
        if (a.tier >= 2 && Config.INSTANCE.shake) {
            float window = crazy ? 0.3f : 0.18f;
            if (t < window) {
                float amt = (1f - t / window) * (crazy ? 8f + 4f * a.inten : 4f);
                x += (int) ((a.rng.nextFloat() - 0.5f) * 2 * amt);
                y += (int) ((a.rng.nextFloat() - 0.5f) * 2 * amt);
            }
        }

        // ----- particle spawning
        if (t >= 0.1f && !a.started) {
            a.started = true;
            a.burst(sw / 2f, y + h / 2f, BANNER_COUNT[a.tier], BANNER_RING[a.tier], crazy);
        }
        if (crazy) {
            int nFw = 4 + (int) (a.inten * 3);
            for (int i = 0; i < nFw; i++) {
                if (t >= 0.18f + i * 0.075f && a.fw == i) {
                    a.fw++;
                    a.burst(sw * (0.15f + a.rng.nextFloat() * 0.7f), sh * (0.2f + a.rng.nextFloat() * 0.35f), 65, 40, true);
                    play(i % 2 == 0 ? SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST : SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 0.8f + a.rng.nextFloat() * 0.4f);
                }
            }
            if (t > 0.1f && t < 0.75f) { // coin rain
                int n = 3 + (int) (a.inten * 4);
                for (int i = 0; i < n; i++)
                    a.add(a.rng.nextFloat() * sw, -4, (a.rng.nextFloat() - 0.5f) * 30f, 80f + a.rng.nextFloat() * 150f,
                          3.0f, 2 + a.rng.nextInt(3), a.rng.nextBoolean() ? 0xFFD700 : 0xFFF2A0);
            }
        }
        if (Config.INSTANCE.particles) drawParticles(ctx, a, now);

        // ----- count-up
        double shown = a.amount >= 0 ? a.amount * easeOutCubic(clamp((t - 0.08f) / 0.25f)) : 0;

        // ----- giant centered amount (crazy)
        if (crazy && t > 0.08f && t < 0.85f) {
            float fade = Math.min(clamp((t - 0.08f) / 0.08f), clamp((0.85f - t) / 0.15f));
            if (fade > 0.05f) {
                int ca = (int) (255 * fade) << 24;
                float pop = 4.5f + 1.0f * Math.max(0f, 1f - (t - 0.08f) / 0.12f) + 0.25f * (float) Math.sin(now / 80.0);
                drawScaled(ctx, tr, "MEGA DONATION!", sw / 2f, sh / 3f - 34, 2.0f, ca | 0xFFFFFF);
                drawScaled(ctx, tr, "+" + fmt(shown), sw / 2f, sh / 3f, pop, ca | Anim.rainbow((now % 1000) / 1000f));
                String sb = a.subtitle == null ? "" : a.subtitle;
                drawScaled(ctx, tr, sb, sw / 2f, sh / 3f + 46, 1.6f, ca | 0xE0E0F0);
            }
        }

        // ----- banner: glow + border
        float pulse = 0.6f + 0.4f * (float) Math.sin(now / 120.0);
        ctx.fill(x - 3, y - 3, x + w + 3, y + h + 3, ((int) (60 * pulse) << 24) | rgb);
        int border = ((int) (255 * pulse) << 24) | rgb;
        ctx.fill(x - 1, y - 1, x + w + 1, y, border);
        ctx.fill(x - 1, y + h, x + w + 1, y + h + 1, border);
        ctx.fill(x - 1, y, x, y + h, border);
        ctx.fill(x + w, y, x + w + 1, y + h, border);

        ctx.fillGradient(x, y, x + w, y + h, 0xF0141420, 0xF00A0A12);
        ctx.fillGradient(x, y, x + 5, y + h, 0xFF000000 | rgb, 0xFF000000 | a.type.dark);

        // shimmer
        float sweep = (t * (crazy ? 4f : 2.5f) * 4800f / a.duration) % 1f;
        int sx = x - 30 + (int) ((w + 60) * sweep);
        for (int i = 0; i < 14; i++) {
            int x1 = Math.max(sx + i, x + 1), x2 = Math.min(sx + i + 1, x + w - 1);
            if (x1 >= x2) continue;
            int al = (int) (45 * (1f - Math.abs(i - 7) / 7f));
            ctx.fill(x1, y + 1, x2, y + h - 1, (al << 24) | 0xFFFFFF);
        }

        float cx = x + w / 2f + 2;
        drawScaled(ctx, tr, a.type.title, cx, y + 7, 1.0f, 0xFF000000 | rgb);
        if (a.amount >= 0) {
            float pop = 1.7f + 0.5f * Math.max(0f, 1f - (t - 0.08f) / 0.1f) * (t > 0.08f ? 1 : 0);
            drawScaled(ctx, tr, "+" + fmt(shown), cx, y + 20, pop, 0xFFFFFFFF);
        } else {
            drawScaled(ctx, tr, "Items are in your inventory!", cx, y + 24, 1.1f, 0xFFFFFFFF);
        }
        String sub = a.subtitle == null ? "" : a.subtitle;
        if (tr.getWidth(sub) > w - 20) sub = tr.trimToWidth(sub, w - 28) + "...";
        drawScaled(ctx, tr, sub, cx, y + h - 13, 1.0f, 0xFFB0B0C0);

        int barW = (int) ((w - 2) * (1f - t));
        ctx.fill(x + 1, y + h - 2, x + 1 + barW, y + h - 1, (0xAA << 24) | rgb);
    }

    private static void play(SoundEvent s, float pitch) {
        if (!Config.INSTANCE.sounds) return;
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(s, pitch, Config.INSTANCE.volume));
    }

    private static void drawParticles(DrawContext ctx, Anim a, long now) {
        float dt = a.lastFrame == 0 ? 0.016f : Math.min(0.05f, (now - a.lastFrame) / 1000f);
        a.lastFrame = now;
        for (int i = 0; i < a.N; i++) {
            if (a.life[i] <= 0) continue;
            a.vy[i] += 220f * dt;
            a.vx[i] *= 0.99f;
            a.px[i] += a.vx[i] * dt;
            a.py[i] += a.vy[i] * dt;
            a.life[i] -= dt;
            int al = (int) (255 * clamp(a.life[i]));
            if (al < 8) continue;
            int s = (int) a.size[i];
            int px = (int) a.px[i], py = (int) a.py[i];
            ctx.fill(px, py, px + s, py + s, (al << 24) | a.col[i]);
        }
    }

    private static void drawScaled(DrawContext ctx, TextRenderer tr, String s, float cx, float y, float scale, int color) {
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(cx, y);
        ctx.getMatrices().scale(scale, scale);
        ctx.drawCenteredTextWithShadow(tr, s, 0, 0, color);
        ctx.getMatrices().popMatrix();
    }

    public static String fmt(double v) {
        if (v >= 1e12) return String.format("$%.2fT", v / 1e12);
        if (v >= 1e9) return String.format("$%.2fB", v / 1e9);
        if (v >= 1e6) return String.format("$%.2fM", v / 1e6);
        if (v >= 1e3) return String.format("$%.1fK", v / 1e3);
        return String.format("$%.0f", v);
    }

    private static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }
    private static float easeOutCubic(float x) { return 1f - (float) Math.pow(1f - x, 3); }
    private static float easeInCubic(float x) { return x * x * x; }
    private static float easeOutBack(float x) {
        float c1 = 1.70158f, c3 = c1 + 1f;
        return 1f + c3 * (float) Math.pow(x - 1f, 3) + c1 * (float) Math.pow(x - 1f, 2);
    }
}
