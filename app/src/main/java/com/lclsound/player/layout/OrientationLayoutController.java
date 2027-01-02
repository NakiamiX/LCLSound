package com.lclsound.player.layout;

import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import com.lclsound.player.PlaybackPrefs;

/**
 * Coordinates responsive overlay panel widths and immersive/edge-to-edge system bar flags.
 * Touch routing (dispatchTouchEvent) and EvaThemeViews drawing remain untouched.
 */
public final class OrientationLayoutController {
    public interface Host {
        Context getContext();
        Window getWindow();
        int dp(int value);
        boolean isLowResCarHeadUnit();
        FrameLayout rootFrame();
        LinearLayout plPanel();
        FrameLayout playlistOverlay();
        LinearLayout settingsPanel();
        FrameLayout settingsOverlay();
    }

    private final Host host;

    public OrientationLayoutController(Host host) {
        this.host = host;
    }

    public void updateOverlayPanelWidths(boolean portrait) {
        updateOverlayPanelWidths(portrait, 0);
    }

    public void updateOverlayPanelWidths(boolean portrait, int widthOverridePx) {
        FrameLayout rootFrame = host.rootFrame();
        Context ctx = host.getContext();
        int screenW = widthOverridePx > 0
                ? widthOverridePx
                : ((rootFrame != null && rootFrame.getWidth() > 0)
                        ? rootFrame.getWidth()
                        : ctx.getResources().getDisplayMetrics().widthPixels);
        if (screenW <= 0) return;
        boolean carWide = !portrait && host.isLowResCarHeadUnit();
        int maxAllowedW = Math.round(screenW * 0.94f);
        int sideW = portrait ? Math.min(host.dp(560), Math.round(screenW * 0.90f))
                : (carWide ? Math.min(host.dp(500), Math.round(screenW * 0.62f))
                : Math.min(host.dp(460), Math.round(screenW * 0.56f)));
        int setW = portrait ? Math.min(host.dp(560), Math.max(host.dp(300), screenW - host.dp(24)))
                : (carWide ? Math.min(host.dp(560), Math.round(screenW * 0.68f))
                : Math.min(host.dp(500), Math.round(screenW * 0.60f)));
        sideW = Math.min(sideW, maxAllowedW);
        setW = Math.min(setW, maxAllowedW);

        LinearLayout plPanel = host.plPanel();
        FrameLayout playlistOverlay = host.playlistOverlay();
        if (plPanel != null && plPanel.getLayoutParams() instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams plp = (FrameLayout.LayoutParams) plPanel.getLayoutParams();
            int wantG = portrait ? (Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM) : Gravity.RIGHT;
            int wantW = portrait ? setW : sideW;
            int wantT = portrait ? host.dp(14) : 0;
            int wantB = portrait ? host.dp(14) : 0;
            boolean pChanged = false;
            if (plp.width != wantW) { plp.width = wantW; pChanged = true; }
            if (plp.gravity != wantG) { plp.gravity = wantG; pChanged = true; }
            if (plp.topMargin != wantT || plp.bottomMargin != wantB) {
                plp.topMargin = wantT;
                plp.bottomMargin = wantB;
                pChanged = true;
            }
            if (pChanged) {
                plPanel.setLayoutParams(plp);
            }
            if (playlistOverlay != null && playlistOverlay.getVisibility() == View.VISIBLE) {
                plPanel.setTranslationX(0f);
            }
        }

        LinearLayout settingsPanel = host.settingsPanel();
        FrameLayout settingsOverlay = host.settingsOverlay();
        if (settingsPanel != null && settingsPanel.getLayoutParams() instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams slp = (FrameLayout.LayoutParams) settingsPanel.getLayoutParams();
            int wantGravity = portrait ? Gravity.CENTER_HORIZONTAL : Gravity.RIGHT;
            int wantVPad = portrait ? host.dp(14) : 0;
            boolean changed = false;
            if (slp.width != setW) { slp.width = setW; changed = true; }
            if (slp.gravity != wantGravity) { slp.gravity = wantGravity; changed = true; }
            if (slp.topMargin != wantVPad || slp.bottomMargin != wantVPad) {
                slp.topMargin = wantVPad;
                slp.bottomMargin = wantVPad;
                changed = true;
            }
            if (changed) {
                settingsPanel.setLayoutParams(slp);
            }
            if (settingsOverlay != null && settingsOverlay.getVisibility() == View.VISIBLE) {
                settingsPanel.setTranslationX(0f);
            }
        }
    }

    public void applySystemBarsPreference() {
        Context ctx = host.getContext();
        Window window = host.getWindow();
        if (window == null) return;
        boolean show = PlaybackPrefs.isShowStatusBar(ctx);
        View decor = window.getDecorView();
        FrameLayout rootFrame = host.rootFrame();
        if (rootFrame != null) {
            rootFrame.setPadding(0, 0, 0, 0);
        }
        if (Build.VERSION.SDK_INT >= 21) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                    | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(Color.TRANSPARENT);
        }
        if (Build.VERSION.SDK_INT >= 29) {
            window.setNavigationBarContrastEnforced(false);
            window.setStatusBarContrastEnforced(false);
        }
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = window.getAttributes();
            if (lp.layoutInDisplayCutoutMode != WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES) {
                lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                window.setAttributes(lp);
            }
        }
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
        }
        if (show) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            decor.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            decor.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
        if (Build.VERSION.SDK_INT >= 20 && rootFrame != null) {
            rootFrame.requestApplyInsets();
        }
    }
}
