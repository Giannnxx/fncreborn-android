package io.github.fncreborn.android;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.FileChannel;

/**
 * First screen: lets the user grant file access, install the game from their
 * own disc image and start it. Plain buttons, so a controller's D-pad and A
 * button work as well as touch.
 */
public class LauncherActivity extends Activity {
    private static final int REQUEST_PICK_ISO = 1;
    private static final int REQUEST_PICK_DRIVER = 2;
    // The values the game accepts (see FNCReborn.toml).
    private static final int[] FRAME_RATES = {30, 40, 50, 60, 120};
    private static final int[] SCALES = {1, 2};
    // How many frames the game may prepare ahead of the GPU. The first entry is
    // what the game uses when the setting is absent.
    private static final int[] QUEUED_FRAMES = {2, 1, 3};
    // Seconds of game audio to save as audio_dump.wav, for reports of bad sound.
    private static final int[] AUDIO_DUMP_SECONDS = {0, 30};
    // Audio device buffer in sample frames at 48 kHz; the first is the default.
    private static final int[] AUDIO_BUFFERS = {2048, 4096, 1024};
    // How the picture is scaled to the screen: present_effect and its label.
    private static final String[][] UPSCALERS = {
        {"fsr", "FSR 1 (sharp)"}, {"cas", "CAS (sharpening)"}, {"bilinear", "bilinear (soft)"},
    };

    private static final String[] READBACK_LABELS = {
        "fast (default)", "careful (slower)", "full (slowest)",
        "off (test: clothing and skin may break)",
    };
    // Mesa Turnip only: TU_DEBUG value and label. Turnip normally decides per
    // render pass whether to render in tiles or straight to memory.
    private static final String[][] TURNIP_MODES = {
        {"", "automatic"}, {"sysmem", "direct (sysmem)"}, {"gmem", "tiled (gmem)"},
    };

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView status;
    private Button accessButton;
    private Button installButton;
    private Button startButton;
    private Button cancelButton;
    private Button driverButton;
    private Button systemDriverButton;
    private Button frameRateButton;
    private Button resolutionButton;
    private Button queuedFramesButton;
    private Button upscalerButton;
    private Button readbackButton;
    private Button profileButton;
    private Button fpsButton;
    private Button audioDumpButton;
    private Button audioBufferButton;
    private Button audioDriverButton;
    private Button turnipButton;
    private ProgressBar progress;
    private IsoInstaller installer;
    private String message = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        column.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("FNC Reborn");
        title.setTextSize(28);
        column.addView(title);

        status = new TextView(this);
        status.setTextSize(16);
        status.setPadding(0, pad / 2, 0, pad / 2);
        column.addView(status);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(1000);
        column.addView(progress, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        accessButton = addButton(column, "Allow file access", v -> requestAllFilesAccess());
        installButton = addButton(column, "Select disc image (.iso)", v -> pickFile(REQUEST_PICK_ISO));
        cancelButton = addButton(column, "Cancel", v -> {
            if (installer != null) {
                installer.cancel.set(true);
            }
        });
        startButton = addButton(column, "Start game", v -> startGame());
        // Settings are buttons that step through their values, so a controller
        // can change them with A alone.
        frameRateButton = addButton(column, "", v -> cycle(GameSettings.FRAME_RATE, FRAME_RATES));
        resolutionButton = addButton(column, "", v -> cycle(GameSettings.RESOLUTION_SCALE, SCALES));
        queuedFramesButton = addButton(column, "",
                v -> cycle(GameSettings.FRAMES_IN_FLIGHT, QUEUED_FRAMES));
        upscalerButton = addButton(column, "", v -> cycleUpscaler());
        readbackButton = addButton(column, "", v -> cycleReadback());
        addButton(column, "Controls", v -> startActivity(new Intent(this, ControlsActivity.class)));
        fpsButton = addButton(column, "", v -> {
            GameActivity.setShowFps(this, !GameActivity.showFps(this));
            refresh();
        });
        audioBufferButton = addButton(column, "", v -> cycleAudioBuffer());
        audioDriverButton = addButton(column, "", v -> {
            GameActivity.setAudioDriver(this,
                    GameActivity.audioDriver(this).isEmpty() ? "openslES" : "");
            refresh();
        });
        audioDumpButton = addButton(column, "",
                v -> cycle(GameSettings.AUDIO_DUMP_SECONDS, AUDIO_DUMP_SECONDS));
        profileButton = addButton(column, "", v -> {
            try {
                boolean on = !GameSettings.getFlag(this, GameSettings.PROFILE, false);
                GameSettings.setFlag(this, GameSettings.PROFILE, on);
                GameSettings.setFlag(this, GameSettings.GPU_TIMING, on);
                message = "";
            } catch (IOException e) {
                message = e.getMessage() != null ? e.getMessage() : e.toString();
            }
            refresh();
        });
        turnipButton = addButton(column, "", v -> {
            GpuDriver.setTurnipMode(this,
                    TURNIP_MODES[(turnipMode() + 1) % TURNIP_MODES.length][0]);
            refresh();
        });
        driverButton = addButton(column, "Install GPU driver (.zip)", v -> pickFile(REQUEST_PICK_DRIVER));
        systemDriverButton = addButton(column, "Use the system GPU driver", v -> {
            GpuDriver.remove(this);
            message = "";
            refresh();
        });

        ScrollView scroll = new ScrollView(this);
        scroll.addView(column);
        setContentView(scroll);
    }

