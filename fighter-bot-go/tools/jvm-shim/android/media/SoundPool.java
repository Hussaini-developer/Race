package android.media;

import android.content.res.AssetFileDescriptor;

public class SoundPool {
    public static class Builder {
        public Builder setMaxStreams(int n) { return this; }
        public Builder setAudioAttributes(AudioAttributes a) { return this; }
        public SoundPool build() { return new SoundPool(); }
    }
    public int load(AssetFileDescriptor fd, int priority) { return 1; }
    public void play(int id, float lv, float rv, int p, int loop, float rate) {}
    public void release() {}
}
