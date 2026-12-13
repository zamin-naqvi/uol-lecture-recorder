package com.zaman.lecturerecorder;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class RecordingViewHolder extends RecyclerView.ViewHolder {

    private static final SimpleDateFormat DAY = new SimpleDateFormat("dd", Locale.US);
    private static final SimpleDateFormat MONTH = new SimpleDateFormat("MMM", Locale.US);

    private final TextView day;
    private final TextView month;
    private final TextView title;
    private final TextView subtitle;
    private final ImageView uploaded;
    private final View uploading;

    public RecordingViewHolder(@NonNull View itemView, RecordingAdapter adapter,
                               RecordingAdapter.OnRecordingClickListener listener) {
        super(itemView);
        day = itemView.findViewById(R.id.row_day);
        month = itemView.findViewById(R.id.row_month);
        title = itemView.findViewById(R.id.row_title);
        subtitle = itemView.findViewById(R.id.row_subtitle);
        uploaded = itemView.findViewById(R.id.row_uploaded);
        uploading = itemView.findViewById(R.id.row_uploading);
        itemView.setOnClickListener(v -> {
            int position = getBindingAdapterPosition();
            if (position != RecyclerView.NO_POSITION && listener != null) {
                listener.onRecordingClick(adapter.getRecording(position), position);
            }
        });
    }

    public void bind(Recording r, boolean isUploading) {
        Date date = new Date(r.dateMillis);
        day.setText(DAY.format(date));
        month.setText(MONTH.format(date));
        title.setText(r.title);
        subtitle.setText(String.format(Locale.US, "%s · Lecture %d · %d min",
                r.course().name, r.lectureNumber, Math.max(1, Math.round(r.durationSec / 60f))));
        bindUpload(r, isUploading);
    }

    public void bindUpload(Recording r, boolean isUploading) {
        uploading.setVisibility(isUploading && !r.uploaded ? View.VISIBLE : View.GONE);
        uploaded.setVisibility(r.uploaded ? View.VISIBLE : View.GONE);
    }
}
