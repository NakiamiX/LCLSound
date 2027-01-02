package com.lclsound.player.settings;

import android.content.Context;
import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import com.lclsound.player.PlaybackPrefs;
import com.lclsound.player.UiThemeSpec;
import com.lclsound.player.ui.SettingsDrawerController;

/**
 * Coordinates Settings drawer open/close animations, instant dismissal, and collapse reset.
 * View construction remains in SettingsDrawerViewBuilder.
 */
public final class SettingsDrawerHost {
    public interface Host {
        Context getContext();
        int dp(int value);
        SettingsDrawerController controller();
        FrameLayout settingsOverlay();
        LinearLayout settingsPanel();
        ScrollView settingsScroll();
        int getCurrentUiTheme();
        boolean isUiAnimationsEnabled();
        void closePlaylistDrawerInstant();
        void refreshSettingsOffsetUi();
        void refreshCoverMode();
        void refreshSettingsUpdateFooter();
        void updateOverlayPanelWidths();
        void applyDrawerBackdropBlur(boolean active);
        void syncDrawerBackdropBlur();
    }

    private final Host host;
    private boolean settingsClosing = false;

    public SettingsDrawerHost(Host host) {
        this.host = host;
    }

    public boolean isClosing() {
        return settingsClosing;
    }

    public void open(final View anchor) {
        host.controller().markOpen();
        host.closePlaylistDrawerInstant();
        host.refreshSettingsOffsetUi();
        host.refreshCoverMode();
        host.refreshSettingsUpdateFooter();
        host.updateOverlayPanelWidths();
        final FrameLayout settingsOverlay = host.settingsOverlay();
        final LinearLayout settingsPanel = host.settingsPanel();
        if (settingsOverlay == null) return;
        settingsClosing = false;
        settingsOverlay.animate().cancel();
        if (settingsPanel != null) settingsPanel.animate().cancel();
        settingsOverlay.setVisibility(View.VISIBLE);
        settingsOverlay.bringToFront();
        host.applyDrawerBackdropBlur(true);
        if (!host.isUiAnimationsEnabled() || settingsPanel == null) {
            settingsOverlay.setAlpha(1f);
            if (settingsPanel != null) {
                settingsPanel.setScaleX(1f);
                settingsPanel.setScaleY(1f);
                settingsPanel.setAlpha(1f);
            }
            return;
        }
        final Context ctx = host.getContext();
        final UiThemeSpec spec = UiThemeSpec.of(host.getCurrentUiTheme());
        boolean slideFromBottom = PlaybackPrefs.getRingStyle(ctx) != 0;
        if (slideFromBottom) {
            float startY = settingsPanel.getHeight() > 0
                    ? settingsPanel.getHeight()
                    : ctx.getResources().getDisplayMetrics().heightPixels * 0.85f;
            settingsOverlay.setAlpha(0f);
            settingsPanel.setScaleX(1f);
            settingsPanel.setScaleY(1f);
            settingsPanel.setTranslationY(startY);
            settingsPanel.setAlpha(0.72f);
            settingsOverlay.animate()
                    .alpha(1f)
                    .setDuration(320L)
                    .setInterpolator(new DecelerateInterpolator(2.0f))
                    .start();
            settingsPanel.animate()
                    .translationY(0f)
                    .alpha(1f)
                    .setDuration(320L)
                    .setInterpolator(new DecelerateInterpolator(2.3f))
                    .start();
        } else {
            settingsOverlay.setAlpha(0f);
            settingsPanel.setTranslationY(0f);
            settingsPanel.setAlpha(0f);
            settingsPanel.setScaleX(0.16f);
            settingsPanel.setScaleY(0.16f);
            settingsPanel.post(() -> {
                if (settingsOverlay.getVisibility() != View.VISIBLE) return;
                float pw = Math.max(1f, settingsPanel.getWidth());
                float ph = Math.max(1f, settingsPanel.getHeight());
                float pivotX = pw - host.dp(36);
                float pivotY = host.dp(30);
                if (anchor != null && anchor.getWidth() > 0 && anchor.getHeight() > 0) {
                    int[] aLoc = new int[2];
                    int[] pLoc = new int[2];
                    anchor.getLocationInWindow(aLoc);
                    settingsPanel.getLocationInWindow(pLoc);
                    pivotX = (aLoc[0] + anchor.getWidth() * 0.5f) - pLoc[0];
                    pivotY = (aLoc[1] + anchor.getHeight() * 0.5f) - pLoc[1];
                    pivotX = Math.max(0f, Math.min(pw, pivotX));
                    pivotY = Math.max(0f, Math.min(ph, pivotY));
                }
                settingsPanel.setPivotX(pivotX);
                settingsPanel.setPivotY(pivotY);
                settingsOverlay.animate()
                        .alpha(1f)
                        .setDuration(spec.motionStdMs)
                        .setInterpolator(new DecelerateInterpolator(2.0f))
                        .start();
                settingsPanel.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .alpha(1f)
                        .setDuration(spec.motionStdMs)
                        .setInterpolator(new DecelerateInterpolator(2.3f))
                        .start();
            });
        }
    }

