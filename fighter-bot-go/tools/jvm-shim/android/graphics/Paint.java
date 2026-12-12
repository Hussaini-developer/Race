package android.graphics;

/** JVM shim of android.graphics.Paint over Java2D. */
public class Paint {
    public static final int ANTI_ALIAS_FLAG = 1;


    public enum Style { FILL, STROKE, FILL_AND_STROKE }

    public enum Cap { BUTT, ROUND, SQUARE }

    public enum Align { LEFT, CENTER, RIGHT }

    private int color = 0xFF000000;
    private Style style = Style.FILL;
    private float strokeWidth = 1f;
    private Cap cap = Cap.BUTT;
    private float textSize = 12f;
    private Align align = Align.LEFT;
    private boolean fakeBold;
    private Shader shader;
    private Xfermode xfermode;
    private float shadowR, shadowDx, shadowDy;
    private int shadowColor;
    private boolean hasShadow;
    public boolean antiAlias = true;

    public Paint() {
    }

    public Paint(int flags) {
    }

    public void reset() {
        color = 0xFF000000;
        style = Style.FILL;
        strokeWidth = 1f;
        fakeBold = false;
        shader = null;
        xfermode = null;
        hasShadow = false;
        align = Align.LEFT;
    }

    public void setColor(int c) {
        color = c;
    }

    public int getColor() {
        return color;
    }

    public void setAlpha(int a) {
        color = (color & 0x00FFFFFF) | ((a & 255) << 24);
    }

    public int getAlpha() {
        return color >>> 24;
    }

    public void setStyle(Style s) {
        style = s;
    }

    public Style getStyle() {
        return style;
    }

    public void setStrokeWidth(float w) {
        strokeWidth = w;
    }

    public void setStrokeCap(Cap c) {
        cap = c;
    }

    public void setTextSize(float s) {
        textSize = s;
    }

    public float getTextSize() {
        return textSize;
    }

    public void setTextAlign(Align a) {
        align = a;
    }

    public Align getTextAlign() {
        return align;
    }

    public void setFakeBoldText(boolean b) {
        fakeBold = b;
    }

    public boolean isFakeBold() {
        return fakeBold;
    }

    public void setShader(Shader s) {
        shader = s;
    }

    public Shader getShader() {
        return shader;
    }

    public void setXfermode(Xfermode m) {
        xfermode = m;
    }

    public Xfermode getXfermode() {
        return xfermode;
    }

    public void setShadowLayer(float r, float dx, float dy, int c) {
        hasShadow = r > 0;
        shadowR = r;
        shadowDx = dx;
        shadowDy = dy;
        shadowColor = c;
    }

    public boolean hasShadow() {
        return hasShadow;
    }

    public float getShadowR() { return shadowR; }
    public float getShadowDx() { return shadowDx; }
    public float getShadowDy() { return shadowDy; }
    public int getShadowColor() { return shadowColor; }

    float getStrokeWidthInternal() { return strokeWidth; }

    Cap getCapInternal() { return cap; }
}
