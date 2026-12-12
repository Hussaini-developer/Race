package com.fighterbot.go;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.VibrationEffect;
import android.os.Vibrator;

import java.util.HashMap;
import java.util.Map;

/** Sound effects via SoundPool, crowd ambience via MediaPlayer, haptics. */
public class Audio {

    private final SoundPool pool;
    private final Map<String, Integer> sounds = new HashMap<>();
    private MediaPlayer crowd;
    private final Vibrator vibrator;
    private boolean muted = false;
    private int crowdVol = 0;

    public Audio(Context ctx) {
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attrs).build();
        String[] names = {"jab", "heavy", "block", "whoosh", "bell", "ko", "charge",
                "special", "ui", "win", "lose", "hit_high", "crowd"};
        for (String n : names) {
            try {
                AssetFileDescriptor fd = ctx.getAssets().openFd("sounds/" + n + ".wav");
                int id = pool.load(fd, 1);
                sounds.put(n, id);
                fd.close();
            } catch (Exception ignored) {
            }
        }
        Vibrator v = null;
        try {
            v = (Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE);
        } catch (Exception ignored) {
        }
        vibrator = v;
    }

    public void play(String id) {
        play(id, 1f);
    }

    public void play(String id, float vol) {
        if (muted) return;
        Integer sid = sounds.get(id);
        if (sid != null) {
            pool.play(sid, vol, vol, 1, 0, 1f);
        }
    }

    public void crowdLoop(Context ctx) {
        if (crowd != null) return;
        try {
            AssetFileDescriptor fd = ctx.getAssets().openFd("sounds/crowd.wav");
            crowd = new MediaPlayer();
            crowd.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
            fd.close();
            crowd.setLooping(true);
            crowd.setVolume(0.5f, 0.5f);
            crowd.prepare();
            crowd.start();
        } catch (Exception ignored) {
        }
    }

    public void setCrowdVolume(float v) {
        crowdVol = (int) (v * 100);
        if (crowd != null) crowd.setVolume(v, v);
    }

    public void pauseAll() {
        if (crowd != null) crowd.pause();
    }

    public void resumeAll() {
        if (crowd != null) crowd.start();
    }

    public void release() {
        pool.release();
        if (crowd != null) crowd.release();
    }

    public void vibrate(int ms) {
        if (vibrator == null || muted) return;
        try {
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(ms);
            }
        } catch (Exception ignored) {
        }
    }
}
