package com.zaman.lecturerecorder;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class RecordingDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_ID = "id";
    public static final String EXTRA_DELETED_ID = "deleted_id";
    public static final String EXTRA_DELETED_INDEX = "deleted_index";

    static Recording lastDeleted;

    private long id;
    private Recording current;
    private TextView title;
    private TextView course;
    private TextView meta;
    private TextView file;
    private TextView uploadState;
    private Button backup;
    private boolean uploading;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_details);
        MainActivity.applySystemBars(this, findViewById(R.id.details_root), true);

        id = getIntent().getLongExtra(EXTRA_ID, -1);
        title = findViewById(R.id.details_title);
        course = findViewById(R.id.details_course);
        meta = findViewById(R.id.details_meta);
        file = findViewById(R.id.details_file);
        uploadState = findViewById(R.id.upload_state);
        backup = findViewById(R.id.btn_backup);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_rename) {
                rename();
                return true;
            }
            if (item.getItemId() == R.id.action_delete) {
                delete();
                return true;
            }
            return false;
        });

        backup.setOnClickListener(v -> {
            if (current != null) UploadWorker.enqueue(this, current);
        });

        RecordingRepository.get(this).getRecordings().observe(this, list -> {
            Recording r = RecordingRepository.get(this).find(id);
            if (r == null) return;
            current = r;
            show(r);
        });

        WorkManager.getInstance(this)
                .getWorkInfosForUniqueWorkLiveData("upload_" + id)
                .observe(this, this::onWork);
    }

    private void show(Recording r) {
        Course c = r.course();
        title.setText(r.title);
        course.setText(c.name + " · Lecture " + r.lectureNumber);
        String date = new SimpleDateFormat("EEEE d MMMM yyyy, h:mm a", Locale.US).format(new Date(r.dateMillis));
        int minutes = r.durationSec / 60;
        int seconds = r.durationSec % 60;
        meta.setText(String.format(Locale.US, "%s · %d min %02d s", date, minutes, seconds));
        file.setText(r.filePath != null ? r.filePath : "Sample recording (no audio file on this phone)");
        renderUpload();
        buildNotes(r);
    }

    private void onWork(List<WorkInfo> infos) {
        uploading = false;
        if (infos != null && !infos.isEmpty()) {
            WorkInfo info = infos.get(0);
            if (info.getState() == WorkInfo.State.SUCCEEDED) {
                RecordingRepository.get(this).markUploaded(id);
            } else if (info.getState() == WorkInfo.State.ENQUEUED) {
                uploadState.setText("Waiting for Wi-Fi and charging");
                uploading = true;
            } else if (info.getState() == WorkInfo.State.RUNNING) {
                int p = info.getProgress().getInt(UploadWorker.KEY_PROGRESS, 0);
                uploadState.setText("Uploading… " + p + "%");
                uploading = true;
            }
        }
        renderUpload();
    }

    private void renderUpload() {
        if (current == null) return;
        MaterialCardView card = findViewById(R.id.upload_card);
        ImageView icon = findViewById(R.id.upload_icon);
        int bg = MaterialColors.getColor(card, current.uploaded
                ? com.google.android.material.R.attr.colorPrimaryContainer
                : com.google.android.material.R.attr.colorSurface);
        int fg = MaterialColors.getColor(card, current.uploaded
                ? com.google.android.material.R.attr.colorOnPrimaryContainer
                : com.google.android.material.R.attr.colorOnSurface);
        card.setCardBackgroundColor(bg);
        uploadState.setTextColor(fg);
        icon.setImageResource(current.uploaded ? R.drawable.ic_cloud_done : R.drawable.ic_cloud_upload);
        icon.setImageTintList(ColorStateList.valueOf(current.uploaded ? fg
                : MaterialColors.getColor(card, androidx.appcompat.R.attr.colorPrimary)));
        if (current.uploaded) {
            uploadState.setText("Uploaded to university cloud");
            backup.setEnabled(false);
            backup.setVisibility(View.GONE);
        } else if (!uploading) {
            uploadState.setText("Not uploaded yet");
            backup.setVisibility(View.VISIBLE);
            backup.setEnabled(true);
        } else {
            backup.setVisibility(View.VISIBLE);
            backup.setEnabled(false);
        }
    }

    private void buildNotes(Recording r) {
        LinearLayout container = findViewById(R.id.notes_container);
        container.removeAllViews();
        String topic = r.title;
        String[][] notes = {
                {"00:02", "Recap of last week"},
                {"00:15", "Main idea of " + topic + ", with the definitions written on the board and two examples from the lecture slides."},
                {"00:38", "Quiz next week"},
                {"00:52", "Ask about the assignment deadline on SLATE"}
        };
        LayoutInflater inflater = LayoutInflater.from(this);
        for (String[] n : notes) {
            View row = inflater.inflate(R.layout.item_note, container, false);
            ((TextView) row.findViewById(R.id.note_time)).setText(n[0]);
            ((TextView) row.findViewById(R.id.note_text)).setText(n[1]);
            container.addView(row);
        }
    }

    private void rename() {
        if (current == null) return;
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_rename, null);
        TextInputEditText input = content.findViewById(R.id.rename_input);
        input.setText(current.title);
        input.setSelection(current.title.length());
        TextInputLayout layout = content.findViewById(R.id.rename_layout);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.rename)
                .setView(content)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String t = input.getText() == null ? "" : input.getText().toString().trim();
            if (t.isEmpty()) {
                layout.setError("Title can't be empty");
                return;
            }
            RecordingRepository.get(this).rename(id, t);
            dialog.dismiss();
        });
    }

    private void delete() {
        if (current == null) return;
        lastDeleted = current;
        int index = RecordingRepository.get(this).delete(id);
        setResult(RESULT_OK, new Intent().putExtra(EXTRA_DELETED_ID, id).putExtra(EXTRA_DELETED_INDEX, index));
        finish();
    }
}
