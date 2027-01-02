package com.lclsound.player.update;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.lclsound.player.AppUpdateManager;
import com.lclsound.player.EvaThemeViews;
import com.lclsound.player.PlaybackPrefs;
import com.lclsound.player.ZhConverter;

/**
 * Coordinates silent update checks and Settings update-footer badge UI state.
 * Download, verification, and installation stay strictly in AppUpdateManager.
 */
public final class UpdateUiCoordinator {
    public interface Host {
        Context getContext();
        boolean isDestroyed();
        String getBaseVersionName();
        AppUpdateManager.UpdateInfo getCachedUpdateInfo();
        void setCachedUpdateInfo(AppUpdateManager.UpdateInfo info);
        boolean isUpdateCheckingUi();
        boolean isUpdateTrioArmed();
        TextView updateVerTitleView();
        TextView updateNewBadgeView();
        TextView updateBadgeLabelView();
        ImageView updateBadgeImgView();
    }

    private final Host host;
    private ObjectAnimator updateBadgePulseAnimator;

    public UpdateUiCoordinator(Host host) {
        this.host = host;
    }

    public void scheduleSilentUpdateCheck() {
        AppUpdateManager.checkForUpdates(host.getContext(), false, new AppUpdateManager.CheckCallback() {
            @Override public void onUpdateAvailable(AppUpdateManager.UpdateInfo info) {
                if (host.isDestroyed()) return;
                host.setCachedUpdateInfo(info);
                refreshSettingsUpdateFooter();
            }
            @Override public void onNoUpdate(String currentVersion) {}
            @Override public void onError(String message) {}
        });
    }

    public void refreshSettingsUpdateFooter() {
        TextView titleView = host.updateVerTitleView();
        if (titleView != null) {
            titleView.setText("LCL Sound " + host.getBaseVersionName());
        }
        AppUpdateManager.UpdateInfo info = host.getCachedUpdateInfo();
        TextView newBadge = host.updateNewBadgeView();
        if (newBadge != null) {
            newBadge.setTextColor(Color.rgb(255, 191, 0));
            newBadge.setVisibility(info != null ? View.VISIBLE : View.GONE);
        }
        TextView badgeLabel = host.updateBadgeLabelView();
        if (badgeLabel != null) {
            if (host.isUpdateCheckingUi()) {
                badgeLabel.setText(ZhConverter.tr("檢查版本中..."));
                badgeLabel.setTextColor(EvaThemeViews.COLOR_GREEN);
            } else if (info != null && host.isUpdateTrioArmed()) {
                badgeLabel.setText(ZhConverter.tr("觸控更新 // " + info.tagName));
                badgeLabel.setTextColor(EvaThemeViews.COLOR_EMERGENCY_RED);
            } else if (info != null) {
                badgeLabel.setText(ZhConverter.tr("發現新版 // " + info.tagName));
                badgeLabel.setTextColor(EvaThemeViews.COLOR_GREEN);
            } else {
                badgeLabel.setText("ICON ARCHIVE");
                badgeLabel.setTextColor(EvaThemeViews.COLOR_AMBER);
            }
        }
        ImageView badgeImg = host.updateBadgeImgView();
        if (badgeImg != null) {
            if (info != null && host.isUpdateTrioArmed() && PlaybackPrefs.isAnimationsEnabled(host.getContext())) {
                if (updateBadgePulseAnimator == null) {
                    updateBadgePulseAnimator = ObjectAnimator.ofFloat(badgeImg, "alpha", 1f, 0.58f);
                    updateBadgePulseAnimator.setDuration(680L);
                    updateBadgePulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
                    updateBadgePulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
                }
                if (!updateBadgePulseAnimator.isRunning()) updateBadgePulseAnimator.start();
            } else {
                if (updateBadgePulseAnimator != null) {
                    updateBadgePulseAnimator.cancel();
                }
                badgeImg.setAlpha(1f);
            }
        }
    }

    public void cancelAnimations() {
        if (updateBadgePulseAnimator != null) {
            updateBadgePulseAnimator.cancel();
            updateBadgePulseAnimator = null;
        }
    }
}
