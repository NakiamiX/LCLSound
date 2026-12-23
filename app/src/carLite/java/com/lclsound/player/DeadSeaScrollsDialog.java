package com.lclsound.player;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;

/**
 * Lightweight carLite stub replacing DeadSeaScrollsDialog.
 * Excludes all archive UI and magi_archive.json while preserving plain-text log inspection.
 */
public final class DeadSeaScrollsDialog {
    private DeadSeaScrollsDialog() {}

    public static void onOrientationChanged(final Activity activity, final boolean isPortrait) {
        // No-op in carLite edition.
    }

    public static void show(final Activity activity, final boolean isPortrait, final File logFile) {
        if (activity == null || activity.isFinishing()) return;
        StringBuilder sb = new StringBuilder();
        if (logFile == null || !logFile.exists() || logFile.length() == 0) {
            sb.append(ZhConverter.tr("運行日誌目前為空（車機精簡版不含死海文書卷宗）"));
        } else {
            try (BufferedReader br = new BufferedReader(new FileReader(logFile))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line).append('\n');
                }
            } catch (Exception e) {
                sb.append(ZhConverter.tr("讀取運行日誌失敗：")).append(e.getClass().getSimpleName());
            }
        }
        TextView tv = new TextView(activity);
        tv.setText(sb.toString());
        tv.setTextSize(11f);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextColor(Color.rgb(220, 228, 240));
        tv.setPadding(28, 20, 28, 20);
        ScrollView sv = new ScrollView(activity);
        sv.setBackgroundColor(Color.rgb(16, 18, 26));
        sv.addView(tv);
        new AlertDialog.Builder(activity)
                .setTitle(ZhConverter.tr("LCL Sound 運行記錄（車機精簡版）"))
                .setView(sv)
                .setPositiveButton(ZhConverter.tr("關閉"), null)
                .show();
    }
}
