package com.bradon.supermario;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

/**
 * The single activity hosting the game surface.
 *
 * <p>The activity is locked to landscape by the manifest, runs full screen and forwards
 * the lifecycle to {@link GameView} so the render thread stops when the game is not
 * visible.</p>
 */
public class MainActivity extends Activity {

    private GameView gameView;
    private Audio audio;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        // Setting the layout policy up front is safe here; the decor view is created by
        // this call and only attached to the window later, in onPostResume().
        requestLayoutNoLimits();

        // Synthesise the sounds off the UI thread; the game plays fine while it renders.
        audio = new Audio();
        Thread prep = new Thread(audio::prepare, "audio-prepare");
        prep.setDaemon(true);
        prep.start();

        gameView = new GameView(this, audio);
        setContentView(gameView);
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        // The decor view is attached to the window by now, so the insets controller exists.
        applyFullScreen();
        if (gameView != null) {
            gameView.resumeGame();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            // Re-apply: the system may have revealed the bars while we were unfocused.
            applyFullScreen();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (gameView != null) {
            gameView.pauseGame();
        }
    }

    /** Lets the surface extend under the cutout and system bars instead of being inset. */
    private void requestLayoutNoLimits() {
        Window window = getWindow();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.getAttributes().layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
    }

    /**
     * Hides the system bars.
     *
     * <p>Guarded against a null insets controller: {@code getInsetsController()} returns null
     * until the decor view is attached to a window, which is what made an earlier version of
     * this activity crash in {@code onCreate()}.</p>
     */
    @SuppressWarnings("deprecation")
    private void applyFullScreen() {
        Window window = getWindow();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.systemBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                return;
            }
        }
        // Legacy path, and also the fallback when the controller is not available yet.
        window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (audio != null) {
            audio.release();
        }
    }

    /**
     * BACK pauses an in-progress game instead of dropping straight to the launcher, so a
     * mistimed press does not end the run. Pressing BACK again while paused leaves the game.
     */
    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (gameView != null && gameView.handleBackPressed()) {
            return;
        }
        super.onBackPressed();
    }
}
