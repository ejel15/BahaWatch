package com.dlsu.bahawatch;

import android.Manifest;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.dlsu.bahawatch.data.Session;
import com.dlsu.bahawatch.fragments.HomeFragment;
import com.dlsu.bahawatch.fragments.PlacesFragment;
import com.dlsu.bahawatch.fragments.ProfileFragment;
import com.dlsu.bahawatch.fragments.WeatherFragment;
import com.dlsu.bahawatch.util.AlertNotifier;
import com.dlsu.bahawatch.util.GuestPrompt;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

/**
 * Main navigation host managing the four bottom tabs (Flood Map, Weather, Places, Profile),
 * the Report Flood FAB, and runtime flood-alert notification permission on Android 13+.
 */
public class MainActivity extends AppCompatActivity {

    private static final String KEY_TAB = "tab";

    private BottomNavigationView bottomNav;
    private ExtendedFloatingActionButton fabReport;
    private int currentTab = R.id.nav_home;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                // Permission result handled automatically by AlertNotifier checks
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNav = findViewById(R.id.bottom_nav);
        fabReport = findViewById(R.id.fab_report);

        bottomNav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });

        fabReport.setOnClickListener(v -> {
            if (Session.isGuest()) {
                GuestPrompt.show(this, "post flood reports");
            } else {
                startActivity(new Intent(this, SubmitReportActivity.class));
            }
        });

        if (savedInstanceState != null) {
            currentTab = savedInstanceState.getInt(KEY_TAB, R.id.nav_home);
        }
        if (savedInstanceState == null) {
            showTab(currentTab);
            // Proactively request notification permission for logged-in users so automatic
            // saved-place flood alerts fire immediately upon report submission
            if (!Session.isGuest() && Build.VERSION.SDK_INT >= 33
                    && !AlertNotifier.hasPermission(this)) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        } else {
            updateFab(currentTab);
        }
    }

    /** Lets child fragments switch bottom tabs (e.g., tapping the rainfall card on Home). */
    public void selectTab(int menuId) {
        bottomNav.setSelectedItemId(menuId);
    }

    private void showTab(int menuId) {
        Fragment fragment;
        if (menuId == R.id.nav_weather) {
            fragment = new WeatherFragment();
        } else if (menuId == R.id.nav_places) {
            fragment = new PlacesFragment();
        } else if (menuId == R.id.nav_profile) {
            fragment = new ProfileFragment();
        } else {
            fragment = new HomeFragment();
        }
        currentTab = menuId;
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
        updateFab(menuId);
    }

    /** Lets fragments show or hide the Report Flood FAB (e.g., when a map preview card is open). */
    public void setFabVisible(boolean visible) {
        if (fabReport != null && currentTab == R.id.nav_home) {
            fabReport.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
    }

    private void updateFab(int menuId) {
        fabReport.setVisibility(menuId == R.id.nav_home ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_TAB, currentTab);
    }
}
