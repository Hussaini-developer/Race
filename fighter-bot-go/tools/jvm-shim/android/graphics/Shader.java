package android.graphics;

public abstract class Shader {
    public static class TileMode {
        public static final TileMode CLAMP = new TileMode();
        public static final TileMode REPEAT = new TileMode();
        private TileMode() {}
    }
}
