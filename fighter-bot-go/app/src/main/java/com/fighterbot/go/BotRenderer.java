package com.fighterbot.go;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

/**
 * Procedural robot painter: draws a full articulated mech from its current
 * Pose — torso, head, arms, legs, glowing core and visor, damage feedback.
 */
public class BotRenderer {

    private static final float GROUND = 780f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokeP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    public void draw(Canvas c, Bot bot, float time) {
        Pose p = bot.pose;
        float flash = bot.flashTimer > 0 ? bot.flashTimer / 6f : 0;

        int primary = mix(bot.primary, 0xFFFFFF, flash * 0.85f);
        int secondary = mix(bot.secondary, 0xFFFFFF, flash * 0.85f);
        int accent = mix(bot.accent, 0xFFFFFF, flash * 0.5f);
        int dark = mix(0xFF1A1E28, 0xFFFFFF, flash * 0.5f);
        int eyeCol = bot.flashTimer > 0 ? 0xFFFFFF : bot.eye;

        c.save();
        c.translate(bot.x, GROUND);
        c.scale(bot.facing, 1);

        float crouch = p.crouch;
        float bob = p.bounce;

        float hipY = -150 + crouch * 48 + bob * 0.4f;
        float chestY = hipY - 96;
        float shoulderY = hipY - 112;
        float headY = shoulderY - 52;

        // ---- shadow (drawn unmirrored is fine: symmetric) ----
        paint.setShader(null);
        paint.setColor(0x66000000);
        float shW = 150 - crouch * 20;
        c.save();
        c.scale(1, 1);
        rect.set(-shW, -8, shW, 10);
        c.drawOval(rect, paint);
        c.restore();

        // ---- legs (behind torso) ----
        drawLeg(c, p.lHip, p.lKnee, -26, hipY, secondary, dark);
        drawLeg(c, p.rHip, p.rKnee, 26, hipY, secondary, dark);

        // ---- torso ----
        c.save();
        c.translate(0, hipY);
        c.rotate(-p.torsoLean);
        float tw = 74, th = 118;
        paint.setShader(new LinearGradient(-tw, -th, tw, 0,
                brighten(primary, 1.25f), darken(primary, 0.55f), Shader.TileMode.CLAMP));
        rect.set(-tw, -th - 8, tw, 14);
        c.drawRoundRect(rect, 30, 30, paint);
        paint.setShader(null);

        // chest plate
        paint.setColor(brighten(secondary, 1.1f));
        rect.set(-tw * 0.62f, -th + 8, tw * 0.62f, -th + 52);
        c.drawRoundRect(rect, 16, 16, paint);
        // abdomen slats
        paint.setColor(dark);
        for (int i = 0; i < 3; i++) {
            float sy = -th + 62 + i * 15;
            rect.set(-tw * 0.5f, sy, tw * 0.5f, sy + 6);
        c.drawRoundRect(rect, 3, 3, paint);
        }

        // ---- core ----
        float pulse = 0.75f + 0.25f * (float) Math.sin(time * 0.12 + bot.x);
        float coreR = 20 + p.coreGlow * 6;
        int coreCol = accent;
        paint.setShader(new RadialGradient(0, -th * 0.42f, coreR * 2.2f,
                withAlpha(coreCol, (int) (200 * p.coreGlow * pulse)), 0x00000000, Shader.TileMode.CLAMP));
        c.drawCircle(0, -th * 0.42f, coreR * 2.2f, paint);
        paint.setShader(null);
        paint.setColor(coreCol);
        paint.setAlpha((int) (255 * Math.min(1, p.coreGlow * pulse)));
        c.drawCircle(0, -th * 0.42f, coreR, paint);
        paint.setAlpha(255);
        paint.setColor(0xFFFFFFFF);
        c.drawCircle(0, -th * 0.42f, coreR * 0.4f, paint);

        // ---- head ----
        c.save();
        c.translate(0, -th - 14);
        c.rotate(p.headTilt * 0.6f);
        paint.setColor(dark);
        rect.set(-34, -52, 34, 6);
        c.drawRoundRect(rect, 14, 14, paint);   // neck
        paint.setShader(new LinearGradient(-34, -58, 34, 0,
                brighten(primary, 1.3f), darken(primary, 0.6f), Shader.TileMode.CLAMP));
        rect.set(-38, -100, 38, -34);
        c.drawRoundRect(rect, 18, 18, paint);
        paint.setShader(null);
        // visor
        paint.setColor(0xFF0A1218);
        rect.set(-30, -84, 30, -58);
        c.drawRoundRect(rect, 12, 12, paint);
        boolean blink = (time % 240) > 232 && bot.state != Bot.ST_KO;
        if (!blink) {
            paint.setColor(eyeCol);
            paint.setAlpha(230);
            rect.set(-26, -78, 26, -64);
        c.drawRoundRect(rect, 7, 7, paint);
            paint.setAlpha(255);
            paint.setColor(0xFFFFFFFF);
            rect.set(-18, -75, -4, -67);
        c.drawRoundRect(rect, 4, 4, paint);
        }
        // crest fin
        paint.setColor(brighten(secondary, 1.15f));
        path.reset();
        path.moveTo(-8, -100);
        path.lineTo(0, -122);
        path.lineTo(10, -100);
        path.close();
        c.drawPath(path, paint);
        c.restore();
        c.restore();   // torso

        // ---- arms ----
        float shX = 0, shY = shoulderY;
        drawArm(c, shX - 30, shY, p.rShoulder, p.rElbow, false, primary, secondary, dark, time, bot);
        drawArm(c, shX + 26, shY, p.lShoulder, p.lElbow, true, primary, secondary, dark, time, bot);

        c.restore();
    }

