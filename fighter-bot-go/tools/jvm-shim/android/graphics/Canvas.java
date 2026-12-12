package android.graphics;

import java.awt.BasicStroke;
import java.awt.Composite;
import java.awt.CompositeContext;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;

/** JVM shim of android.graphics.Canvas over Java2D. */
public class Canvas {

    public interface Xfer {   // marker
    }

    private final BufferedImage img;
    private final Graphics2D g;
    private final Deque<AffineTransform> stack = new ArrayDeque<>();
    private final Font baseFont = new Font(Font.SANS_SERIF, Font.PLAIN, 12);

    public Canvas(BufferedImage img) {
        this.img = img;
        this.g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    public int getWidth() {
        return img.getWidth();
    }

    public int getHeight() {
        return img.getHeight();
    }

    public BufferedImage getImage() {
        return img;
    }

    public void save() {
        stack.push(g.getTransform());
    }

    public void restore() {
        if (!stack.isEmpty()) {
            g.setTransform(stack.pop());
        }
    }

    public void translate(float x, float y) {
        g.translate(x, y);
    }

    public void scale(float sx, float sy) {
        g.scale(sx, sy);
    }

    public void scale(float sx, float sy, float px, float py) {
        g.translate(px, py);
        g.scale(sx, sy);
        g.translate(-px, -py);
    }

    public void rotate(float degrees) {
        g.rotate(Math.toRadians(degrees));
    }

    public void rotate(float degrees, float px, float py) {
        g.translate(px, py);
        g.rotate(Math.toRadians(degrees));
        g.translate(-px, -py);
    }

    private java.awt.Color awtColor(Paint p, int overrideAlpha) {
        int c = p.getColor();
        int a = (c >>> 24) & 255;
        a = Math.min(255, a * overrideAlpha / 255);
        return new java.awt.Color((c >> 16) & 255, (c >> 8) & 255, c & 255, a);
    }

    private Composite compositeFor(Paint p) {
        if (p.getXfermode() instanceof PorterDuffXfermode) {
            return new AddComposite(Math.min(1f, p.getAlpha() / 255f));
        }
        return null;
    }

    private void apply(Paint p) {
        if (p.getShader() instanceof LinearGradient) {
            LinearGradient lg = (LinearGradient) p.getShader();
            g.setPaint(lg.toAwt());
        } else if (p.getShader() instanceof RadialGradient) {
            RadialGradient rg = (RadialGradient) p.getShader();
            g.setPaint(rg.toAwt());
        } else {
            g.setPaint(null);
        }
        Composite comp = compositeFor(p);
        g.setComposite(comp != null ? comp : java.awt.AlphaComposite.SrcOver);
    }

    private BasicStroke strokeOf(Paint p) {
        float w = Math.max(0.5f, p.getStrokeWidthInternal());
        int cap = p.getCapInternal() == Paint.Cap.ROUND ? BasicStroke.CAP_ROUND
                : p.getCapInternal() == Paint.Cap.SQUARE ? BasicStroke.CAP_SQUARE : BasicStroke.CAP_BUTT;
        return new BasicStroke(w, cap, BasicStroke.JOIN_ROUND);
    }

    private Shape pathShape(Path path) {
        Path2D.Float p2 = path.awt();
        try {
            return (Shape) p2.clone();
        } catch (Exception e) {
            return p2;
        }
    }

    private void withShadow(Paint p, Runnable draw) {
        if (p.hasShadow()) {
            int sc = p.getShadowColor();
            java.awt.Color shadow = new java.awt.Color((sc >> 16) & 255, (sc >> 8) & 255, sc & 255,
                    Math.min(180, (sc >>> 24) & 255));
            int r = Math.max(2, (int) p.getShadowR() / 3);
            Composite old = g.getComposite();
            g.setComposite(java.awt.AlphaComposite.SrcOver);
            java.awt.Paint oldPaint = g.getPaint();
            g.setPaint(shadow);
            for (int ring = 1; ring <= 3; ring++) {
                int off = ring * r / 3;
                for (int a = 0; a < 12; a++) {
                    double ang = a * Math.PI / 6;
                    g.translate(Math.cos(ang) * off + p.getShadowDx(), Math.sin(ang) * off + p.getShadowDy());
                    draw.run();
                    g.translate(-(Math.cos(ang) * off + p.getShadowDx()), -(Math.sin(ang) * off + p.getShadowDy()));
                }
            }
            g.setPaint(oldPaint);
            g.setComposite(old);
        }
        draw.run();
    }

    public void drawColor(int color) {
        Composite old = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.SrcOver);
        g.setColor(new java.awt.Color(color, true));
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        g.setComposite(old);
    }

