package com.fighterbot.go;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

/** In-fight HUD: health bars, round pips, timer, special meter, touch buttons. */
public class Hud {

    public static class Button {
        public final float x, y, r;
        public final String label, sub;
        public final int color;
        public boolean enabled = true, glow = false, pressGlow;
        public float cooldownFrac;   // 1 = fully covered

        public Button(float x, float y, float r, String label, String sub, int color) {
            this.x = x; this.y = y; this.r = r; this.label = label; this.sub = sub; this.color = color;
        }
    }

    // layout (virtual 1600x900)
    public static final Button BTN_LEFT = new Button(120, 780, 78, "\u25C0", "MOVE", 0xFF2E3A52);
    public static final Button BTN_RIGHT = new Button(310, 780, 78, "\u25B6", "MOVE", 0xFF2E3A52);
    public static final Button BTN_BLOCK = new Button(505, 800, 68, "\u25A3", "GUARD", 0xFF3A4A66);
    public static final Button BTN_JAB = new Button(1290, 790, 70, "JAB", "FAST", 0xFF1E6F5E);
    public static final Button BTN_HOOK = new Button(1460, 720, 78, "HOOK", "HEAVY", 0xFF8A4A1E);
    public static final Button BTN_UPPER = new Button(1310, 610, 66, "UPR", "LAUNCH", 0xFF6F2E9C);
    public static final Button BTN_SPEC = new Button(1470, 560, 82, "SPEC", "OVERDRIVE", 0xFF0F7FA8);

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path path = new Path();

    private float playerHpLag = 1, rivalHpLag = 1;

    public void draw(Canvas c, Fight fight, float time, int combo, float comboScale) {
        drawSideBar(c, fight.player, true, fight.playerRounds, time, playerHpLag);
        drawSideBar(c, fight.rival, false, fight.rivalRounds, time, rivalHpLag);
        drawTimer(c, fight.clock, time);

        // combo
        if (combo >= 2) {
            paint.setFakeBoldText(true);
            paint.setTextSize(30 + combo * 2);
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setColor(0xFFFFE14A);
            paint.setShadowLayer(12, 0, 0, 0xAAFFC400);
            c.save();
            c.scale(comboScale, comboScale, 240, 240);
            c.drawText(combo + " HIT COMBO", 150, 250, paint);
            c.restore();
            paint.setShadowLayer(0, 0, 0, 0);
        }

        drawButton(c, BTN_LEFT, time);
        drawButton(c, BTN_RIGHT, time);
        drawButton(c, BTN_BLOCK, time);
        drawButton(c, BTN_JAB, time);
        drawButton(c, BTN_HOOK, time);
        drawButton(c, BTN_UPPER, time);
        drawButton(c, BTN_SPEC, time);
    }

    public void updateLag(Fight fight, float lerp) {
        float ph = fight.player.hp / fight.player.maxHp;
        float rh = fight.rival.hp / fight.rival.maxHp;
        playerHpLag = Math.max(ph, playerHpLag + (ph - playerHpLag) * lerp);
        rivalHpLag = Math.max(rh, rivalHpLag + (rh - rivalHpLag) * lerp);
    }

    public void resetLag() {
        playerHpLag = 1;
        rivalHpLag = 1;
    }

