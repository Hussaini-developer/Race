package android.graphics;

import java.io.InputStream;
import javax.imageio.ImageIO;

public class BitmapFactory {
    public static Bitmap decodeStream(InputStream in) {
        try {
            java.awt.image.BufferedImage img = ImageIO.read(in);
            if (img == null) return null;
            return new Bitmap(img);
        } catch (Exception e) {
            throw new RuntimeException("decode failed", e);
        }
    }
}