    private void drawArm(Canvas c, float sx, float sy, float shoulderDeg, float elbowDeg,
                         boolean lead, int primary, int secondary, int dark, float time, Bot bot) {
        double a = Math.toRadians(shoulderDeg);
        float upLen = 58;
        float ex = sx + (float) Math.cos(a) * upLen;
        float ey = sy + (float) Math.sin(a) * upLen;
        double fa = a + Math.toRadians(elbowDeg);
        float foLen = 54;
        float hx = ex + (float) Math.cos(fa) * foLen;
        float hy = ey + (float) Math.sin(fa) * foLen;

        // shoulder pauldron
        paint.setShader(null);
        paint.setColor(primary);
        c.drawCircle(sx, sy, 24, paint);
        strokeP.setStyle(Paint.Style.STROKE);
        strokeP.setStrokeWidth(3);
        strokeP.setColor(dark);
        c.drawCircle(sx, sy, 24, strokeP);
        paint.setColor(brighten(primary, 1.2f));
        c.drawCircle(sx - 6, sy - 7, 9, paint);

        // upper arm
        stroke(c, sx, sy, ex, ey, 22, secondary, dark);
        // forearm
        stroke(c, ex, ey, hx, hy, 19, brighten(secondary, 1.1f), dark);

        // fist
        paint.setShader(null);
        paint.setColor(lead ? primary : darken(secondary, 0.85f));
        c.save();
        c.translate(hx, hy);
        c.rotate((float) Math.toDegrees(fa));
        rect.set(-8, -17, 26, 17);
        c.drawRoundRect(rect, 8, 8, paint);
        strokeP.setStyle(Paint.Style.STROKE);
        strokeP.setStrokeWidth(3);
        strokeP.setColor(dark);
        rect.set(-8, -17, 26, 17);
        c.drawRoundRect(rect, 8, 8, strokeP);
        // knuckle studs
        paint.setColor(0xFF141821);
        for (int i = -1; i <= 1; i++) {
            c.drawCircle(18, i * 8, 2.6f, paint);
        }
        c.restore();

        // active-punch speed glow
        if (bot.isAttacking() && bot.strikeProgress() > 0.75f) {
            paint.setColor(lead ? 0x66FFFFFF : 0x44FFFFFF);
            c.drawCircle(hx, hy, 30 * (bot.strikeProgress()), paint);
        }
    }

    private void drawLeg(Canvas c, float hipDeg, float kneeDeg, float hipX, float hipY,
                         int secondary, int dark) {
        double a = Math.toRadians(90 + hipDeg);
        float thLen = 76;
        float kx = hipX + (float) Math.cos(a) * thLen;
        float ky = hipY + (float) Math.sin(a) * thLen;
        double ka = a + Math.toRadians(kneeDeg);
        float shLen = 72;
        float fx = kx + (float) Math.cos(ka) * shLen;
        float fy = ky + (float) Math.sin(ka) * shLen;
        // feet land on ground plane
        fy = Math.min(fy, -4);

        stroke(c, hipX, hipY, kx, ky, 26, darken(secondary, 0.9f), dark);
        stroke(c, kx, ky, fx, fy, 22, secondary, dark);

        // foot
        paint.setShader(null);
        paint.setColor(dark);
        rect.set(fx - 16, fy - 8, fx + 30, fy + 8);
        c.drawRoundRect(rect, 8, 8, paint);
        paint.setColor(0xFF10141C);
        rect.set(fx - 16, fy + 2, fx + 30, fy + 8);
        c.drawRoundRect(rect, 6, 6, paint);
    }

    private void stroke(Canvas c, float x0, float y0, float x1, float y1,
                        float w, int color, int dark) {
        paint.setShader(new LinearGradient(x0, y0 - w, x1, y1 + w,
                brighten(color, 1.15f), darken(color, 0.6f), Shader.TileMode.CLAMP));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(w);
        c.drawLine(x0, y0, x1, y1, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(w * 2);
        paint.setColor(0x22000000);
        c.drawLine(x0, y0, x1, y1, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private static int mix(int c1, int c2, float f) {
        if (f <= 0) return c1;
        f = Math.min(1, f);
        int r = (int) (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * f);
        int g = (int) (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * f);
        int b = (int) (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * f);
        return Color.rgb(r, g, b);
    }

    private static int brighten(int c, float f) {
        return Color.rgb(
                Math.min(255, (int) (Color.red(c) * f)),
                Math.min(255, (int) (Color.green(c) * f)),
                Math.min(255, (int) (Color.blue(c) * f)));
    }

    private static int darken(int c, float f) {
        return Color.rgb((int) (Color.red(c) * f), (int) (Color.green(c) * f), (int) (Color.blue(c) * f));
    }

    private static int withAlpha(int c, int a) {
        return Color.argb(a, Color.red(c), Color.green(c), Color.blue(c));
    }
}
