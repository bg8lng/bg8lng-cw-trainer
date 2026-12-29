package com.bg8lng.cwtrainer.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.bg8lng.cwtrainer.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;
import com.google.android.material.navigationrail.NavigationRailView;

/**
 * Main shell. Phones get a bottom navigation bar; tablets (sw600dp+) get a
 * Material navigation rail. Content fragments adapt further at w840dp.
 */
public class MainActivity extends AppCompatActivity {

    private static final String STATE_TAB = "state_tab";

    private MaterialToolbar toolbar;
    private BottomNavigationView bottomNav;
    private NavigationRailView navRail;
    private int currentTab = R.id.nav_home;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        toolbar = findViewById(R.id.toolbar);
        bottomNav = findViewById(R.id.nav_bottom);
        navRail = findViewById(R.id.nav_rail);

        toolbar.inflateMenu(R.menu.menu_main);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_settings) {
                startActivity(new Intent(this, SettingsActivity.class));
                return true;
            }
            return false;
        });

        if (bottomNav != null) {
            bottomNav.setOnItemSelectedListener(item -> {
                if (item.getItemId() != currentTab) selectTab(item.getItemId());
                return true;
            });
        }
        if (navRail != null) {
            navRail.setLabelVisibilityMode(NavigationBarView.LABEL_VISIBILITY_LABELED);
            navRail.setOnItemSelectedListener(item -> {
                if (item.getItemId() != currentTab) selectTab(item.getItemId());
                return true;
            });
        }

        if (savedInstanceState == null) {
            selectTab(R.id.nav_home);
        } else {
            currentTab = savedInstanceState.getInt(STATE_TAB, R.id.nav_home);
            if (getSupportFragmentManager().findFragmentById(R.id.content_container) == null) {
                selectTab(currentTab);
            } else {
                syncNavigation();
                updateTitle();
            }
        }

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (currentTab != R.id.nav_home) {
                    selectTab(R.id.nav_home);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_TAB, currentTab);
    }

    private void selectTab(int id) {
        if (id != R.id.nav_home && id != R.id.nav_learn && id != R.id.nav_train
                && id != R.id.nav_tools && id != R.id.nav_stats) {
            id = R.id.nav_home;
        }
        currentTab = id;
        Fragment fragment = createFragment(id);
        FragmentManager fm = getSupportFragmentManager();
        fm.beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.content_container, fragment, "tab_" + id)
                .commit();
        syncNavigation();
        updateTitle();
    }

    private Fragment createFragment(int id) {
        if (id == R.id.nav_learn) return new LearnFragment();
        if (id == R.id.nav_train) return new TrainFragment();
        if (id == R.id.nav_tools) return new ToolsFragment();
        if (id == R.id.nav_stats) return new StatsFragment();
        return new HomeFragment();
    }

    private void syncNavigation() {
        if (bottomNav != null) bottomNav.setSelectedItemId(currentTab);
        if (navRail != null) navRail.setSelectedItemId(currentTab);
    }

    private void updateTitle() {
        int title;
        if (currentTab == R.id.nav_learn) title = R.string.nav_learn;
        else if (currentTab == R.id.nav_train) title = R.string.nav_train;
        else if (currentTab == R.id.nav_tools) title = R.string.nav_tools;
        else if (currentTab == R.id.nav_stats) title = R.string.nav_stats;
        else title = R.string.nav_home;
        toolbar.setTitle(title);
    }
}
