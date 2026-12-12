package com.fighterbot.go;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import java.util.ArrayList;
import java.util.List;

/**
 * Pooled particle system: sparks, glow bursts, smoke, debris, shockwave
 * rings and floating damage numbers.
 */
public class Particles {

    private static final int KIND_SPARK = 0;
    private static final int KIND_GLOW = 1;
    private static final int KIND_SMOKE = 2;
    private static final int KIND_DEBRIS = 3;
    private static final int KIND_RING = 4;
    private static final int KIND_TEXT = 5;
    private static final int KIND_TRAIL = 6;

    private static class P {
        int kind;
        float x, y, vx, vy, size, life, maxLife, grav, data;
        int color;
        String text;
        boolean additive;
    }

    private final List<P> pool = new ArrayList<>();
    private final List<P> live = new ArrayList<>();

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final PorterDuffXfermode add = new PorterDuffXfermode(PorterDuff.Mode.ADD);

    public Particles() {
        textPaint.setStyle(Paint.Style.FILL);
        textPaint.setFakeBoldText(true);
    }

    private P obtain() {
        if (!pool.isEmpty()) {
            return pool.remove(pool.size() - 1);
        }
        return new P();
    }

    private void spawn(P p) {
        live.add(p);
    }

    public void sparks(float x, float y, int style, float power) {
        int n = (int) (10 + power * 10);
        for (int i = 0; i < n; i++) {
            P p = obtain();
            p.kind = KIND_SPARK;
            p.additive = true;
            double a = Math.random() * Math.PI * 2;
            double sp = (2 + Math.random() * 7) * power;
            p.x = x; p.y = y;
            p.vx = (float) (Math.cos(a) * sp);
            p.vy = (float) (Math.sin(a) * sp - 2);
            p.grav = 0.28f;
            p.size = 2 + (float) Math.random() * 3 * power;
            p.maxLife = p.life = 14 + (float) Math.random() * 16;
            p.color = style == 4 ? 0xFF9BE8FF : (style == 3 ? 0xFFFFE07A
                    : (Math.random() < 0.5f ? 0xFFFFD24A : 0xFFFF8A3C));
            spawn(p);
        }
        // debris chunks on heavy hits
        if (power > 1.1f) {
            for (int i = 0; i < 5; i++) {
                P p = obtain();
                p.kind = KIND_DEBRIS;
                p.additive = false;
                double a = -Math.PI / 2 + (Math.random() - 0.5) * 2.2;
                double sp = 3 + Math.random() * 5;
                p.x = x; p.y = y;
                p.vx = (float) (Math.cos(a) * sp);
                p.vy = (float) (Math.sin(a) * sp);
                p.grav = 0.34f;
                p.size = 3 + (float) Math.random() * 4;
                p.maxLife = p.life = 30 + (float) Math.random() * 20;
                p.color = 0xFF5A6272;
                spawn(p);
            }
        }
    }

    public void glow(float x, float y, int color, float size, int life) {
        P p = obtain();
        p.kind = KIND_GLOW;
        p.additive = true;
        p.x = x; p.y = y;
        p.vx = 0; p.vy = 0;
        p.grav = 0;
        p.size = size;
        p.maxLife = p.life = life;
        p.color = color;
        spawn(p);
    }

    public void ring(float x, float y, int color, float size) {
        P p = obtain();
        p.kind = KIND_RING;
        p.additive = true;
        p.x = x; p.y = y;
        p.size = size;
        p.maxLife = p.life = 18;
        p.color = color;
        spawn(p);
    }

    public void smoke(float x, float y, float vx, float vy) {
        P p = obtain();
        p.kind = KIND_SMOKE;
        p.additive = false;
        p.x = x; p.y = y;
        p.vx = vx + (float) (Math.random() - 0.5);
        p.vy = vy - 0.4f - (float) Math.random() * 0.6f;
        p.grav = -0.015f;
        p.size = 10 + (float) Math.random() * 14;
        p.maxLife = p.life = 40 + (float) Math.random() * 30;
        p.color = 0xFF3A4048;
        spawn(p);
    }

    public void trail(float x, float y, float size, int color, int life) {
        P p = obtain();
        p.kind = KIND_TRAIL;
        p.additive = true;
        p.x = x; p.y = y;
        p.size = size;
        p.maxLife = p.life = life;
        p.color = color;
        spawn(p);
    }

    public void damageText(float x, float y, int dmg, boolean crit) {
        P p = obtain();
        p.kind = KIND_TEXT;
        p.additive = false;
        p.x = x + (float) (Math.random() - 0.5) * 30;
        p.y = y - 20;
        p.vx = (float) (Math.random() - 0.5) * 1.2f;
        p.vy = -3.2f;
        p.grav = 0.09f;
        p.maxLife = p.life = 42;
        p.text = String.valueOf(Math.round(dmg));
        p.data = crit ? 1 : 0;
        p.color = crit ? 0xFFFFE14A : 0xFFFFFFFF;
        spawn(p);
    }

