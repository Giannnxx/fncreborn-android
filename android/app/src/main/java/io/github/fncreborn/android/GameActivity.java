package io.github.fncreborn.android;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.system.ErrnoException;
import android.system.Os;
import android.util.Log;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.libsdl.app.SDLActivity;

import java.io.File;

/** Runs the game: SDL's activity with this port's native libraries. */
public class GameActivity extends SDLActivity {
    private static final long FPS_INTERVAL_MS = 500;

    /** Frames the game has presented so far, or -1 before its renderer is up (libmain.so). */
    private static native long nativeSwapCount();

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView fpsView;
    private long fpsLastCount = -1;
    private long fpsLastTime;

    static boolean showFps(Context context) {
        return context.getSharedPreferences("ui", Context.MODE_PRIVATE).getBoolean("show_fps", false);
    }

    static void setShowFps(Context context, boolean show) {
        context.getSharedPreferences("ui", Context.MODE_PRIVATE).edit()
                .putBoolean("show_fps", show).apply();
    }

    /** SDL's Android audio driver: "" for SDL's choice (AAudio) or "openslES". */
    static String audioDriver(Context context) {
        return context.getSharedPreferences("ui", Context.MODE_PRIVATE).getString("audio_driver", "");
    }

    static void setAudioDriver(Context context, String driver) {
        context.getSharedPreferences("ui", Context.MODE_PRIVATE).edit()
                .putString("audio_driver", driver).apply();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // The native side reads FNC_HOME to find the game files, saves and
        // settings; it has to be set before SDL starts the game's thread.
        try {
            Os.setenv("FNC_HOME", Storage.home(this).getAbsolutePath(), true);
            Os.setenv("FNC_GAME", Storage.gameFolder(this).getAbsolutePath(), true);
            // A custom Vulkan driver installed from the launcher: the runtime
            // hands these to libadrenotools when it opens Vulkan.
            File driver = GpuDriver.library(this);
            if (driver != null) {
                Os.setenv("REX_VULKAN_DRIVER_DIR", driver.getParent() + "/", true);
                Os.setenv("REX_VULKAN_DRIVER_NAME", driver.getName(), true);
                Os.setenv("REX_VULKAN_DRIVER_HOOK_DIR",
                        getApplicationInfo().nativeLibraryDir + "/", true);
                Os.setenv("REX_VULKAN_DRIVER_TMP_DIR", getCodeCacheDir().getAbsolutePath() + "/",
                        true);
            }
            // SDL reads its audio driver from the environment when the game
            // opens audio. Unset, it picks AAudio.
            String audio = audioDriver(this);
            if (audio.isEmpty()) {
                Os.unsetenv("SDL_AUDIO_DRIVER");
            } else {
                Os.setenv("SDL_AUDIO_DRIVER", audio, true);
            }
            String turnip = GpuDriver.turnipMode(this);
            if (!turnip.isEmpty()) {
                Os.setenv("TU_DEBUG", turnip, true);
            }
        } catch (ErrnoException e) {
            Log.e("FNCReborn", "Could not pass settings to the game", e);
        }
        super.onCreate(savedInstanceState);
        if (showFps(this)) {
            addFpsView();
        }
    }

    // A view of the app's window above the game's surface: the system puts it
    // on screen, the game's renderer never sees it.
    private void addFpsView() {
        fpsView = new TextView(this);
        fpsView.setTextColor(Color.WHITE);
        fpsView.setShadowLayer(4, 1, 1, Color.BLACK);
        fpsView.setTextSize(18);
        int pad = (int) (8 * getResources().getDisplayMetrics().density);
        fpsView.setPadding(pad, pad / 2, pad, pad / 2);
        addContentView(fpsView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START));
        handler.postDelayed(this::updateFps, FPS_INTERVAL_MS);
    }

    private void updateFps() {
        if (fpsView == null) {
            return;
        }
        long count;
        try {
            count = nativeSwapCount();
        } catch (UnsatisfiedLinkError e) {
            // The game library is not loaded (yet): try again later.
            count = -1;
        }
        long now = SystemClock.elapsedRealtime();
        if (count >= 0 && fpsLastCount >= 0 && now > fpsLastTime) {
            fpsView.setText(String.valueOf(Math.round((count - fpsLastCount) * 1000.0
                    / (now - fpsLastTime))));
        }
        fpsLastCount = count;
        fpsLastTime = now;
        handler.postDelayed(this::updateFps, FPS_INTERVAL_MS);
    }

    @Override
    protected void onDestroy() {
        fpsView = null;
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    protected String[] getLibraries() {
        // SDL is linked into the runtime library, which therefore also carries
        // the JNI entry points SDL's Java classes call.
        return new String[] {"c++_shared", "rexruntime", "main"};
    }
}
