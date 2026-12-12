package com.fighterbot.go;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.ArrayList;
import java.util.List;

/** Menu, ladder, workshop and result screens. Pure Canvas UI. */
public class Screens {

    public static class UiButton {
        public final float x, y, w, h;
        public final String label, sub;
        public final int color;
        public final int id;
        public boolean enabled = true;

        public UiButton(float x, float y, float w, float h, String label, String sub, int color, int id) {
            this.x = x; this.y = y; this.w = w; this.h = h;
            this.label = label; this.sub = sub; this.color = color; this.id = id;
        }

        public boolean hit(float px, float py) {
            return px >= x && px <= x + w && py >= y && py <= y + h;
        }
    }

    public static final int ID_FIGHT = 1;
    public static final int ID_RIVALS = 2;
    public static final int ID_WORKSHOP = 3;
    public static final int ID_BACK = 4;
    public static final int ID_BUY0 = 10;
    public static final int ID_BUY1 = 11;
    public static final int ID_BUY2 = 12;
    public static final int ID_BUY3 = 13;
    public static final int ID_CONTINUE = 20;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    public final List<UiButton> buttons = new ArrayList<>();

    private float time;

    public void beginFrame(float t) {
        time = t;
        buttons.clear();
    }

    // ------------------------------------------------------------------ menu

    public void drawMenu(Canvas c, Progress progress, Bitmap menuBg) {
        if (menuBg != null) {
            c.drawBitmap(menuBg, null, rectF(0, 0, 1600, 900), null);
            paint.setShader(new LinearGradient(0, 0, 0, 900,
                    0x88101420, 0xE8060810, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, 1600, 900, paint);
            paint.setShader(null);
        } else {
            backdrop(c);
        }

        // logo
        paint.setFakeBoldText(true);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(110);
        paint.setShadowLayer(30, 0, 0, 0xB03CE8FF);
        paint.setColor(0xFFEDF6FF);
        c.drawText("FIGHTER BOT", 800, 250, paint);
        paint.setShadowLayer(0, 0, 0, 0);
        paint.setTextSize(58);
        paint.setColor(0xFF6BFFF2);
        c.drawText("G O", 800, 330, paint);

        // animated sheen across logo
        float sx = (time * 400) % 2400 - 400;
        paint.setShader(new LinearGradient(sx - 80, 140, sx + 80, 340,
                0x00FFFFFF, 0x40FFFFFF, Shader.TileMode.CLAMP));
        c.drawRect(300, 140, 1300, 340, paint);
        paint.setShader(null);

        paint.setFakeBoldText(false);
        paint.setTextSize(24);
        paint.setColor(0xFF8A9AB6);
        c.drawText("BUILD YOUR MACHINE. CLIMB THE CIRCUIT. BREAK THE CHAMPION.", 800, 380, paint);

        button(c, 620, 470, 360, 96, "FIGHT", nextLabel(progress), 0xFF1FA8A0, ID_FIGHT);
        button(c, 620, 590, 360, 80, "RIVALS", "LADDER", 0xFF2E3A52, ID_RIVALS);
        button(c, 620, 694, 360, 80, "WORKSHOP", "UPGRADES", 0xFF6F4AA8, ID_WORKSHOP);
        paint.setFakeBoldText(false);

        // credits + record
        paint.setFakeBoldText(true);
        paint.setTextSize(30);
        paint.setColor(0xFFFFD24A);
        paint.setTextAlign(Paint.Align.LEFT);
        c.drawText("\u25CF " + progress.credits + " CREDITS", 60, 856, paint);
        paint.setColor(0xFF8A9AB6);
        c.drawText("W " + progress.wins + "  /  L " + progress.losses, 60, 886, paint);
    }

    private String nextLabel(Progress p) {
        if (p.isChampion()) return "DEFEND TITLE";
        return "VS " + Opponents.get(p.ladderIndex).name;
    }

    // ---------------------------------------------------------------- ladder

    public void drawLadder(Canvas c, Progress progress, Bitmap[] portraits) {
        backdrop(c);
        header(c, "CIRCUIT LADDER");

        for (int i = 0; i < Opponents.LADDER.length; i++) {
            Opponents.Rival r = Opponents.LADDER[i];
            float y = 220 + i * 100;
            boolean beaten = progress.ladderIndex > i;
            boolean current = progress.ladderIndex == i;

            paint.setColor(current ? 0x3028C8E8 : 0x20182030);
            rect.set(220, y, 1380, y + 84);
        c.drawRoundRect(rect, 14, 14, paint);
            if (current) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3);
                paint.setColor(0xFF3CE8FF);
                rect.set(220, y, 1380, y + 84);
        c.drawRoundRect(rect, 14, 14, paint);
                paint.setStyle(Paint.Style.FILL);
            }

            // bot portrait
            rectF(236, y + 6, 312, y + 78);
            paint.setColor(0xFF0A0E16);
            c.drawRoundRect(rect, 10, 10, paint);
            if (portraits != null && portraits[i] != null) {
                c.drawBitmap(portraits[i],
                        new Rect(96, 40, 416, 600),
                        rectF(240, y + 10, 308, y + 74), null);
            } else {
                paint.setColor(r.colors[0]);
                rect.set(240, y + 16, 300, y + 68);
                c.drawRoundRect(rect, 10, 10, paint);
                paint.setColor(r.colors[3]);
                rect.set(250, y + 30, 290, y + 42);
                c.drawRoundRect(rect, 6, 6, paint);
            }

            paint.setFakeBoldText(true);
            paint.setTextSize(34);
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setColor(beaten ? 0xFF7FD8A0 : 0xFFE8EEF8);
            c.drawText(r.name, 330, y + 38, paint);
            paint.setFakeBoldText(false);
            paint.setTextSize(22);
            paint.setColor(0xFF8A9AB6);
            c.drawText(r.title, 330, y + 66, paint);

            paint.setFakeBoldText(true);
            paint.setTextSize(26);
            paint.setTextAlign(Paint.Align.RIGHT);
            paint.setColor(beaten ? 0xFF7FD8A0 : 0xFFFFD24A);
            c.drawText(beaten ? "DEFEATED" : ("+" + r.reward + " CR"), 1350, y + 50, paint);
        }