    public void drawRect(float l, float t, float r, float b, Paint p) {
        apply(p);
        if (p.getStyle() == Paint.Style.STROKE) {
            g.setStroke(strokeOf(p));
            g.draw(new Rectangle2D.Float(l, t, r - l, b - t));
        } else {
            if (p.getShader() == null) g.setColor(awtColor(p, 255));
            g.fill(new Rectangle2D.Float(l, t, r - l, b - t));
        }
    }

    public void drawRect(RectF r, Paint p) {
        drawRect(r.left, r.top, r.right, r.bottom, p);
    }

    public void drawRoundRect(RectF rf, float rx, float ry, Paint p) {
        apply(p);
        Shape s = new Rectangle2D.Float(rf.left, rf.top, rf.right - rf.left, rf.bottom - rf.top);
        if (p.getStyle() == Paint.Style.STROKE) {
            g.setStroke(strokeOf(p));
            g.draw(round(s, rf, rx));
        } else {
            if (p.getShader() == null) g.setColor(awtColor(p, 255));
            g.fill(round(s, rf, rx));
        }
    }

    private Shape round(Shape fallback, RectF rf, float rx) {
        Path2D.Float p = new Path2D.Float();
        double w = rf.right - rf.left, h = rf.bottom - rf.top;
        double r = Math.min(rx, Math.min(w, h) / 2);
        p.moveTo(rf.left + r, rf.top);
        p.lineTo(rf.right - r, rf.top);
        p.quadTo(rf.right, rf.top, rf.right, rf.top + r);
        p.lineTo(rf.right, rf.bottom - r);
        p.quadTo(rf.right, rf.bottom, rf.right - r, rf.bottom);
        p.lineTo(rf.left + r, rf.bottom);
        p.quadTo(rf.left, rf.bottom, rf.left, rf.bottom - r);
        p.lineTo(rf.left, rf.top + r);
        p.quadTo(rf.left, rf.top, rf.left + r, rf.top);
        p.closePath();
        return p;
    }

    public void drawCircle(float x, float y, float r, Paint p) {
        apply(p);
        Shape s = new Ellipse2D.Float(x - r, y - r, r * 2, r * 2);
        if (p.getStyle() == Paint.Style.STROKE) {
            g.setStroke(strokeOf(p));
            g.draw(s);
        } else {
            if (p.getShader() == null) g.setColor(awtColor(p, 255));
            g.fill(s);
        }
    }

    public void drawOval(RectF rf, Paint p) {
        apply(p);
        Shape s = new Ellipse2D.Float(rf.left, rf.top, rf.right - rf.left, rf.bottom - rf.top);
        if (p.getStyle() == Paint.Style.STROKE) {
            g.setStroke(strokeOf(p));
            g.draw(s);
        } else {
            if (p.getShader() == null) g.setColor(awtColor(p, 255));
            g.fill(s);
        }
    }

    public void drawArc(RectF rf, float start, float sweep, boolean useCenter, Paint p) {
        apply(p);
        Arc2D.Float a = new Arc2D.Float(rf.left, rf.top, rf.right - rf.left, rf.bottom - rf.top,
                -start, -sweep, useCenter ? Arc2D.PIE : Arc2D.OPEN);
        if (p.getShader() == null) g.setColor(awtColor(p, 255));
        g.fill(a);
    }

