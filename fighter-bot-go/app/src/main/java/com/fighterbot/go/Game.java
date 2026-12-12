package com.fighterbot.go;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;

import java.util.ArrayList;
import java.util.List;

/** Central game controller: screens, match flow, effects, persistence. */
public class Game implements Fight.Effects, Input.FightActions {

    public static final int SC_MENU = 0, SC_LADDER = 1, SC_WORKSHOP = 2,
            SC_FIGHT = 3, SC_RESULT = 4, SC_CHAMPION = 5;

    public int screen = SC_MENU;

    public Progress progress;
    public Fight fight;
    public final Particles particles = new Particles();
    public final BotRenderer botRenderer = new BotRenderer();
    public final ArenaRenderer arenaRenderer = new ArenaRenderer();
    public final Hud hud = new Hud();
    public final Screens screens = new Screens();
    public final Audio audio;

    public Bitmap menuBg;
    public Bitmap[] rivalPortraits = new Bitmap[Opponents.LADDER.length];
    public Bitmap playerPortrait;

    private float time;
    private float shakeX, shakeY, shakeMag;
    private float zoom = 1, zoomTarget = 1;
    private float flashAlpha;
    private int comboScaleTick;

    private static class Announce {
        String text;
        int kind;
        int life, maxLife;
    }

    private final List<Announce> announces = new ArrayList<>();
    private boolean resultVictory;
    private int resultCredits;
    private boolean resultChampion;

    public Game(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences("fighterbot", Context.MODE_PRIVATE);
        progress = Progress.deserialize(prefs.getString("progress", null));
        audio = new Audio(ctx);
        audio.crowdLoop(ctx);
        loadArt(ctx);
    }

    private void loadArt(Context ctx) {
        try {
            menuBg = BitmapFactory.decodeStream(ctx.getAssets().open("renders/menu_bg.jpg"));
            for (int i = 0; i < rivalPortraits.length; i++) {
                rivalPortraits[i] = BitmapFactory.decodeStream(
                        ctx.getAssets().open("renders/rival" + i + ".jpg"));
            }
            playerPortrait = BitmapFactory.decodeStream(ctx.getAssets().open("renders/player.jpg"));
        } catch (Exception e) {
            menuBg = null;
        }
    }

    public void save(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences("fighterbot", Context.MODE_PRIVATE);
        prefs.edit().putString("progress", progress.serialize()).apply();
    }

    // ------------------------------------------------------------ lifecycle

    public void update(float dt) {
        time += dt;
        particles.update();
        comboScaleTick++;

        shakeMag *= 0.88f;
        if (shakeMag < 0.1f) shakeMag = 0;
        shakeX = (float) (Math.random() - 0.5) * shakeMag;
        shakeY = (float) (Math.random() - 0.5) * shakeMag;
        zoom += (zoomTarget - zoom) * 0.08f;
        if (Math.abs(zoom - 1) < 0.002f) zoom = 1;
        flashAlpha *= 0.86f;

        for (int i = announces.size() - 1; i >= 0; i--) {
            Announce a = announces.get(i);
            a.life--;
            if (a.life <= 0) announces.remove(i);
        }

        if (screen == SC_FIGHT && fight != null) {
            hud.updateLag(fight, 0.06f);
            fight.update(input != null ? input.moveDir : 0,
                    input != null && input.blockHeld, 1f);
            if (fight.roundState == Fight.RS_MATCH_END && fight.stateTimer == 1) {
                // handled once via callback below (finishMatch)
            }
        }
    }

    public Input input;

    public void attachInput(Input input) {
        this.input = input;
    }

    // -------------------------------------------------------------- effects

    @Override
    public void sfx(String id) {
        audio.play(id);
        if (id.equals("heavy") || id.equals("special")) audio.vibrate(35);
        if (id.equals("ko")) audio.vibrate(120);
        audio.setCrowdVolume(id.equals("bell") ? 0.75f : 0.5f);
    }

    @Override
    public void sparks(float x, float y, int kind, float power) {
        particles.sparks(x, y, kind, power);
        Bot b = fight.player;
        if (b.hp < b.maxHp * 0.3f && Math.random() < 0.5f) {
            particles.smoke(b.x + (float) (Math.random() - 0.5) * 60, 560, 0, -0.4f);
        }
        Bot r = fight.rival;
        if (r.hp < r.maxHp * 0.3f && Math.random() < 0.5f) {
            particles.smoke(r.x + (float) (Math.random() - 0.5) * 60, 560, 0, -0.4f);
        }
    }

    @Override
    public void shake(float mag) {
        shakeMag = Math.max(shakeMag, mag);
    }

    @Override
    public void hitstop(int frames) {
        fight.hitstop = Math.max(fight.hitstop, frames);
    }

    @Override
    public void flash(float alpha) {
        flashAlpha = Math.max(flashAlpha, alpha);
    }

