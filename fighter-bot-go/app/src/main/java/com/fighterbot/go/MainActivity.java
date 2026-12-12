package com.fighterbot.go;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;

/** Fullscreen landscape host for the game. */
public class MainActivity extends Activity {

    private GameView view;
    private Game game;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideSystemUi();
        game = new Game(this);
        view = new GameView(this, game);
        setContentView(view);
    }

    private void hideSystemUi() {
        View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUi();
        if (game != null) game.audio.resumeAll();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (game != null) {
            game.save(this);
            game.audio.pauseAll();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (game != null) {
            game.save(this);
            game.audio.release();
        }
    }
}