        back(c, 60, 800);
        paint.setFakeBoldText(false);
    }

    // -------------------------------------------------------------- workshop

    public void drawWorkshop(Canvas c, Progress progress) {
        backdrop(c);
        header(c, "THE WORKSHOP");

        paint.setFakeBoldText(true);
        paint.setTextSize(30);
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setColor(0xFFFFD24A);
        c.drawText("\u25CF " + progress.credits + " CREDITS", 240, 190, paint);

        for (int i = 0; i < 4; i++) {
            float y = 230 + i * 128;
            int lvl = progress.upgrades[i];
            paint.setColor(0x20182030);
            rect.set(220, y, 1380, y + 108);
        c.drawRoundRect(rect, 14, 14, paint);

            paint.setFakeBoldText(true);
            paint.setTextSize(36);
            paint.setColor(0xFFE8EEF8);
            paint.setTextAlign(Paint.Align.LEFT);
            c.drawText(Progress.UPGRADE_NAMES[i], 250, y + 46, paint);
            paint.setFakeBoldText(false);
            paint.setTextSize(21);
            paint.setColor(0xFF8A9AB6);
            c.drawText(Progress.UPGRADE_DESC[i], 250, y + 78, paint);

            // level pips
            for (int p = 0; p < Progress.MAX_LEVEL; p++) {
                paint.setColor(p < lvl ? 0xFF6BFFF2 : 0x33FFFFFF);
                c.drawCircle(620 + p * 34, y + 38, 10, paint);
            }

            boolean maxed = lvl >= Progress.MAX_LEVEL;
            int cost = Progress.upgradeCost(lvl);
            boolean can = progress.credits >= cost && !maxed;
            int btnColor = maxed ? 0xFF3A4258 : (can ? 0xFF1FA87A : 0xFF2E3A52);
            paint.setShader(new LinearGradient(1150, y + 18, 1150, y + 90,
                    brighten(btnColor, 1.25f), darken(btnColor, 0.7f), Shader.TileMode.CLAMP));
            rect.set(1150, y + 18, 1350, y + 90);
            c.drawRoundRect(rect, 14, 14, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            paint.setColor(can ? 0x88FFFFFF : 0x33556070);
            c.drawRoundRect(rect, 14, 14, paint);
            paint.setStyle(Paint.Style.FILL);
            UiButton b = new UiButton(1150, y + 18, 200, 72,
                    maxed ? "MAX" : ("BUY " + cost), null, btnColor, ID_BUY0 + i);
            b.enabled = can;
            buttons.add(b);
            paint.setFakeBoldText(true);
            paint.setTextSize(28);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setColor(can ? 0xFFEDFFF8 : 0x77809AAC);
            c.drawText(maxed ? "MAX" : ("BUY " + cost), b.x + 100, y + 62, paint);
        }

        back(c, 60, 800);
        paint.setFakeBoldText(false);
    }

    // --------------------------------------------------------------- results

    public void drawResult(Canvas c, boolean victory, Opponents.Rival rival, int credits, Progress progress, boolean champion, Bitmap winnerArt) {
        c.drawColor(0x90050810);
        if (winnerArt != null) {
            c.drawBitmap(winnerArt, new Rect(96, 40, 416, 600), rectF(1140, 160, 1500, 610), null);
        }

        paint.setFakeBoldText(true);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(96);
        paint.setShadowLayer(26, 0, 0, victory ? 0xB035D46A : 0xB0FF4040);
        paint.setColor(victory ? 0xFFB8FFD0 : 0xFFFFB0B0);
        c.drawText(victory ? "VICTORY" : "DEFEAT", 800, 300, paint);
        paint.setShadowLayer(0, 0, 0, 0);

        paint.setTextSize(30);
        paint.setColor(0xFFC8D4E8);
        if (champion) {
            paint.setColor(0xFFFFD24A);
            paint.setTextSize(34);
            c.drawText("YOU ARE THE CIRCUIT CHAMPION!", 800, 370, paint);
            paint.setTextSize(26);
            paint.setColor(0xFFC8D4E8);
        } else {
            c.drawText(victory ? (rival.name + " IS SCRAP") : (rival.name + " WINS THE MATCH"), 800, 370, paint);
        }

        paint.setTextSize(40);
        paint.setColor(0xFFFFD24A);
        c.drawText("+" + credits + " CREDITS", 800, 450, paint);

        button(c, 620, 560, 360, 90, "CONTINUE", null, 0xFF1FA8A0, ID_CONTINUE);
        paint.setFakeBoldText(false);
    }

    // -------------------------------------------------------------- helpers

    private RectF rectF(float l, float t, float r, float b) {
        rect.set(l, t, r, b);
        return rect;
    }

    private void backdrop(Canvas c) {
        paint.setShader(new LinearGradient(0, 0, 0, 900,
                Color.rgb(12, 14, 24), Color.rgb(20, 24, 40), Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 1600, 900, paint);
        paint.setShader(null);
        // deco grid
        paint.setColor(0x0A3CE8FF);
        paint.setStrokeWidth(1);
        for (int x = 0; x <= 1600; x += 80) c.drawLine(x, 0, x, 900, paint);
        for (int y = 0; y <= 900; y += 80) c.drawLine(0, y, 1600, y, paint);
    }

    private void header(Canvas c, String title) {
        paint.setFakeBoldText(true);
        paint.setTextSize(52);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(0xFFEDF6FF);
        paint.setShadowLayer(14, 0, 0, 0x803CE8FF);
        c.drawText(title, 800, 140, paint);
        paint.setShadowLayer(0, 0, 0, 0);
        paint.setColor(0xFF3CE8FF);
        c.drawRect(700, 160, 900, 165, paint);
    }

    private void back(Canvas c, float x, float y) {
        UiButton b = new UiButton(x, y, 220, 70, "\u25C0  BACK", null, 0xFF2E3A52, ID_BACK);
        buttons.add(b);
        paint.setFakeBoldText(true);
        paint.setTextSize(30);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(0xFFEDF3FC);
        c.drawText("\u25C0  BACK", b.x + 110, y + 45, paint);
    }

    private void button(Canvas c, float x, float y, float w, float h,
                        String label, String sub, int color, int id) {
        UiButton b = new UiButton(x, y, w, h, label, sub, color, id);
        buttons.add(b);
        paint.setShader(new LinearGradient(x, y, x, y + h,
                brighten(color, 1.25f), darken(color, 0.7f), Shader.TileMode.CLAMP));
        rect.set(x, y, x + w, y + h);
        c.drawRoundRect(rect, 18, 18, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3);
        paint.setColor(0x66FFFFFF);
        rect.set(x, y, x + w, y + h);
        c.drawRoundRect(rect, 18, 18, paint);
        paint.setStyle(Paint.Style.FILL);

        paint.setFakeBoldText(true);
        paint.setTextSize(40);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(0xFFFFFFFF);
        c.drawText(label, x + w / 2, y + h / 2 + (sub != null ? 0 : 14), paint);
        if (sub != null) {
            paint.setTextSize(20);
            paint.setColor(0xCCFFFFFF);
            c.drawText(sub, x + w / 2, y + h / 2 + 30, paint);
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
