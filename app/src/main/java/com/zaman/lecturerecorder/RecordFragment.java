package com.zaman.lecturerecorder;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.graphics.drawable.TransitionDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.BaseTransientBottomBar;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RecordFragment extends Fragment {

    private static final int[] CHIP_IDS = {R.id.chip_mad, R.id.chip_infosec, R.id.chip_os,
            R.id.chip_fyp, R.id.chip_tw, R.id.chip_sq};

    private final Handler handler = new Handler(Looper.getMainLooper());
    private View root;
    private TextView timer;
    private TextView status;
    private TextView courseName;
    private TextView lecture;
    private ImageView dot;
    private WaveformView waveform;
    private FloatingActionButton fab;
    private Button stopButton;
    private ChipGroup chips;
    private ObjectAnimator pulse;
    private boolean dotShown;

    private RecorderService service;
    private boolean bound;
    private int courseIndex;

    private final ServiceConnection connection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            service = ((RecorderService.LocalBinder) binder).getService();
            handler.post(ticker);
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            service = null;
        }
    };

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (service != null && service.isRecording()) {
                timer.setText(format(service.getElapsedMs()));
                if (!service.isPaused()) {
                    waveform.push((float) Math.sqrt(service.getAmplitude() / 32767.0) * 2.2f);
                }
                handler.postDelayed(this, 100);
            }
        }
    };

    private final ActivityResultLauncher<String[]> permissions =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), this::onPermissions);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        return inflater.inflate(R.layout.fragment_record, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        root = view.findViewById(R.id.record_root);
        timer = view.findViewById(R.id.timer);
        status = view.findViewById(R.id.status);
        courseName = view.findViewById(R.id.current_course_name);
        lecture = view.findViewById(R.id.current_lecture);
        dot = view.findViewById(R.id.rec_dot);
        waveform = view.findViewById(R.id.waveform);
        fab = view.findViewById(R.id.fab_record);
        stopButton = view.findViewById(R.id.btn_stop);
        chips = view.findViewById(R.id.course_chips);
        Button deleteButton = view.findViewById(R.id.btn_delete);

        courseIndex = LectureApp.settings(requireContext()).getInt("course", 0);
        chips.check(CHIP_IDS[courseIndex]);
        showCourse();
        chips.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;
            for (int i = 0; i < CHIP_IDS.length; i++) {
                if (CHIP_IDS[i] == ids.get(0)) courseIndex = i;
            }
            LectureApp.settings(requireContext()).edit().putInt("course", courseIndex).apply();
            showCourse();
        });

        pulse = ObjectAnimator.ofPropertyValuesHolder(fab,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.06f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.06f));
        pulse.setDuration(700);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.setRepeatMode(ValueAnimator.REVERSE);

        fab.setOnClickListener(v -> onFabClicked());
        stopButton.setOnClickListener(v -> {
            if (service != null) service.stopRecording();
            Snackbar.make(root, R.string.recording_saved, Snackbar.LENGTH_SHORT).show();
        });
        deleteButton.setOnClickListener(v -> deleteLatest());

        RecorderService.STATE.observe(getViewLifecycleOwner(), this::render);
    }

    private void showCourse() {
        Course c = Course.ALL.get(courseIndex);
        courseName.setText(c.name);
        lecture.setText(String.format(Locale.US, "Lecture %d · %s", c.lectures + 1, c.nextTopic()));
    }

    private void onFabClicked() {
        Integer state = RecorderService.STATE.getValue();
        if (state != null && state == RecorderService.STATE_RECORDING && service != null) {
            service.pause();
        } else if (state != null && state == RecorderService.STATE_PAUSED && service != null) {
            service.resume();
        } else {
            List<String> needed = new ArrayList<>();
            needed.add(Manifest.permission.RECORD_AUDIO);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                needed.add(Manifest.permission.POST_NOTIFICATIONS);
            }
            List<String> missing = new ArrayList<>();
            for (String p : needed) {
                if (ContextCompat.checkSelfPermission(requireContext(), p) != PackageManager.PERMISSION_GRANTED) {
                    missing.add(p);
                }
            }
            if (missing.isEmpty()) startRecording();
            else permissions.launch(missing.toArray(new String[0]));
        }
    }

    private void onPermissions(Map<String, Boolean> result) {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            startRecording();
        } else {
            Snackbar.make(root, R.string.mic_permission_needed, Snackbar.LENGTH_LONG).show();
        }
    }

    private void startRecording() {
        Context context = requireContext();
        Intent intent = new Intent(context, RecorderService.class)
                .setAction(RecorderService.ACTION_START)
                .putExtra(RecorderService.EXTRA_COURSE, courseIndex);
        ContextCompat.startForegroundService(context, intent);
        bind();
    }

    private void bind() {
        if (bound) return;
        bound = requireContext().bindService(new Intent(requireContext(), RecorderService.class),
                connection, Context.BIND_AUTO_CREATE);
    }

    private void unbind() {
        if (!bound) return;
        requireContext().unbindService(connection);
        bound = false;
        service = null;
    }

    private void render(Integer state) {
        int s = state == null ? RecorderService.STATE_IDLE : state;
        boolean active = s == RecorderService.STATE_RECORDING || s == RecorderService.STATE_PAUSED;
        fab.setEnabled(s != RecorderService.STATE_BUSY);
        fab.setImageResource(s == RecorderService.STATE_RECORDING ? R.drawable.ic_pause
                : s == RecorderService.STATE_PAUSED ? R.drawable.ic_play : R.drawable.ic_mic);
        stopButton.setEnabled(active);
        for (int id : CHIP_IDS) chips.findViewById(id).setEnabled(!active);
        TransitionDrawable td = (TransitionDrawable) dot.getDrawable();
        if (s == RecorderService.STATE_RECORDING) {
            if (!dotShown) td.startTransition(400);
            dotShown = true;
            status.setText(R.string.recording);
            if (!pulse.isStarted()) pulse.start();
            handler.removeCallbacks(ticker);
            handler.post(ticker);
        } else {
            if (dotShown) td.reverseTransition(400);
            dotShown = false;
            pulse.cancel();
            fab.setScaleX(1f);
            fab.setScaleY(1f);
        }
        if (s == RecorderService.STATE_PAUSED) {
            status.setText(R.string.paused);
            waveform.setLive(false);
        } else if (s == RecorderService.STATE_BUSY) {
            status.setText(R.string.mic_busy);
            unbind();
            handler.postDelayed(() -> RecorderService.STATE.setValue(RecorderService.STATE_IDLE), 3000);
        } else if (s == RecorderService.STATE_IDLE) {
            status.setText(R.string.ready);
            timer.setText(format(0));
            waveform.clear();
            unbind();
        }
    }

    private void deleteLatest() {
        RecordingRepository repo = RecordingRepository.get(requireContext());
        Recording latest = repo.latest();
        if (latest == null) {
            Snackbar.make(root, R.string.nothing_to_delete, Snackbar.LENGTH_SHORT).show();
            return;
        }
        int index = repo.delete(latest.id);
        Snackbar.make(root, getString(R.string.recording_deleted) + ": " + latest.title, Snackbar.LENGTH_LONG)
                .setAction(R.string.undo, v -> repo.restore(index, latest))
                .addCallback(new BaseTransientBottomBar.BaseCallback<Snackbar>() {
                    @Override
                    public void onDismissed(Snackbar bar, int event) {
                        if (event != DISMISS_EVENT_ACTION) repo.purge(latest);
                    }
                })
                .show();
    }

    @Override
    public void onStart() {
        super.onStart();
        Integer s = RecorderService.STATE.getValue();
        if (s != null && (s == RecorderService.STATE_RECORDING || s == RecorderService.STATE_PAUSED)) bind();
    }

    @Override
    public void onStop() {
        super.onStop();
        handler.removeCallbacks(ticker);
        unbind();
    }

    private static String format(long ms) {
        long total = ms / 1000;
        return String.format(Locale.US, "%02d:%02d:%02d", total / 3600, (total / 60) % 60, total % 60);
    }
}