    public void drawLine(float x0, float y0, float x1, float y1, Paint p) {
        apply(p);
        g.setStroke(strokeOf(p));
        if (p.getShader() == null) {
            g.setColor(awtColor(p, 255));
        }
        g.draw(new Line2D.Float(x0, y0, x1, y1));
    }

    public void drawPath(Path path, Paint p) {
        apply(p);
        Shape s = pathShape(path);
        if (p.getStyle() == Paint.Style.STROKE) {
            g.setStroke(strokeOf(p));
            g.draw(s);
        } else {
            if (p.getShader() == null) g.setColor(awtColor(p, 255));
            g.fill(s);
        }
    }

    public void drawText(String text, float x, float y, Paint p) {
        apply(p);
        int style = p.isFakeBold() ? Font.BOLD : Font.PLAIN;
        Font f = baseFont.deriveFont(style, p.getTextSize());
        Font old = g.getFont();
        g.setFont(f);
        int w = g.getFontMetrics().stringWidth(text);
        final float tx;
        if (p.getTextAlign() == Paint.Align.CENTER) tx = x - w / 2f;
        else if (p.getTextAlign() == Paint.Align.RIGHT) tx = x - w;
        else tx = x;
        withShadow(p, () -> {
            if (p.getShader() == null) {
                g.setColor(awtColor(p, 255));
            }
            g.drawString(text, tx, y);
        });
        g.setFont(old);
    }

    public void drawBitmap(Bitmap b, float x, float y, Paint p) {
        Composite old = g.getComposite();
        if (p != null) {
            apply(p);
        }
        g.drawImage(b.awt(), (int) x, (int) y, null);
        g.setComposite(old);
    }

    public void drawBitmap(Bitmap b, Rect src, RectF dst, Paint p) {
        float sx = src != null ? src.left : 0, sy = src != null ? src.top : 0;
        float sw = src != null ? src.right - src.left : b.getWidth();
        float sh = src != null ? src.bottom - src.top : b.getHeight();
        float dx = dst.left, dy = dst.top, dw = dst.right - dst.left, dh = dst.bottom - dst.top;
        Composite old = g.getComposite();
        if (p != null) {
            apply(p);
        }
        g.drawImage(b.awt(), (int) dx, (int) dy, (int) (dx + dw), (int) (dy + dh),
                (int) sx, (int) sy, (int) (sx + sw), (int) (sy + sh), null);
        g.setComposite(old);
    }

    /** Additive blending composite (approximates PorterDuff.ADD). */
    static class AddComposite implements Composite {
        private final float alpha;

        AddComposite(float alpha) {
            this.alpha = alpha;
        }

        @Override
        public java.awt.CompositeContext createContext(java.awt.image.ColorModel src, java.awt.image.ColorModel dst, java.awt.RenderingHints h) {
            return new java.awt.CompositeContext() {
                @Override
                public void compose(java.awt.image.Raster src, java.awt.image.Raster dstIn, java.awt.image.WritableRaster dstOut) {
                    int w = Math.min(Math.min(src.getWidth(), dstIn.getWidth()), dstOut.getWidth());
                    int h = Math.min(Math.min(src.getHeight(), dstIn.getHeight()), dstOut.getHeight());
                    int[] s = null, d = null;
                    for (int y = 0; y < h; y++) {
                        for (int x = 0; x < w; x++) {
                            s = src.getPixel(x, y, s);
                            d = dstIn.getPixel(x, y, d);
                            int saRaw = s.length > 3 ? s[3] : 255;
                            int daRaw = d.length > 3 ? d[3] : 255;
                            float sa = (saRaw / 255f) * alpha;
                            int r = Math.min(255, (int) (d[0] + s[0] * sa));
                            int gg = Math.min(255, (int) (d[1] + s[1] * sa));
                            int b = Math.min(255, (int) (d[2] + s[2] * sa));
                            dstOut.setPixel(x, y, d.length > 3 ? new int[]{r, gg, b, daRaw} : new int[]{r, gg, b});
                        }
                    }
                }

                public void dispose() {
                }
            };
        }
    }
}
