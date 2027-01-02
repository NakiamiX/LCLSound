package com.lclsound.player.ui;

import android.graphics.Color;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import com.lclsound.player.EvaThemeViews;
import com.lclsound.player.PlayerService;
import com.lclsound.player.ZhConverter;

import java.util.Locale;

/**
 * Pure UI binder for sleep-timer status text, mini badge, sector header, and mode buttons.
 */
public final class SleepTimerUiHelper {
    public interface Host {
        int dp(int value);
        int dp(float value);
        int sleepMode();
        boolean isSleepFadeActive();
        long sleepRemainingMs();
        boolean isSleepPanelExpanded();
        int getLastSleepStyleBucket();
        void setLastSleepStyleBucket(int bucket);
        int getUnitNeutralStrokeColor();
        void refreshOptionGroup(Button[] buttons, int activeIdx);
    }

    private SleepTimerUiHelper() {}

    public static void update(MainUiRefs refs, Host host) {
        int mode = host.sleepMode();
        boolean active = mode != PlayerService.SLEEP_OFF;
        boolean fading = active && mode != PlayerService.SLEEP_END_OF_TRACK && host.isSleepFadeActive();
        int styleBucket = !active ? 0 : (fading ? 2 : 1);
        int activeAccent = fading ? EvaThemeViews.COLOR_EMERGENCY_RED : EvaThemeViews.COLOR_AMBER;

        TextView sleepStatusView = refs.sleepStatusView;
        TextView sleepMiniBadge = refs.sleepMiniBadge;
        String shortState;
        if (mode == PlayerService.SLEEP_END_OF_TRACK) {
            shortState = "末曲終止";
            if (sleepStatusView != null) {
                sleepStatusView.setText("活動限界 // 當前信號結束後終止");
                sleepStatusView.setTextColor(EvaThemeViews.COLOR_AMBER);
            }
            if (sleepMiniBadge != null) {
                sleepMiniBadge.setText("末曲終止");
                sleepMiniBadge.setTextColor(EvaThemeViews.COLOR_AMBER);
                sleepMiniBadge.setVisibility(View.VISIBLE);
            }
        } else if (active) {
            long sec = Math.max(0L, host.sleepRemainingMs() / 1000L);
            String mmss = String.format(Locale.US, "%02d:%02d", sec / 60L, sec % 60L);
            if (fading) {
                shortState = "淡出 " + mmss;
                if (sleepStatusView != null) {
                    sleepStatusView.setText("終段淡出 // " + mmss);
                    sleepStatusView.setTextColor(EvaThemeViews.COLOR_EMERGENCY_RED);
                }
                if (sleepMiniBadge != null) {
                    sleepMiniBadge.setText("淡出 " + mmss);
                    sleepMiniBadge.setTextColor(EvaThemeViews.COLOR_EMERGENCY_RED);
                    sleepMiniBadge.setVisibility(View.VISIBLE);
                }
            } else {
                shortState = mmss;
                if (sleepStatusView != null) {
                    sleepStatusView.setText("活動限界 // 剩餘 " + mmss + "（終段 5s 淡出）");
                    sleepStatusView.setTextColor(EvaThemeViews.COLOR_AMBER);
                }
                if (sleepMiniBadge != null) {
                    ZhConverter.setText(sleepMiniBadge, "限界 " + mmss);
                    sleepMiniBadge.setTextColor(EvaThemeViews.COLOR_AMBER);
                    sleepMiniBadge.setVisibility(View.VISIBLE);
                }
            }
        } else {
            shortState = "待機中";
            if (sleepStatusView != null) {
                ZhConverter.setText(sleepStatusView, "狀態 // 協議待機中");
                sleepStatusView.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
            }
            if (sleepMiniBadge != null) sleepMiniBadge.setVisibility(View.GONE);
        }

        boolean expanded = host.isSleepPanelExpanded();
        if (refs.sleepHeadTitle != null) {
            ZhConverter.setText(refs.sleepHeadTitle, (expanded ? "▾ " : "▸ ") + "SECTOR 04 // 活動限界 · 定時休眠");
            refs.sleepHeadTitle.setTextColor(active ? activeAccent : Color.rgb(214, 158, 72));
        }
        if (refs.sleepHeadSummary != null) {
            ZhConverter.setText(refs.sleepHeadSummary, shortState + (expanded ? " · 收起 ▴" : " · 展開 ▾"));
            refs.sleepHeadSummary.setTextColor(active
                    ? activeAccent
                    : (expanded ? Color.rgb(234, 186, 102) : Color.rgb(154, 148, 184)));
        }
        if (styleBucket != host.getLastSleepStyleBucket()) {
            host.setLastSleepStyleBucket(styleBucket);
            if (refs.sleepHeadView != null) {
                if (styleBucket == 2) {
                    refs.sleepHeadView.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                            Color.argb(145, 54, 18, 22), Color.argb(215, 236, 48, 56), host.dp(6), host.dp(1.2f)));
                } else if (styleBucket == 1) {
                    refs.sleepHeadView.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                            Color.argb(135, 36, 24, 12), Color.argb(190, 245, 166, 35), host.dp(6), host.dp(1.15f)));
                } else {
                    refs.sleepHeadView.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                            Color.argb(95, 0, 0, 0), host.getUnitNeutralStrokeColor(), host.dp(6), host.dp(1.05f)));
                }
            }
            if (sleepMiniBadge != null) {
                if (styleBucket == 2) {
                    sleepMiniBadge.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                            Color.argb(175, 58, 16, 20), Color.argb(225, 236, 48, 56), host.dp(4), host.dp(1.0f)));
                } else if (styleBucket == 1) {
                    sleepMiniBadge.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                            Color.argb(150, 42, 28, 10), Color.argb(190, 255, 176, 48), host.dp(4), host.dp(0.9f)));
                }
            }
        }
        if (refs.sleepModeBtns != null && refs.sleepModeBtns.length == 5) {
            int activeIdx = 0;
            if (mode == PlayerService.SLEEP_15M) activeIdx = 1;
            else if (mode == PlayerService.SLEEP_30M) activeIdx = 2;
            else if (mode == PlayerService.SLEEP_60M) activeIdx = 3;
            else if (mode == PlayerService.SLEEP_END_OF_TRACK) activeIdx = 4;
            host.refreshOptionGroup(refs.sleepModeBtns, activeIdx);
        }
    }
}
