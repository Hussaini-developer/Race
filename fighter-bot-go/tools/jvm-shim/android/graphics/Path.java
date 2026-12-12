package android.graphics;

import java.awt.geom.Path2D;

public class Path {
    private final Path2D.Float p = new Path2D.Float();
    public void reset() { p.reset(); }
    public void moveTo(float x, float y) { p.moveTo(x, y); }
    public void lineTo(float x, float y) { p.lineTo(x, y); }
    public void quadTo(float x1, float y1, float x2, float y2) { p.quadTo(x1, y1, x2, y2); }
    public void close() { p.closePath(); }
    Path2D.Float awt() { return p; }
}
