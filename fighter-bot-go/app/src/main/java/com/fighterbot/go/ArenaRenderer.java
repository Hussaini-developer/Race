package com.fighterbot.go;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

/** Arena backdrop: crowd, jumbotron, spotlights, ring floor and ropes. */
public class ArenaRenderer {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tex = new Paint();
    private final Path path = new Path();
    private final RectF rect = new RectF();

    private static final int CROWD_ROWS = 6;
    private static final int CROWD_PER_ROW = 42;
    private final float[] crowdX = new float[CROWD_ROWS * CROWD_PER_ROW];
    private final float[] crowdY = new float[CROWD_ROWS * CROWD_PER_ROW];
    private final float[] crowdSeed = new float[CROWD_ROWS * CROWD_PER_ROW];

    public ArenaRenderer() {
        for (int r = 0; r < CROWD_ROWS; r++) {
            for (int i = 0; i < CROWD_PER_ROW; i++) {
                int idx = r * CROWD_PER_ROW + i;
                crowdX[idx] = -40 + i * (1680f / CROWD_PER_ROW) + (float) Math.sin(idx * 13.7) * 14;
                crowdY[idx] = 300 + r * 36 + (float) Math.sin(idx * 7.3) * 10;
                crowdSeed[idx] = (float) Math.abs(Math.sin(idx * 31.7));
            }
        }
    }

