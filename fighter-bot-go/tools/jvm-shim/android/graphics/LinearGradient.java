package android.graphics;

import java.awt.LinearGradientPaint;
import java.awt.geom.Point2D;

public class LinearGradient extends Shader {
    private final float x0, y0, x1, y1;
    private final int c0, c1;

    public LinearGradient(float x0, float y0, float x1, float y1, int c0, int c1, TileMode mode) {
        this.x0 = x0; this.y0 = y0; this.x1 = x1; this.y1 = y1;
        this.c0 = c0; this.c1 = c1;
    }

    LinearGradientPaint toAwt() {
        return new LinearGradientPaint(new Point2D.Float(x0, y0), new Point2D.Float(x1, y1),
                new float[]{0f, 1f},
                new java.awt.Color[]{awt(c0), awt(c1)});
    }

    static java.awt.Color awt(int c) {
        return new java.awt.Color((c >> 16) & 255, (c >> 8) & 255, c & 255, (c >>> 24) & 255);
    }
}
