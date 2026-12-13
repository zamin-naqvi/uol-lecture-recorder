package com.zaman.lecturerecorder;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SettingsFragment extends Fragment {

    private View root;
    private TextView reminderNext;

    private final ActivityResultLauncher<String> notifPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) sendTestReminder();
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        root = view.findViewById(R.id.settings_root);
        SharedPreferences prefs = LectureApp.settings(requireContext());

        MaterialButtonToggleGroup themes = view.findViewById(R.id.theme_toggle);
        int mode = prefs.getInt("night_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        themes.check(mode == AppCompatDelegate.MODE_NIGHT_NO ? R.id.theme_light
                : mode == AppCompatDelegate.MODE_NIGHT_YES ? R.id.theme_dark : R.id.theme_system);
        themes.addOnButtonCheckedListener((group, id, checked) -> {
            if (!checked) return;
            int m = id == R.id.theme_light ? AppCompatDelegate.MODE_NIGHT_NO
                    : id == R.id.theme_dark ? AppCompatDelegate.MODE_NIGHT_YES
                    : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            if (m == prefs.getInt("night_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)) return;
            prefs.edit().putInt("night_mode", m).apply();
            AppCompatDelegate.setDefaultNightMode(m);
        });

        MaterialSwitch cleanup = view.findViewById(R.id.switch_cleanup);
        cleanup.setChecked(prefs.getBoolean("cleanup", true));
        cleanup.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean("cleanup", on).apply();
            if (on) CleanupWorker.schedule(requireContext());
            else CleanupWorker.cancel(requireContext());
        });

        MaterialSwitch backup = view.findViewById(R.id.switch_backup);
        backup.setChecked(true);
        backup.setEnabled(false);

        reminderNext = view.findViewById(R.id.reminder_next);
        MaterialSwitch reminder = view.findViewById(R.id.switch_reminder);
        reminder.setChecked(prefs.getBoolean("reminder", false));
        if (reminder.isChecked()) showNext(ReminderReceiver.nextMonday8am(System.currentTimeMillis()));
        reminder.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean("reminder", on).apply();
            if (on) {
                showNext(ReminderReceiver.schedule(requireContext()));
                if (!ReminderReceiver.canScheduleExact(requireContext())) askExactAlarm();
            } else {
                ReminderReceiver.cancel(requireContext());
                reminderNext.setText(R.string.reminder_monday_sub);
            }
        });

        view.findViewById(R.id.btn_test_reminder).setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                sendTestReminder();
            }
        });
    }

    private void showNext(long at) {
        String when = new SimpleDateFormat("EEE d MMM, h:mm a", Locale.US).format(new Date(at));
        reminderNext.setText("Next reminder: " + when);
    }

    private void askExactAlarm() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return;
        Snackbar.make(root, "Allow exact alarms so the reminder rings at 8:00 sharp", Snackbar.LENGTH_LONG)
                .setAction("ALLOW", v -> startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:" + requireContext().getPackageName()))))
                .show();
    }

    private void sendTestReminder() {
        Intent i = new Intent(requireContext(), ReminderReceiver.class).setAction(ReminderReceiver.ACTION_TEST);
        requireContext().sendBroadcast(i);
    }
}