    private Button addButton(LinearLayout parent, String label, View.OnClickListener action) {
        Button button = new Button(this);
        button.setText(label);
        button.setOnClickListener(action);
        parent.addView(button, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return button;
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        boolean installing = installer != null;
        boolean access = Storage.hasAllFilesAccess();
        boolean installed = Storage.isGameInstalled(this);

        StringBuilder text = new StringBuilder();
        if (installing) {
            text.append("Installing the game files...");
        } else if (installed) {
            text.append("Game files: installed in the app's private storage.");
        } else {
            text.append("Game files: not installed.\n\n")
                    .append("Select the disc image (.iso) of your own copy of Fight Night Champion ")
                    .append("for Xbox 360 (USA, Europe). The game files are copied into the ")
                    .append("app's private storage; about 5.5 GB is needed.");
        }
        File oldGame = Storage.oldGameFolder(this);
        if (oldGame != null && !installing) {
            text.append("\n\nAn older copy of the game files is in\n").append(oldGame)
                    .append(installed ? "\nIt is no longer used; delete it to free the space."
                                      : "\nThis version reads them from private storage, so "
                                              + "select your disc image again. Afterwards you "
                                              + "can delete the old folder.");
        }
        if (!access && !installing) {
            text.append("\n\nWithout file access, saves, settings and the log are kept in the ")
                    .append("app's own folder, which file managers cannot open.");
        }
        String driver = GpuDriver.displayName(this);
        text.append("\n\nGPU driver: ").append(driver != null ? driver : "system");
        if (!message.isEmpty()) {
            text.append("\n\n").append(message);
        }
        status.setText(text);

        accessButton.setVisibility(!access && !installing ? View.VISIBLE : View.GONE);
        installButton.setVisibility(!installed && !installing ? View.VISIBLE : View.GONE);
        cancelButton.setVisibility(installing ? View.VISIBLE : View.GONE);
        progress.setVisibility(installing ? View.VISIBLE : View.GONE);
        startButton.setEnabled(installed && !installing);
        int frameRate = GameSettings.get(this, GameSettings.FRAME_RATE, 30);
        frameRateButton.setText("Frame rate limit: " + frameRate + " fps"
                + (frameRate == 30 ? " (original)" : ""));
        int scale = GameSettings.get(this, GameSettings.RESOLUTION_SCALE, 1);
        resolutionButton.setText("Rendering resolution: " + (1280 * scale) + " x " + (720 * scale)
                + (scale == 1 ? " (original)" : ""));
        upscalerButton.setText("Upscaling: " + UPSCALERS[upscaler()][1]);
        upscalerButton.setEnabled(!installing);
        readbackButton.setText("Texture readback: " + READBACK_LABELS[readback()]);
        readbackButton.setEnabled(!installing);
        profileButton.setText("Profiler (writes to FNCReborn.log): "
                + (GameSettings.getFlag(this, GameSettings.PROFILE, false) ? "on" : "off"));
        profileButton.setEnabled(!installing);
        fpsButton.setText("Frame rate counter: " + (GameActivity.showFps(this) ? "on" : "off"));
        fpsButton.setEnabled(!installing);
        int dump = GameSettings.get(this, GameSettings.AUDIO_DUMP_SECONDS, 0);
        audioDumpButton.setText(dump > 0
                ? "Record game audio: first " + dump + " s, to audio_dump.wav"
                : "Record game audio: off");
        audioDumpButton.setEnabled(!installing);
        int audioBuffer = GameSettings.get(this, GameSettings.AUDIO_BUFFER, AUDIO_BUFFERS[0]);
        audioBufferButton.setText("Audio buffer: " + Math.round(audioBuffer / 48.0) + " ms"
                + (audioBuffer == AUDIO_BUFFERS[0] ? " (default)"
                        : audioBuffer > AUDIO_BUFFERS[0] ? " (safest against rough sound)"
                                : " (least delay)"));
        audioBufferButton.setEnabled(!installing);
        audioDriverButton.setText("Audio output: " + (GameActivity.audioDriver(this).isEmpty()
                ? "AAudio (default)" : "OpenSL ES (try against crackling)"));
        audioDriverButton.setEnabled(!installing);
        turnipButton.setText("Turnip driver rendering: " + TURNIP_MODES[turnipMode()][1]);
        turnipButton.setEnabled(!installing);
        frameRateButton.setEnabled(!installing);
        resolutionButton.setEnabled(!installing);
        int queued = GameSettings.get(this, GameSettings.FRAMES_IN_FLIGHT, QUEUED_FRAMES[0]);
        queuedFramesButton.setText("Frames queued for the GPU: " + queued
                + (queued <= 1 ? " (least input lag)"
                        : queued == 2 ? " (default)" : " (smoothest, most input lag)"));
        queuedFramesButton.setEnabled(!installing);
        driverButton.setVisibility(!installing ? View.VISIBLE : View.GONE);
        systemDriverButton.setVisibility(!installing && driver != null ? View.VISIBLE : View.GONE);
        if (installed && !installing) {
            startButton.requestFocus();
        }
    }

    private void requestAllFilesAccess() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return;
        }
        Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:" + getPackageName()));
        try {
            startActivity(intent);
        } catch (RuntimeException e) {
            startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
        }
    }

    private void pickFile(int request) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, request);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        if (requestCode == REQUEST_PICK_DRIVER) {
            installDriver(data.getData());
            return;
        }
        if (requestCode != REQUEST_PICK_ISO) {
            return;
        }
        final Uri iso = data.getData();
        final File game = Storage.gameFolder(this);
        final IsoInstaller running = new IsoInstaller();
        installer = running;
        message = "";
        refresh();
        updateProgress(running);

        new Thread(() -> {
            String error = "";
            try (ParcelFileDescriptor descriptor = getContentResolver().openFileDescriptor(iso, "r")) {
                if (descriptor == null) {
                    throw new IOException("Could not open the selected file.");
                }
                Storage.prepare(this);
                try (FileInputStream stream = new FileInputStream(descriptor.getFileDescriptor());
                        FileChannel channel = stream.getChannel()) {
                    running.install(channel, game);
                }
            } catch (IOException | RuntimeException e) {
                error = e.getMessage() != null ? e.getMessage() : e.toString();
            }
            final String result = error;
            handler.post(() -> {
                installer = null;
                message = result;
                refresh();
            });
        }, "IsoInstaller").start();
    }

    /** Moves a setting on to the next of its allowed values. */
    private void cycle(String key, int[] values) {
        int current = GameSettings.get(this, key, values[0]);
        int next = values[0];
        for (int i = 0; i < values.length; i++) {
            if (values[i] == current) {
                next = values[(i + 1) % values.length];
            }
        }
        try {
            GameSettings.set(this, key, next);
            message = "";
        } catch (IOException e) {
            message = e.getMessage() != null ? e.getMessage() : e.toString();
        }
        refresh();
    }

    /** Index into UPSCALERS of the current setting; bilinear when it is not set. */
    private int upscaler() {
        String effect = GameSettings.getText(this, GameSettings.PRESENT_EFFECT);
        for (int i = 0; i < UPSCALERS.length; i++) {
            if (UPSCALERS[i][0].equals(effect)) {
                return i;
            }
        }
        return UPSCALERS.length - 1;
    }

    /**
     * Next audio buffer size. The game only queues audio_maxqframes frames of
     * 256 samples; a device buffer larger than that queue is half silence and
     * slows the sound, and with it the cutscenes, which follow the sound. So
     * the queue is set to twice the buffer.
     */
    private void cycleAudioBuffer() {
        cycle(GameSettings.AUDIO_BUFFER, AUDIO_BUFFERS);
        int buffer = GameSettings.get(this, GameSettings.AUDIO_BUFFER, AUDIO_BUFFERS[0]);
        try {
            GameSettings.set(this, GameSettings.AUDIO_QUEUE, Math.min(64, Math.max(8, buffer / 128)));
        } catch (IOException e) {
            message = e.getMessage() != null ? e.getMessage() : e.toString();
            refresh();
        }
    }

    private void cycleUpscaler() {
        try {
            GameSettings.setText(this, GameSettings.PRESENT_EFFECT,
                    UPSCALERS[(upscaler() + 1) % UPSCALERS.length][0]);
            message = "";
        } catch (IOException e) {
            message = e.getMessage() != null ? e.getMessage() : e.toString();
        }
        refresh();
    }

    /**
     * How results the game draws on the GPU get back to its CPU side (clothing,
     * skin): 0 skips the ones repeated every frame, 1 copies those a frame
     * late, 2 copies everything at once. Slower with each step.
     */
    private int readback() {
        String mode = GameSettings.getText(this, GameSettings.READBACK);
        if (mode.equals("none")) {
            return 3;
        }
        if (!mode.equals("smart")) {
            return 2;
        }
        return GameSettings.getFlag(this, GameSettings.READBACK_SKIP, false) ? 0 : 1;
    }

    private void cycleReadback() {
        int next = (readback() + 1) % READBACK_LABELS.length;
        try {
            GameSettings.setText(this, GameSettings.READBACK,
                    next == 3 ? "none" : next == 2 ? "full" : "smart");
            GameSettings.setFlag(this, GameSettings.READBACK_SKIP, next == 0);
            message = "";
        } catch (IOException e) {
            message = e.getMessage() != null ? e.getMessage() : e.toString();
        }
        refresh();
    }

    private int turnipMode() {
        String mode = GpuDriver.turnipMode(this);
        for (int i = 0; i < TURNIP_MODES.length; i++) {
            if (TURNIP_MODES[i][0].equals(mode)) {
                return i;
            }
        }
        return 0;
    }

    private void installDriver(Uri zip) {
        try (InputStream in = getContentResolver().openInputStream(zip)) {
            if (in == null) {
                throw new IOException("Could not open the selected file.");
            }
            GpuDriver.install(this, in);
            message = "";
        } catch (IOException | RuntimeException e) {
            message = e.getMessage() != null ? e.getMessage() : e.toString();
        }
        refresh();
    }

    private void updateProgress(IsoInstaller running) {
        if (installer != running) {
            return;
        }
        long total = running.bytesTotal.get();
        long done = running.bytesDone.get();
        progress.setProgress(total > 0 ? (int) (done * 1000 / total) : 0);
        if (total > 0) {
            status.setText("Installing the game files... " + (done >> 20) + " of " + (total >> 20)
                    + " MB");
        }
        handler.postDelayed(() -> updateProgress(running), 250);
    }

    private void startGame() {
        try {
            Storage.prepare(this);
            // The profiler switch covers the GPU timer as well, also in a
            // settings file written before there was one.
            if (GameSettings.getFlag(this, GameSettings.PROFILE, false)
                    != GameSettings.getFlag(this, GameSettings.GPU_TIMING, false)) {
                GameSettings.setFlag(this, GameSettings.GPU_TIMING,
                        GameSettings.getFlag(this, GameSettings.PROFILE, false));
            }
        } catch (IOException e) {
            message = e.getMessage() != null ? e.getMessage() : e.toString();
            refresh();
            return;
        }
        startActivity(new Intent(this, GameActivity.class));
    }
}