    public void draw(Canvas c, float time, boolean fightPulse) {
        int W = 1600, H = 900;

        // back wall
        paint.setShader(new LinearGradient(0, 0, 0, 620,
                Color.rgb(14, 16, 26), Color.rgb(26, 30, 48), Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, 620, paint);
        paint.setShader(null);

        // spotlights sweeping
        paint.setXfermode(null);
        for (int s = 0; s < 2; s++) {
            float phase = time * (s == 0 ? 0.004f : 0.0031f) + s * 2.4f;
            float ox = W * 0.5f + (float) Math.sin(phase) * W * 0.38f;
            path.reset();
            path.moveTo(s == 0 ? 200 : W - 200, -20);
            path.lineTo(ox - 150, 640);
            path.lineTo(ox + 150, 640);
            path.close();
            paint.setShader(new LinearGradient(0, 0, 0, 640,
                    0x30A8C8FF, 0x03A8C8FF, Shader.TileMode.CLAMP));
            c.drawPath(path, paint);
            paint.setShader(null);
        }

        // jumbotron
        paint.setColor(0xFF05070C);
        rect.set(W / 2 - 300, 20, W / 2 + 300, 190);
        c.drawRoundRect(rect, 18, 18, paint);
        paint.setColor(0xFF1C2436);
        rect.set(W / 2 - 306, 14, W / 2 + 306, 196);
        c.drawRoundRect(rect, 18, 18, paint);
        paint.setColor(0xFF05070C);
        rect.set(W / 2 - 292, 24, W / 2 + 292, 186);
        c.drawRoundRect(rect, 12, 12, paint);
        // title
        paint.setFakeBoldText(true);
        paint.setTextSize(74);
        paint.setTextAlign(Paint.Align.CENTER);
        int glow = 0xFF3CE8FF;
        paint.setColor(glow);
        paint.setAlpha(fightPulse ? 255 : 210);
        c.drawText("FIGHTER BOT GO", W / 2, 122, paint);
        paint.setAlpha(255);
        paint.setTextSize(22);
        paint.setColor(0xFF6A7A96);
        paint.setFakeBoldText(false);
        c.drawText("WORLD CIRCUIT  //  NIGHT SHIFT", W / 2, 160, paint);
        // scanline shimmer
        paint.setColor(0x14FFFFFF);
        float sy = 24 + ((time * 1.5f) % 160);
        c.drawRect(W / 2 - 292, sy, W / 2 + 292, sy + 3, paint);

        // crowd
        for (int r = 0; r < CROWD_ROWS; r++) {
            float rowT = r / (float) (CROWD_ROWS - 1);
            for (int i = 0; i < CROWD_PER_ROW; i++) {
                int idx = r * CROWD_PER_ROW + i;
                float flick = 0.55f + 0.45f * (float) Math.sin(time * (0.05f + crowdSeed[idx] * 0.09f) + crowdSeed[idx] * 40);
                int shade = Color.rgb(
                        (int) (26 + 30 * rowT * flick),
                        (int) (28 + 32 * rowT * flick),
                        (int) (42 + 46 * rowT * flick));
                paint.setColor(shade);
                float cr = 12 + rowT * 8;
                c.drawCircle(crowdX[idx], crowdY[idx], cr, paint);
                // occasional camera flash
                float fl = (float) Math.sin(time * 0.021 + crowdSeed[idx] * 90);
                if (fl > 0.995f) {
                    paint.setColor(0xB0FFFFFF);
                    c.drawCircle(crowdX[idx], crowdY[idx] - cr * 0.4f, cr * 0.5f, paint);
                }
            }
        }

        // haze band between crowd and ring
        paint.setShader(new LinearGradient(0, 500, 0, 640,
                0x00101828, 0x28304A66, Shader.TileMode.CLAMP));
        c.drawRect(0, 500, W, 640, paint);
        paint.setShader(null);

        // ---- ring floor (perspective trapezoid) ----
        paint.setShader(new LinearGradient(0, 560, 0, H,
                Color.rgb(46, 50, 68), Color.rgb(24, 26, 38), Shader.TileMode.CLAMP));
        path.reset();
        path.moveTo(140, 560);
        path.lineTo(W - 140, 560);
        path.lineTo(W + 60, H);
        path.lineTo(-60, H);
        path.close();
        c.drawPath(path, paint);
        paint.setShader(null);

        // canvas seams
        paint.setStrokeWidth(2);
        paint.setColor(0x14FFFFFF);
        for (int i = 1; i < 6; i++) {
            float f = i / 6f;
            float y = 560 + f * (H - 560);
            float halfW = 140 + f * (W + 120 - 2 * 140) / 2f;
            c.drawLine(W / 2 - halfW, y, W / 2 + halfW, y, paint);
        }
        for (int i = -3; i <= 3; i++) {
            c.drawLine(W / 2 + i * 220, 560, W / 2 + i * 300, H, paint);
        }
        // center emblem
        paint.setColor(0x123CE8FF);
        c.drawCircle(W / 2, 740, 120, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(6);
        c.drawCircle(W / 2, 740, 120, paint);
        paint.setStyle(Paint.Style.FILL);

        // back ropes
        drawRopes(c, 560, 140, W - 140, true);

        // corner posts (back)
        paint.setColor(0xFF2A2F42);
        rect.set(120, 470, 156, 640);
        c.drawRoundRect(rect, 8, 8, paint);
        rect.set(W - 156, 470, W - 120, 640);
        c.drawRoundRect(rect, 8, 8, paint);
        paint.setColor(0xFF3CE8FF);
        c.drawRect(128, 480, 148, 496, paint);
        c.drawRect(W - 148, 480, W - 128, 496, paint);
    }

    private void drawRopes(Canvas c, float y, float x0, float x1, boolean back) {
        for (int i = 0; i < 3; i++) {
            float ry = y - 10 + i * 34;
            float sag = 8 + i * 2;
            paint.setShader(null);
            paint.setColor(back ? 0xFF5A647E : 0xFF7A86A4);
            paint.setStrokeWidth(back ? 7 : 10);
            paint.setStyle(Paint.Style.STROKE);
            path.reset();
            path.moveTo(x0, ry);
            path.quadTo((x0 + x1) / 2, ry + sag, x1, ry);
            c.drawPath(path, paint);
        }
        paint.setStyle(Paint.Style.FILL);
    }

    /** Foreground ring edge drawn over the bots for depth. */
    public void drawForeground(Canvas c, float time) {
        // near-edge pad highlight
        paint.setShader(new LinearGradient(0, 860, 0, 900,
                0x00000000, 0x66000000, Shader.TileMode.CLAMP));
        c.drawRect(0, 860, 1600, 900, paint);
        paint.setShader(null);
    }
}