    public void closeInstant() {
        settingsClosing = false;
        FrameLayout settingsOverlay = host.settingsOverlay();
        LinearLayout settingsPanel = host.settingsPanel();
        if (settingsOverlay != null) {
            settingsOverlay.animate().cancel();
            settingsOverlay.setAlpha(1f);
            settingsOverlay.setVisibility(View.GONE);
        }
        if (settingsPanel != null) {
            settingsPanel.animate().cancel();
            settingsPanel.setTranslationY(0f);
            settingsPanel.setScaleX(1f);
            settingsPanel.setScaleY(1f);
            settingsPanel.setAlpha(1f);
        }
        resetCollapsedState();
    }

    public void close() {
        host.controller().markClosed();
        final FrameLayout settingsOverlay = host.settingsOverlay();
        final LinearLayout settingsPanel = host.settingsPanel();
        if (settingsOverlay == null || settingsOverlay.getVisibility() != View.VISIBLE) {
            host.syncDrawerBackdropBlur();
            return;
        }
        if (!host.isUiAnimationsEnabled() || settingsPanel == null) {
            closeInstant();
            host.syncDrawerBackdropBlur();
            return;
        }
        if (settingsClosing) return;
        settingsClosing = true;
        final Context ctx = host.getContext();
        final UiThemeSpec spec = UiThemeSpec.of(host.getCurrentUiTheme());
        settingsOverlay.animate().cancel();
        settingsPanel.animate().cancel();
        settingsOverlay.animate()
                .alpha(0f)
                .setDuration(spec.motionFastMs)
                .setInterpolator(new AccelerateInterpolator(1.6f))
                .start();
        boolean slideDown = PlaybackPrefs.getRingStyle(ctx) != 0;
        Runnable endAction = () -> {
            settingsClosing = false;
            settingsOverlay.setVisibility(View.GONE);
            settingsOverlay.setAlpha(1f);
            settingsPanel.setTranslationY(0f);
            settingsPanel.setScaleX(1f);
            settingsPanel.setScaleY(1f);
            settingsPanel.setAlpha(1f);
            resetCollapsedState();
            host.syncDrawerBackdropBlur();
        };
        if (slideDown) {
            float endY = settingsPanel.getHeight() > 0
                    ? settingsPanel.getHeight()
                    : ctx.getResources().getDisplayMetrics().heightPixels * 0.85f;
            settingsPanel.animate()
                    .translationY(endY)
                    .alpha(0.55f)
                    .setDuration(220L)
                    .setInterpolator(new AccelerateInterpolator(1.6f))
                    .withEndAction(endAction)
                    .start();
        } else {
            settingsPanel.animate()
                    .scaleX(0.16f)
                    .scaleY(0.16f)
                    .alpha(0f)
                    .setDuration(spec.motionFastMs)
                    .setInterpolator(new AccelerateInterpolator(1.6f))
                    .withEndAction(endAction)
                    .start();
        }
    }

    public void resetCollapsedState() {
        host.controller().resetAllCollapsed();
        ScrollView settingsScroll = host.settingsScroll();
        if (settingsScroll != null) {
            settingsScroll.scrollTo(0, 0);
        }
    }
}
