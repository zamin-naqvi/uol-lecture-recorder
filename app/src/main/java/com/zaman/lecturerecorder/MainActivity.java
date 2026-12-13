package com.zaman.lecturerecorder;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_TAB = "tab";

    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        applySystemBars(this, findViewById(R.id.root), false);

        bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setOnItemSelectedListener(item -> {
            showFragment(item.getItemId());
            return true;
        });
        bottomNav.setOnItemReselectedListener(item -> { });

        if (savedInstanceState == null) {
            openTab(getIntent().getIntExtra(EXTRA_TAB, R.id.nav_record));
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent.hasExtra(EXTRA_TAB)) openTab(intent.getIntExtra(EXTRA_TAB, R.id.nav_record));
    }

    public void openTab(int itemId) {
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (bottomNav.getSelectedItemId() == itemId) {
            if (current == null) showFragment(itemId);
        } else {
            bottomNav.setSelectedItemId(itemId);
        }
    }

    private void showFragment(int id) {
        Fragment fragment;
        if (id == R.id.nav_recordings) fragment = new RecordingsFragment();
        else if (id == R.id.nav_courses) fragment = new CoursesFragment();
        else if (id == R.id.nav_settings) fragment = new SettingsFragment();
        else fragment = new RecordFragment();
        getSupportFragmentManager().beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    public static void applySystemBars(AppCompatActivity activity, View root, boolean padBottom) {
        boolean night = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(!night);
        controller.setAppearanceLightNavigationBars(!night);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, padBottom ? bars.bottom : 0);
            return insets;
        });
    }
}
