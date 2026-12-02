package com.dlsu.bahawatch;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.dlsu.bahawatch.data.Session;
import com.dlsu.bahawatch.fragments.HomeFragment;
import com.dlsu.bahawatch.fragments.PlacesFragment;
import com.dlsu.bahawatch.fragments.ProfileFragment;
import com.dlsu.bahawatch.fragments.WeatherFragment;
import com.dlsu.bahawatch.util.GuestPrompt;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

/** Hosts the four bottom tabs: Floods, Weather, Places, Me. */
public class MainActivity extends AppCompatActivity {

    private static final String KEY_TAB = "tab";

    private BottomNavigationView bottomNav;
    private ExtendedFloatingActionButton fabReport;
    private int currentTab = R.id.nav_home;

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
        // Fragments are restored automatically after rotation; only add on first launch
        if (savedInstanceState == null) {
            showTab(currentTab);
        } else {
            updateFab(currentTab);
        }
    }

    /** Lets fragments jump to another tab, e.g. the weather pill on the Floods tab. */
    public void selectTab(int menuId) {
        bottomNav.setSelectedItemId(menuId);
    }

    private void showTab(int menuId) {
        Fragment fragment;
        // Note: if/else instead of switch, because R.id values aren't constants in AGP 8+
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

    private void updateFab(int menuId) {
        fabReport.setVisibility(menuId == R.id.nav_home ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_TAB, currentTab);
    }
}
