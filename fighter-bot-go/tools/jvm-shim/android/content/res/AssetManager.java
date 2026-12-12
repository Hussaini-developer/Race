package android.content.res;

import java.io.InputStream;

public abstract class AssetManager {
    public abstract InputStream open(String name) throws java.io.IOException;
    public android.content.res.AssetFileDescriptor openFd(String name) throws java.io.IOException {
        throw new java.io.IOException("no fd on JVM");
    }
}
