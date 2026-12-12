package com.fighterbot.go;

import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

/** SurfaceView host with a fixed-timestep game loop on a background thread. */
public class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    private static final int VIRTUAL_W = 1600, VIRTUAL_H = 900;

    private final Game game;
    private final Input input;
    private Thread thread;
    private volatile boolean running;

    private float scale = 1, offX = 0, offY = 0;
    private long lastNanos;

    public GameView(Context context, Game game) {
        super(context);
        this.game = game;
        getHolder().addCallback(this);
        setFocusable(true);
        input = new Input(game);
        game.attachInput(input);
    }

    private void computeTransform() {
        int w = getWidth(), h = getHeight();
        scale = Math.max(w / (float) VIRTUAL_W, h / (float) VIRTUAL_H);
        offX = (w - VIRTUAL_W * scale) / 2f;
        offY = (h - VIRTUAL_H * scale) / 2f;
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        running = true;
        lastNanos = System.nanoTime();
        thread = new Thread(this, "GameLoop");
        thread.start();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        computeTransform();
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        running = false;
        try {
            if (thread != null) thread.join();
        } catch (InterruptedException ignored) {
        }
    }

    @Override
    public void run() {
        final long FRAME_NANOS = 1_000_000_000L / 60L;
        while (running) {
            long now = System.nanoTime();
            long elapsed = now - lastNanos;
            if (elapsed > 5 * FRAME_NANOS) elapsed = 5 * FRAME_NANOS;
            int steps = 0;
            while (elapsed >= FRAME_NANOS && steps < 5) {
                game.update(1f / 60f);
                elapsed -= FRAME_NANOS;
                steps++;
            }
            if (steps > 0) lastNanos = now - elapsed;

            SurfaceHolder holder = getHolder();
            Canvas c = null;
            try {
                c = holder.lockCanvas();
                if (c != null) {
                    game.render(c);
                }
            } finally {
                if (c != null) {
                    try {
                        holder.unlockCanvasAndPost(c);
                    } catch (IllegalStateException ignored) {
                    }
                }
            }

            long spent = System.nanoTime() - now;
            long sleep = FRAME_NANOS - spent;
            if (sleep > 0) {
                try {
                    Thread.sleep(sleep / 1_000_000L, (int) (sleep % 1_000_000L));
                } catch (InterruptedException ignored) {
                }
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        computeTransformIfNeeded();
        return input.onTouch(e, scale, offX, offY);
    }

    private boolean transformDirty = true;

    private void computeTransformIfNeeded() {
        if (transformDirty || scale == 1) {
            computeTransform();
            transformDirty = false;
        }
    }
}
