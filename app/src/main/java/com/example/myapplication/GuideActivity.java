package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.viewpager2.widget.ViewPager2;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import androidx.appcompat.widget.Toolbar;
import android.view.MenuItem;

public class GuideActivity extends AppCompatActivity {
    private static final String PREFS = "app_prefs";
    private static final String PREF_FIRST_RUN = "first_run";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_guide); // XML 파일명과 연결
        applySystemBarStyle();

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        int textColor = ContextCompat.getColor(this, R.color.text_primary);
        toolbar.setTitleTextColor(textColor);
        if (toolbar.getNavigationIcon() != null) {
            toolbar.getNavigationIcon().setTint(textColor);
        }

        // ViewPager2 + TabLayout 연결
        ViewPager2 viewPager = findViewById(R.id.viewPager);
        viewPager.setUserInputEnabled(false);
        TabLayout tabLayout = findViewById(R.id.tabLayout);

        // 어댑터 설정
        GuidePagerAdapter adapter = new GuidePagerAdapter(this);
        viewPager.setAdapter(adapter);

        // 탭 제목 연결
        new TabLayoutMediator(tabLayout, viewPager,
                (tab, position) -> {
                    switch (position) {
                        case 0:
                            tab.setText("연가");
                            break;
                        case 1:
                            tab.setText("병가");
                            break;
                        case 2:
                            tab.setText("공가");
                            break;
                        case 3:
                            tab.setText("청원");
                            break;
                        case 4:
                            tab.setText("특별");
                            break;
                        case 5:
                            tab.setText("정보");
                            break;
                    }
                }
        ).attach();

        setBottomNavSelected(R.id.bottomNavInfo);
        findViewById(R.id.bottomNavHome).setOnClickListener(v -> {
            finish();
            overridePendingTransition(0, 0);
        });
        findViewById(R.id.bottomNavInfo).setOnClickListener(v -> setBottomNavSelected(R.id.bottomNavInfo));
        findViewById(R.id.bottomNavReset).setOnClickListener(v -> showResetOptions());
    }

    private void applySystemBarStyle() {
        int surfaceColor = ContextCompat.getColor(this, R.color.card_bg);
        int backgroundColor = ContextCompat.getColor(this, R.color.background);
        getWindow().setStatusBarColor(surfaceColor);
        getWindow().setNavigationBarColor(backgroundColor);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);

        int nightModeFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean lightMode = nightModeFlags == Configuration.UI_MODE_NIGHT_NO;
        WindowInsetsControllerCompat insets = new WindowInsetsControllerCompat(
                getWindow(),
                getWindow().getDecorView()
        );
        insets.setAppearanceLightStatusBars(lightMode);
        insets.setAppearanceLightNavigationBars(lightMode);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            overridePendingTransition(0, 0);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showResetOptions() {
        View resetView = getLayoutInflater().inflate(R.layout.dialog_reset_options, null);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(resetView)
                .create();

        resetView.findViewById(R.id.optionResetLeave).setOnClickListener(v -> {
            resetLeavePrefs();
            dialog.dismiss();
        });

        resetView.findViewById(R.id.optionResetAll).setOnClickListener(v -> {
            resetAllPrefs();
            dialog.dismiss();
            Intent intent = new Intent(GuideActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
            overridePendingTransition(0, 0);
        });

        resetView.findViewById(R.id.buttonResetCancel).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void setBottomNavSelected(int selectedItemId) {
        setBottomNavItemSelected(R.id.bottomNavHome, selectedItemId == R.id.bottomNavHome);
        setBottomNavItemSelected(R.id.bottomNavInfo, selectedItemId == R.id.bottomNavInfo);
        setBottomNavItemSelected(R.id.bottomNavReset, selectedItemId == R.id.bottomNavReset);
    }

    private void setBottomNavItemSelected(int itemId, boolean selected) {
        View item = findViewById(itemId);
        if (item == null) return;
        item.setSelected(selected);
        if (item instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) item;
            for (int i = 0; i < group.getChildCount(); i++) {
                group.getChildAt(i).setSelected(selected);
            }
        }
    }

    private void resetLeavePrefs() {
        SharedPreferences.Editor editor = getSharedPreferences("myPrefs", MODE_PRIVATE).edit();
        editor.putInt("leave1_days", 15);
        editor.putInt("leave1_hours", 0);
        editor.putInt("leave1_minutes", 0);
        editor.putInt("leave2_days", 13);
        editor.putInt("leave2_hours", 0);
        editor.putInt("leave2_minutes", 0);
        editor.putInt("sick_days", 30);
        editor.putInt("sick_hours", 0);
        editor.putInt("sick_minutes", 0);
        editor.apply();
    }

    private void resetAllPrefs() {
        SharedPreferences.Editor editor = getSharedPreferences("myPrefs", MODE_PRIVATE).edit();
        editor.remove("enlistMillis");
        editor.remove("dischargeMillis");
        editor.apply();

        resetLeavePrefs();
        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit()
                .putBoolean(PREF_FIRST_RUN, true)
                .apply();
    }
}
