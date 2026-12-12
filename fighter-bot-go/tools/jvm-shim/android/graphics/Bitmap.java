package android.graphics;

import java.awt.image.BufferedImage;

public class Bitmap {
    private final BufferedImage img;
    Bitmap(BufferedImage img) { this.img = img; }
    public int getWidth() { return img.getWidth(); }
    public int getHeight() { return img.getHeight(); }
    BufferedImage awt() { return img; }
}