    @Override
    public void announce(String text, int kind) {
        Announce a = new Announce();
        a.text = text;
        a.kind = kind;
        a.maxLife = a.life = kind == 1 ? 55 : (kind == 2 ? 150 : 90);
        announces.add(a);
    }

    @Override
    public void meterBurst(float x, float y) {
        particles.meterBurst(x, y);
    }

    @Override
    public void zoom(float amount) {
        zoomTarget = amount;
    }

    // ---------------------------------------------------------------- input

    @Override
    public void onAction(int action) {
        if (screen != SC_FIGHT || fight == null) return;
        fight.action(action);
    }

    @Override
    public void onTap(float x, float y) {
        if (screen == SC_FIGHT) return;
        if (screen == SC_CHAMPION) {
            screen = SC_MENU;
            audio.play("ui");
            return;
        }

        // hit-test the buttons built during the previous render
        for (Screens.UiButton b : screens.buttons) {
            if (b.hit(x, y) && b.enabled) {
                audio.play("ui");
                handleUi(b.id);
                return;
            }
        }
    }

    private void handleUi(int id) {
        switch (id) {
            case Screens.ID_FIGHT:
                startFight();
                break;
            case Screens.ID_RIVALS:
                screen = SC_LADDER;
                break;
            case Screens.ID_WORKSHOP:
                screen = SC_WORKSHOP;
                break;
            case Screens.ID_BACK:
                screen = SC_MENU;
                break;
            case Screens.ID_CONTINUE:
                screen = SC_MENU;
                if (resultChampion) screen = SC_CHAMPION;
                break;
            case Screens.ID_BUY0:
            case Screens.ID_BUY1:
            case Screens.ID_BUY2:
            case Screens.ID_BUY3:
                int track = id - Screens.ID_BUY0;
                if (progress.buy(track)) audio.play("win");
                else audio.play("block");
                break;
        }
    }

    // ----------------------------------------------------------- match flow

    public void startFight() {
        Opponents.Rival rival = Opponents.get(Math.min(progress.ladderIndex, Opponents.LADDER.length - 1));
        hud.resetLag();
        particles.clear();
        announces.clear();
        fight = new Fight(this, rival, progress, System.currentTimeMillis());
        screen = SC_FIGHT;
        zoom = 1;
        zoomTarget = 1;
    }

    /** Called by the view when the fight has fully ended. */
    public void maybeFinishFight() {
        if (screen != SC_FIGHT || fight == null) return;
        if (fight.roundState == Fight.RS_MATCH_END && fight.stateTimer > 40) {
            finishMatch();
        }
    }

    private void finishMatch() {
        boolean victory = fight.matchWinner == 1;
        Opponents.Rival rival = Opponents.get(Math.min(progress.ladderIndex, Opponents.LADDER.length - 1));
        resultChampion = false;
        if (victory) {
            resultCredits = rival.reward;
            if (progress.ladderIndex == Opponents.LADDER.length - 1) {
                resultChampion = true;
                resultCredits += 2000;
            }
            progress.ladderIndex++;
            progress.wins++;
        } else {
            resultCredits = Math.max(40, rival.reward / 4);
            progress.losses++;
        }
        progress.credits += resultCredits;
        resultVictory = victory;
        screen = SC_RESULT;
        fight = null;
    }

    public boolean isChampion() {
        return progress.isChampion();
    }

    // -------------------------------------------------------------- drawing

    public void render(Canvas c) {
        c.save();
        // cover-fit virtual 1600x900
        float w = c.getWidth(), h = c.getHeight();
        float scale = Math.max(w / 1600f, h / 900f);
        c.scale(scale * zoom, scale * zoom,
                w / 2f, h / 2f);
        c.translate((w / scale - 1600) / 2f + shakeX, (h / scale - 900) / 2f + shakeY);

        switch (screen) {
            case SC_MENU:
                screens.beginFrame(time);
                screens.drawMenu(c, progress, menuBg);
                break;
            case SC_LADDER:
                screens.beginFrame(time);
                screens.drawLadder(c, progress, rivalPortraits);
                break;
            case SC_WORKSHOP:
                screens.beginFrame(time);
                screens.drawWorkshop(c, progress);
                break;
            case SC_RESULT:
                screens.beginFrame(time);
                Bitmap winnerArt = resultVictory ? playerPortrait
                        : rivalPortraits[Math.max(0, Math.min(rivalPortraits.length - 1, progress.ladderIndex))];
                screens.drawResult(c, resultVictory, Opponents.get(
                                Math.max(0, Math.min(Opponents.LADDER.length - 1, progress.ladderIndex - (resultVictory ? 1 : 0)))),
                        resultCredits, progress, resultChampion, winnerArt);
                break;
            case SC_CHAMPION:
                screens.beginFrame(time);
                drawChampion(c);
                break;
            case SC_FIGHT:
                drawFight(c);
                break;
        }

        c.restore();

        // flash overlay (screen space)
        if (flashAlpha > 0.01f) {
            Paint fp = new Paint();
            fp.setColor(Color.argb((int) (255 * Math.min(1, flashAlpha)), 255, 255, 255));
            c.drawRect(0, 0, c.getWidth(), c.getHeight(), fp);
        }
    }

