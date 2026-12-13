package com.zaman.lecturerecorder;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.List;

public class CoursesFragment extends Fragment {

    private RecyclerView recycler;
    private CourseAdapter adapter;
    private boolean staggered;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        return inflater.inflate(R.layout.fragment_courses, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        MaterialToolbar toolbar = view.findViewById(R.id.toolbar);
        recycler = view.findViewById(R.id.recycler_courses);
        adapter = new CourseAdapter(index -> {
            LectureApp.settings(requireContext()).edit().putInt("course", index).apply();
            ((MainActivity) requireActivity()).openTab(R.id.nav_record);
        });
        recycler.setAdapter(adapter);
        staggered = LectureApp.settings(requireContext()).getBoolean("staggered", false);
        applyLayout(toolbar.getMenu().findItem(R.id.action_toggle_layout));

        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() != R.id.action_toggle_layout) return false;
            staggered = !staggered;
            LectureApp.settings(requireContext()).edit().putBoolean("staggered", staggered).apply();
            applyLayout(item);
            return true;
        });

        RecordingRepository.get(requireContext()).getRecordings().observe(getViewLifecycleOwner(), list -> {
            int n = Course.ALL.size();
            int[] counts = new int[n];
            boolean[] all = new boolean[n];
            for (int i = 0; i < n; i++) all[i] = true;
            for (Recording r : list) {
                counts[r.courseIndex]++;
                if (!r.uploaded) all[r.courseIndex] = false;
            }
            List<CourseAdapter.CourseItem> items = new ArrayList<>();
            for (int i = 0; i < n; i++) items.add(new CourseAdapter.CourseItem(i, counts[i], all[i] && counts[i] > 0));
            adapter.submitList(items);
        });
    }

    private void applyLayout(MenuItem item) {
        if (staggered) {
            recycler.setLayoutManager(new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL));
            item.setIcon(R.drawable.ic_grid);
        } else {
            recycler.setLayoutManager(new GridLayoutManager(requireContext(), 2));
            item.setIcon(R.drawable.ic_staggered);
        }
        adapter.setShowAbout(staggered);
    }
}
