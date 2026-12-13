package com.zaman.lecturerecorder;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.snackbar.Snackbar;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class RecordingsFragment extends Fragment {

    private MaterialToolbar toolbar;
    private RecordingAdapter adapter;
    private RecyclerView recycler;
    private View root;

    private final ActivityResultLauncher<Intent> detailsLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != Activity.RESULT_OK || result.getData() == null) return;
                long id = result.getData().getLongExtra(RecordingDetailsActivity.EXTRA_DELETED_ID, -1);
                int index = result.getData().getIntExtra(RecordingDetailsActivity.EXTRA_DELETED_INDEX, 0);
                Recording removed = RecordingDetailsActivity.lastDeleted;
                if (id < 0 || removed == null || removed.id != id) return;
                RecordingRepository repo = RecordingRepository.get(requireContext());
                Snackbar.make(root, getString(R.string.recording_deleted), Snackbar.LENGTH_LONG)
                        .setAction(R.string.undo, v -> repo.restore(index, removed))
                        .addCallback(new Snackbar.Callback() {
                            @Override
                            public void onDismissed(Snackbar bar, int event) {
                                if (event != DISMISS_EVENT_ACTION) repo.purge(removed);
                            }
                        })
                        .show();
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        return inflater.inflate(R.layout.activity_recordings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        root = view.findViewById(R.id.recordings_root);
        toolbar = view.findViewById(R.id.toolbar);
        recycler = view.findViewById(R.id.recycler_recordings);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setHasFixedSize(true);
        adapter = new RecordingAdapter((recording, position) -> {
            Intent intent = new Intent(requireContext(), RecordingDetailsActivity.class)
                    .putExtra(RecordingDetailsActivity.EXTRA_ID, recording.id);
            detailsLauncher.launch(intent);
        }, total -> toolbar.post(this::updateSubtitle));
        recycler.setAdapter(adapter);

        RecordingRepository repo = RecordingRepository.get(requireContext());
        repo.getRecordings().observe(getViewLifecycleOwner(), list -> {
            boolean newAtTop = !adapter.getCurrentList().isEmpty() && !list.isEmpty()
                    && adapter.getCurrentList().get(0).id != list.get(0).id;
            adapter.submitList(list, () -> {
                if (newAtTop) recycler.scrollToPosition(0);
                updateSubtitle();
            });
        });

        WorkManager.getInstance(requireContext())
                .getWorkInfosByTagLiveData(UploadWorker.TAG)
                .observe(getViewLifecycleOwner(), this::onUploads);
    }

    private void onUploads(List<WorkInfo> infos) {
        Set<Long> pending = new HashSet<>();
        RecordingRepository repo = RecordingRepository.get(requireContext());
        for (WorkInfo info : infos) {
            long id = UploadWorker.idFromTags(info.getTags());
            if (id < 0) continue;
            if (info.getState() == WorkInfo.State.SUCCEEDED) repo.markUploaded(id);
            else if (!info.getState().isFinished()) pending.add(id);
        }
        adapter.setUploading(pending);
    }

    private void updateSubtitle() {
        if (adapter == null || toolbar == null) return;
        toolbar.setSubtitle(String.format(Locale.US, "%d recordings · %d ViewHolders created",
                adapter.getItemCount(), adapter.getCreatedCount()));
    }
}