    private void drawSideBar(Canvas c, Bot bot, boolean left, int pips, float time, float lag) {
        float frac = bot.hp / bot.maxHp;
        float w = 520, h = 34;
        float x = left ? 40 : 1600 - 40 - w;
        float y = 46;

        // name plate
        paint.setFakeBoldText(true);
        paint.setTextSize(30);
        paint.setTextAlign(left ? Paint.Align.LEFT : Paint.Align.RIGHT);
        paint.setColor(0xFFE8EEF8);
        paint.setShadowLayer(6, 0, 2, 0x99000000);
        c.drawText(bot.name, left ? x : x + w, y - 8, paint);
        paint.setShadowLayer(0, 0, 0, 0);

        // frame
        paint.setColor(0xB0121620);
        rect.set(x - 4, y - 4, x + w + 4, y + h + 4);
        c.drawRoundRect(rect, 8, 8, paint);

        // lag (white chip) bar
        paint.setColor(0xFFF0F4FF);
        float lagW = w * lag;
        if (left) {
            rect.set(x, y, x + lagW, y + h);
            c.drawRoundRect(rect, 4, 4, paint);
        } else {
            rect.set(x + w - lagW, y, x + w, y + h);
            c.drawRoundRect(rect, 4, 4, paint);
        }

        // health fill
        int col = frac > 0.5f ? 0xFF35D46A : (frac > 0.22f ? 0xFFFFC63A : 0xFFFF4040);
        boolean pulse = frac <= 0.22f && (time % 40) < 20;
        paint.setShader(new LinearGradient(x, y, x, y + h,
                brighten(col, 1.3f), darken(col, 0.7f), Shader.TileMode.CLAMP));
        float fw = w * frac;
        if (left) {
            rect.set(x, y, x + fw, y + h);
            c.drawRoundRect(rect, 4, 4, paint);
        } else {
            rect.set(x + w - fw, y, x + w, y + h);
            c.drawRoundRect(rect, 4, 4, paint);
        }
        paint.setShader(null);
        if (pulse) {
            paint.setColor(0x33FFFFFF);
            if (left) {
                rect.set(x, y, x + fw, y + h);
                c.drawRoundRect(rect, 4, 4, paint);
            } else {
                rect.set(x + w - fw, y, x + w, y + h);
                c.drawRoundRect(rect, 4, 4, paint);
            }
        }

        // segment ticks
        paint.setColor(0x66000000);
        for (int i = 1; i < 10; i++) {
            float tx = x + w * i / 10f;
            c.drawRect(tx - 1, y, tx + 1, y + h, paint);
        }

        // round pips
        for (int i = 0; i < 2; i++) {
            float px = left ? x + 14 + i * 34 : x + w - 14 - i * 34;
            paint.setColor(i < pips ? 0xFFFFD24A : 0x66FFFFFF);
            c.drawCircle(px, y + h + 20, 9, paint);
        }

        // special meter (player only, bottom-left of bar)
        paint.setColor(0x8A0E1622);
        float mw = 240, mh = 14;
        float mx = left ? x : x + w - mw;
        float my = y + h + 10;
        rect.set(mx, my, mx + mw, my + mh);
        c.drawRoundRect(rect, 4, 4, paint);
        boolean full = bot.meter >= 100;
        paint.setColor(full ? 0xFF6BFFF2 : 0xFF2E9CC8);
        if (full) {
            paint.setShadowLayer(14, 0, 0, 0xFF19B8E8);
        }
        float mf = bot.meter / 100f;
        if (left) {
            rect.set(mx, my, mx + mw * mf, my + mh);
        } else {
            rect.set(mx + mw * (1 - mf), my, mx + mw, my + mh);
        }
        c.drawRoundRect(rect, 4, 4, paint);
        paint.setShadowLayer(0, 0, 0, 0);
        paint.setFakeBoldText(true);
        paint.setTextSize(16);
        paint.setTextAlign(left ? Paint.Align.LEFT : Paint.Align.RIGHT);
        paint.setColor(full ? 0xFF6BFFF2 : 0xFF8896AC);
        c.drawText(full ? "OVERDRIVE READY" : "OVERDRIVE", left ? mx : mx + mw, my + 30, paint);
    }

    private void drawTimer(Canvas c, int frames, float time) {
        int secs = (int) Math.ceil(frames / 60f);
        float w = 130, h = 62;
        float x = 1600 / 2f - w / 2, y = 30;
        paint.setColor(0xC010141E);
        rect.set(x, y, x + w, y + h);
        c.drawRoundRect(rect, 12, 12, paint);
        paint.setColor(0xFF3CE8FF);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3);
        rect.set(x, y, x + w, y + h);
        c.drawRoundRect(rect, 12, 12, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setFakeBoldText(true);
        paint.setTextSize(44);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(secs <= 10 ? (time % 30 < 15 ? 0xFFFF4040 : 0xFFFF8080) : 0xFFE8EEF8);
        c.drawText(String.valueOf(secs), x + w / 2, y + 48, paint);
    }

    private void drawButton(Canvas c, Button b, float time) {
        float r = b.r * (b.pressGlow ? 0.92f : 1f);
        paint.setShader(new LinearGradient(b.x, b.y - r, b.x, b.y + r,
                brighten(b.color, 1.35f), darken(b.color, 0.55f), Shader.TileMode.CLAMP));
        c.drawCircle(b.x, b.y, r, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(4);
        paint.setColor(b.enabled ? 0xFF9AB0CC : 0x55708090);
        c.drawCircle(b.x, b.y, r, paint);
        paint.setStyle(Paint.Style.FILL);

        if (b.glow) {
            paint.setShadowLayer(20, 0, 0, 0xFF19C8E8);
        }
        paint.setColor(b.enabled ? 0xFFEDF3FC : 0x668098B0);
        paint.setFakeBoldText(true);
        paint.setTextSize(b.r * 0.42f);
        paint.setTextAlign(Paint.Align.CENTER);
        c.drawText(b.label, b.x, b.y + (b.sub != null ? -4 : b.r * 0.15f), paint);
        paint.setShadowLayer(0, 0, 0, 0);
        if (b.sub != null) {
            paint.setTextSize(b.r * 0.20f);
            paint.setColor(0x99FFFFFF);
            c.drawText(b.sub, b.x, b.y + b.r * 0.4f, paint);
        }
        if (b.cooldownFrac > 0) {
            paint.setColor(0x66000000);
            rect.set(b.x - r + 3, b.y - r + 3, b.x + r - 3, b.y + r - 3);
        c.drawArc(rect, -90, 360 * b.cooldownFrac, true, paint);
        }
    }

    private static int brighten(int c, float f) {
        return Color.rgb(Math.min(255, (int) (Color.red(c) * f)),
                Math.min(255, (int) (Color.green(c) * f)),
                Math.min(255, (int) (Color.blue(c) * f)));
    }

    private static int darken(int c, float f) {
        return Color.rgb((int) (Color.red(c) * f), (int) (Color.green(c) * f), (int) (Color.blue(c) * f));
    }
}
