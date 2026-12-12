package com.fighterbot.go;

import android.view.MotionEvent;

/**
 * Touch handling: converts raw pointers into held buttons (move/guard) and
 * one-shot actions (punches, special), plus menu taps. Works with multitouch.
 */
public class Input {

    public interface TapSink {
        void onTap(float x, float y);
    }

    private final TapSink tapSink;

    // virtual-space pointer state per held control
    private int ptrLeft = -1, ptrRight = -1, ptrBlock = -1;
    private long lastLeftTap, lastRightTap;

    public int moveDir;
    public boolean blockHeld;

    public Input(TapSink sink) {
        this.tapSink = sink;
    }

    private static float toVx(float raw, float scale, float offX) {
        return (raw - offX) / scale;
    }

    private static float toVy(float raw, float scale, float offY) {
        return (raw - offY) / scale;
    }

    public boolean onTouch(MotionEvent e, float scale, float offX, float offY) {
        int action = e.getActionMasked();
        int idx = e.getActionIndex();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                float x = toVx(e.getX(idx), scale, offX);
                float y = toVy(e.getY(idx), scale, offY);
                int id = e.getPointerId(idx);
                assign(id, x, y);
                break;
            }
            case MotionEvent.ACTION_MOVE: {
                for (int p = 0; p < e.getPointerCount(); p++) {
                    int id = e.getPointerId(p);
                    if (id == ptrLeft || id == ptrRight || id == ptrBlock) {
                        float x = toVx(e.getX(p), scale, offX);
                        float y = toVy(e.getY(p), scale, offY);
                        revalidate(id, x, y);
                    }
                }
                break;
            }
            case MotionEvent.ACTION_POINTER_UP: {
                int id = e.getPointerId(idx);
                release(id);
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                ptrLeft = ptrRight = ptrBlock = -1;
                blockHeld = false;
                moveDir = 0;
                break;
            }
        }
        recompute();
        return true;
    }

    private void assign(int id, float x, float y) {
        if (inBtn(x, y, Hud.BTN_LEFT)) {
            ptrLeft = id;
            long now = System.currentTimeMillis();
            if (now - lastLeftTap < 260) fire(5);   // double-tap = dash back
            lastLeftTap = now;
        } else if (inBtn(x, y, Hud.BTN_RIGHT)) {
            ptrRight = id;
            long now = System.currentTimeMillis();
            if (now - lastRightTap < 260) fire(6);  // double-tap = dash in
            lastRightTap = now;
        } else if (inBtn(x, y, Hud.BTN_BLOCK)) {
            ptrBlock = id;
        } else if (inBtn(x, y, Hud.BTN_JAB)) {
            tapSink.onTap(x, y);
            fire(1);
        } else if (inBtn(x, y, Hud.BTN_HOOK)) {
            tapSink.onTap(x, y);
            fire(2);
        } else if (inBtn(x, y, Hud.BTN_UPPER)) {
            tapSink.onTap(x, y);
            fire(3);
        } else if (inBtn(x, y, Hud.BTN_SPEC)) {
            tapSink.onTap(x, y);
            fire(4);
        } else {
            // taps on menus / announcements pass through
            tapSink.onTap(x, y);
        }
    }

    private void fire(int action) {
        if (tapSink instanceof FightActions) {
            ((FightActions) tapSink).onAction(action);
        }
    }

    public interface FightActions extends TapSink {
        void onAction(int action);
    }

    private void revalidate(int id, float x, float y) {
        // keep holding only while pointer stays near its button (generous)
        if (id == ptrLeft && !inBtn(x, y, Hud.BTN_LEFT, 60)) ptrLeft = -1;
        if (id == ptrRight && !inBtn(x, y, Hud.BTN_RIGHT, 60)) ptrRight = -1;
        if (id == ptrBlock && !inBtn(x, y, Hud.BTN_BLOCK, 60)) ptrBlock = -1;
    }

    private void release(int id) {
        if (id == ptrLeft) ptrLeft = -1;
        if (id == ptrRight) ptrRight = -1;
        if (id == ptrBlock) ptrBlock = -1;
    }

    public boolean leftPressed() { return ptrLeft != -1; }
    public boolean rightPressed() { return ptrRight != -1; }
    public boolean blockPressed() { return ptrBlock != -1; }

    private void recompute() {
        boolean l = ptrLeft != -1, r = ptrRight != -1;
        if (l && !r) moveDir = -1;
        else if (r && !l) moveDir = 1;
        else moveDir = 0;
        blockHeld = ptrBlock != -1;
    }

    private static boolean inBtn(float x, float y, Hud.Button b) {
        return inBtn(x, y, b, 0);
    }

    private static boolean inBtn(float x, float y, Hud.Button b, float pad) {
        float dx = x - b.x, dy = y - b.y;
        float r = b.r + pad;
        return dx * dx + dy * dy <= r * r;
    }
}
