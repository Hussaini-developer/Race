package android.content;

import android.content.res.AssetManager;

public abstract class Context {
    public static final int MODE_PRIVATE = 0;
    public static final String VIBRATOR_SERVICE = "vibrator";
    public abstract SharedPreferences getSharedPreferences(String name, int mode);
    public abstract AssetManager getAssets();
    public Object getSystemService(String name) { return null; }
}
