package android.graphics;

import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;

public class RadialGradient extends Shader {
    private final float x, y, r;
    private final int c0, c1;

    public RadialGradient(float x, float y, float r, int c0, int c1, TileMode mode) {
        this.x = x; this.y = y; this.r = r;
        this.c0 = c0; this.c1 = c1;
    }

    RadialGradientPaint toAwt() {
        return new RadialGradientPaint(new Point2D.Float(x, y), Math.max(0.5f, r),
                new float[]{0f, 1f},
                new java.awt.Color[]{LinearGradient.awt(c0), LinearGradient.awt(c1)});
    }
}
