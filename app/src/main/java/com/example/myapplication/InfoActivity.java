package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Html;
import android.widget.TextView;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.IOException;
import java.io.InputStream;

public class InfoActivity extends AppCompatActivity {
    private static final String PREFS = "app_prefs";
    private static final String PREF_FIRST_RUN = "first_run";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_info);  // XML 연결!

        TextView textInfo = findViewById(R.id.textInfo);
        setBottomNavSelected(R.id.bottomNavInfo);
        findViewById(R.id.bottomNavHome).setOnClickListener(v -> {
            finish();
            overridePendingTransition(0, 0);
        });
        findViewById(R.id.bottomNavInfo).setOnClickListener(v -> setBottomNavSelected(R.id.bottomNavInfo));
        findViewById(R.id.bottomNavReset).setOnClickListener(v -> showResetOptions());

        try {
            InputStream is = getAssets().open("info.html");
            int size = is.available();
            byte[] buffer = new byte[size];
            is.read(buffer);
            is.close();
            String html = new String(buffer, "UTF-8");

            textInfo.setText(Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY));
        } catch (IOException e) {
            e.printStackTrace();
            textInfo.setText("안내문을 불러오지 못했습니다.");
        }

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
            Intent intent = new Intent(InfoActivity.this, MainActivity.class);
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
