package com.zaman.lecturerecorder;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class RecordingAdapter extends ListAdapter<Recording, RecordingViewHolder> {

    public interface OnRecordingClickListener {
        void onRecordingClick(Recording recording, int position);
    }

    public interface OnHolderCreatedListener {
        void onHolderCreated(int totalCreated);
    }

    private static final Object PAYLOAD_UPLOAD = new Object();

    private static final DiffUtil.ItemCallback<Recording> DIFF = new DiffUtil.ItemCallback<Recording>() {
        @Override
        public boolean areItemsTheSame(@NonNull Recording oldItem, @NonNull Recording newItem) {
            return oldItem.id == newItem.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Recording oldItem, @NonNull Recording newItem) {
            return oldItem.equals(newItem);
        }
    };

    private final OnRecordingClickListener clickListener;
    private final OnHolderCreatedListener createdListener;
    private Set<Long> uploading = new HashSet<>();
    private int created;

    public RecordingAdapter(OnRecordingClickListener clickListener, OnHolderCreatedListener createdListener) {
        super(DIFF);
        this.clickListener = clickListener;
        this.createdListener = createdListener;
    }

    @NonNull
    @Override
    public RecordingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View row = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recording, parent, false);
        created++;
        if (createdListener != null) createdListener.onHolderCreated(created);
        return new RecordingViewHolder(row, this, clickListener);
    }

    @Override
    public void onBindViewHolder(@NonNull RecordingViewHolder holder, int position) {
        Recording r = getItem(position);
        holder.bind(r, uploading.contains(r.id));
    }

    @Override
    public void onBindViewHolder(@NonNull RecordingViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (payloads.contains(PAYLOAD_UPLOAD)) {
            Recording r = getItem(position);
            holder.bindUpload(r, uploading.contains(r.id));
        } else {
            super.onBindViewHolder(holder, position, payloads);
        }
    }

    public Recording getRecording(int position) {
        return getItem(position);
    }

    public int getCreatedCount() {
        return created;
    }

    public void setUploading(Set<Long> ids) {
        Set<Long> old = uploading;
        uploading = ids;
        List<Recording> list = getCurrentList();
        for (int i = 0; i < list.size(); i++) {
            long id = list.get(i).id;
            if (old.contains(id) != ids.contains(id)) notifyItemChanged(i, PAYLOAD_UPLOAD);
        }
    }
}