    private void drawChampion(Canvas c) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, 0, 900,
                Color.rgb(30, 24, 8), Color.rgb(12, 10, 6), Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 1600, 900, p);
        p.setShader(null);
        p.setFakeBoldText(true);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(92);
        p.setShadowLayer(30, 0, 0, 0xB0FFD24A);
        p.setColor(0xFFFFE9A0);
        c.drawText("CHAMPION", 800, 320, p);
        p.setShadowLayer(0, 0, 0, 0);
        p.setTextSize(30);
        p.setColor(0xFFC8D4E8);
        c.drawText("OMEGA PRIME HAS FALLEN. THE CIRCUIT IS YOURS.", 800, 400, p);
        p.setTextSize(26);
        p.setColor(0xFF8A9AB6);
        c.drawText("TAP TO CONTINUE", 800, 820, p);
        p.setFakeBoldText(false);
        // tap anywhere returns to menu
        if (!screens.buttons.isEmpty()) {
            // champion screen handled via onTap fallback below
        }
    }

    private void drawFight(Canvas c) {
        arenaRenderer.draw(c, time, fight.roundState == Fight.RS_FIGHT);

        // far bot first: lower one drawn behind (stable: rival behind)
        Bot far = fight.rival.x <= fight.player.x ? fight.rival : fight.player;
        Bot near = far == fight.rival ? fight.player : fight.rival;
        botRenderer.draw(c, far, time);
        botRenderer.draw(c, near, time);

        // punch trail glow
        if (fight.player.isAttacking() && fight.player.strikeProgress() > 0.6f) {
            particles.trail(fight.player.fistX(), fight.player.fistY(), 26, 0x886BFFF2, 10);
        }
        if (fight.rival.isAttacking() && fight.rival.strikeProgress() > 0.6f) {
            particles.trail(fight.rival.fistX(), fight.rival.fistY(), 26, 0x88FF6B9B, 10);
        }
        // special charge aura
        for (Bot b : new Bot[]{fight.player, fight.rival}) {
            if (b.state == Bot.ST_CHARGE) {
                particles.glow(b.x, 560, b.accent, 90, 8);
            }
            if (b.state == Bot.ST_SPECIAL && b.strikeProgress() > 0.7f) {
                particles.glow(b.fistX(), b.fistY(), b.accent, 60, 6);
            }
            if (b.state == Bot.ST_DASH) {
                particles.trail(b.x, 600, 44, (b.accent & 0x00FFFFFF) | 0x40000000, 14);
            }
        }

        // match-winning celebration
        if (fight.roundState == Fight.RS_MATCH_END && fight.matchWinner == 1
                && fight.stateTimer % 14 == 0 && fight.stateTimer < 120) {
            particles.sparks(fight.player.x + (float) (Math.random() - 0.5) * 300,
                    350 + (float) Math.random() * 250, 0, 1.2f);
        }

        particles.draw(c, shakeX, shakeY);
        arenaRenderer.drawForeground(c, time);

        syncButtonStates();
        hud.draw(c, fight, time, fight.playerCombo(), 1f + 0.25f * (float) Math.max(0, Math.sin(comboScaleTick * 0.4)));

        drawAnnouncements(c);
        maybeFinishFight();
    }

    private void syncButtonStates() {
        Hud.BTN_SPEC.glow = fight.player.meter >= 100;
        Hud.BTN_SPEC.enabled = fight.player.canSpecial();
        Hud.BTN_LEFT.pressGlow = input != null && input.leftPressed();
        Hud.BTN_RIGHT.pressGlow = input != null && input.rightPressed();
        Hud.BTN_BLOCK.pressGlow = input != null && input.blockPressed();
        Hud.BTN_JAB.pressGlow = false;
        Hud.BTN_HOOK.pressGlow = false;
        Hud.BTN_UPPER.pressGlow = false;
    }

    private void drawAnnouncements(Canvas c) {
        for (Announce a : announces) {
            float f = a.life / (float) a.maxLife;
            float appear = Math.min(1, (a.maxLife - a.life) / 8f);
            float scale = 0.7f + 0.3f * appear + (1 - f) * 0.04f;
            int alpha = (int) (255 * Math.min(1, f * 3f) * appear);

            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setFakeBoldText(true);
            p.setTextAlign(Paint.Align.CENTER);
            int size = a.kind == 2 ? 150 : (a.kind == 3 ? 54 : 120);
            p.setTextSize(size);
            int col = a.kind == 2 ? 0xFFFF4040 : (a.kind == 3 ? 0xFFE8EEF8 : 0xFFFFD24A);
            p.setColor(col);
            p.setShadowLayer(30, 0, 0, 0x90000000);
            p.setAlpha(alpha);
            c.save();
            c.scale(scale, scale, 800, 450);
            c.drawText(a.text, 800, a.kind == 3 ? 430 : 470, p);
            c.restore();
        }
    }
}