    public void meterBurst(float x, float y) {
        for (int i = 0; i < 26; i++) {
            P p = obtain();
            p.kind = KIND_SPARK;
            p.additive = true;
            double a = Math.random() * Math.PI * 2;
            double sp = 3 + Math.random() * 8;
            p.x = x; p.y = y + (float) (Math.random() - 0.5) * 160;
            p.vx = (float) (Math.cos(a) * sp * 0.4);
            p.vy = (float) (Math.sin(a) * sp);
            p.grav = -0.05f;
            p.size = 2 + (float) Math.random() * 3;
            p.maxLife = p.life = 24 + (float) Math.random() * 20;
            p.color = 0xFF6BFFF2;
            spawn(p);
        }
        ring(x, y, 0xFF6BFFF2, 60);
    }

    public void update() {
        for (int i = live.size() - 1; i >= 0; i--) {
            P p = live.get(i);
            p.life--;
            p.x += p.vx;
            p.y += p.vy;
            p.vy += p.grav;
            if (p.kind == KIND_SMOKE) p.size += 0.5f;
            if (p.life <= 0) {
                live.remove(i);
                pool.add(p);
            }
        }
    }

    public void draw(Canvas c, float shakeX, float shakeY) {
        // non-additive first
        for (int pass = 0; pass < 2; pass++) {
            boolean additive = pass == 1;
            for (int i = 0; i < live.size(); i++) {
                P p = live.get(i);
                if (p.additive != additive) continue;
                float f = p.life / p.maxLife;
                switch (p.kind) {
                    case KIND_SPARK: {
                        paint.setXfermode(add);
                        paint.setColor(p.color);
                        paint.setAlpha((int) (255 * f));
                        c.drawLine(p.x, p.y, p.x - p.vx * 2.4f, p.y - p.vy * 2.4f, paint);
                        paint.setXfermode(null);
                        break;
                    }
                    case KIND_GLOW: {
                        paint.setXfermode(add);
                        paint.setShader(new RadialGradient(p.x, p.y, p.size * (2 - f),
                                p.color, 0x00000000, Shader.TileMode.CLAMP));
                        paint.setAlpha((int) (220 * f));
                        c.drawCircle(p.x, p.y, p.size * (2 - f), paint);
                        paint.setShader(null);
                        paint.setXfermode(null);
                        break;
                    }
                    case KIND_RING: {
                        paint.setXfermode(add);
                        paint.setStyle(Paint.Style.STROKE);
                        paint.setStrokeWidth(4 * f + 1);
                        paint.setColor(p.color);
                        paint.setAlpha((int) (255 * f));
                        c.drawCircle(p.x, p.y, p.size * (1.6f - f * 1.2f) + 10, paint);
                        paint.setStyle(Paint.Style.FILL);
                        paint.setXfermode(null);
                        break;
                    }
                    case KIND_SMOKE: {
                        paint.setColor(p.color);
                        paint.setAlpha((int) (110 * f * f));
                        c.drawCircle(p.x, p.y, p.size, paint);
                        break;
                    }
                    case KIND_DEBRIS: {
                        paint.setColor(p.color);
                        paint.setAlpha((int) (255 * f));
                        c.save();
                        c.translate(p.x, p.y);
                        c.rotate(p.life * 17);
                        c.drawRect(-p.size, -p.size * 0.6f, p.size, p.size * 0.6f, paint);
                        c.restore();
                        break;
                    }
                    case KIND_TRAIL: {
                        paint.setXfermode(add);
                        paint.setColor(p.color);
                        paint.setAlpha((int) (140 * f));
                        c.drawCircle(p.x, p.y, p.size * f, paint);
                        paint.setXfermode(null);
                        break;
                    }
                    case KIND_TEXT: {
                        float scale = 1 + (1 - f) * 0.4f;
                        textPaint.setColor(p.color);
                        textPaint.setAlpha(Math.min(255, (int) (300 * f)));
                        textPaint.setTextSize(p.data > 0 ? 40 * scale : 30 * scale);
                        textPaint.setStrokeWidth(6);
                        textPaint.setStyle(Paint.Style.STROKE);
                        textPaint.setColor(0xFF000000);
                        textPaint.setAlpha((int) (160 * f));
                        c.drawText(p.text, p.x, p.y, textPaint);
                        textPaint.setStyle(Paint.Style.FILL);
                        textPaint.setColor(p.color);
                        textPaint.setAlpha(Math.min(255, (int) (300 * f)));
                        c.drawText(p.text, p.x, p.y, textPaint);
                        break;
                    }
                }
            }
        }
        paint.setAlpha(255);
    }

    public boolean isEmpty() {
        return live.isEmpty();
    }

    public void clear() {
        for (P p : live) pool.add(p);
        live.clear();
    }
}
