package com.lclsound.player.ui;

import com.lclsound.player.MagiHudBackgroundView;
import com.lclsound.player.LclSyncTurntableView;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import com.lclsound.player.BuildConfig;
import com.lclsound.player.EvaThemeViews;
import com.lclsound.player.PlaybackPrefs;
import com.lclsound.player.UiThemeSpec;

/**
 * Applies active EVA unit theme colors, ring styles, button drawables, and drawer panel chrome.
 */
public final class ThemeApplier {
    public interface Host {
        Context getUiContext();
        int dp(int value);
        float dpFloat(float value);
        boolean isPortraitUi();
        void setCurrentUiTheme(int themeId);
        void setHudLayerUiTheme(int themeId);
        int activeDrawerTab();
        int getUnitAccentSoftTextColor();
        Drawable makeThemeButtonBg(int fillColor, int strokeColor, float strokeDp);
        Drawable makeDrawerChamferBg(boolean active);
        void updateNervBadgeDrawable();
        void applyEvaSeekBarStyle(SeekBar bar);
        void applySearchBarTheme();
        void onPostThemeApplied();
    }

    private ThemeApplier() {}

    public static void apply(MainUiRefs refs, Host host) {
        Context ctx = host.getUiContext();
        int themeId = PlaybackPrefs.getUiTheme(ctx);
        host.setCurrentUiTheme(themeId);
        UiThemeSpec spec = UiThemeSpec.of(themeId);
        boolean isUnit02 = (themeId == UiThemeSpec.ID_UNIT_02);
        boolean isUnit00 = (themeId == UiThemeSpec.ID_UNIT_00);

        MagiHudBackgroundView hudBg = refs.hudBg;
        if (hudBg != null) hudBg.setThemeMode(themeId);
        if (Build.VERSION.SDK_INT >= 21) {
            TextView title = refs.trackTitleView;
            TextView sub = refs.trackSubView;
            if (title != null) title.setLetterSpacing(spec.titleLetterSpacing);
            if (sub != null) sub.setLetterSpacing(spec.subtitleLetterSpacing);
        }
        LclSyncTurntableView discView = refs.discView;
        if (discView != null) discView.setThemeMode(themeId);
        host.setHudLayerUiTheme(themeId);
        host.updateNervBadgeDrawable();

        TextView btnGear = refs.btnGear;
        if (btnGear != null) {
            btnGear.setVisibility(View.GONE);
            btnGear.setText("[ SYS ]");
            btnGear.setTextSize(9.5f);
            btnGear.setTextColor(Color.rgb(196, 190, 224));
            btnGear.setTypeface(Typeface.MONOSPACE);
            btnGear.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                    Color.rgb(16, 14, 28), Color.rgb(74, 46, 136), host.dp(4), host.dp(1)));
        }
        SeekBar seekBar = refs.seekBar;
        if (seekBar != null) host.applyEvaSeekBarStyle(seekBar);

        boolean useGlass = hudBg != null && hudBg.hasActiveAmbientBlur();
        boolean emgNow = PlaybackPrefs.isCombatMode(ctx) || PlaybackPrefs.isEmergencyStripes(ctx);
        int unitAccent = spec.primary;
        int accent = emgNow ? EvaThemeViews.COLOR_EMERGENCY_RED : unitAccent;
        int fillMuted = useGlass
                ? (isUnit02 ? Color.argb(130, 22, 9, 11) : (isUnit00 ? Color.argb(122, 7, 18, 30) : Color.argb(115, 10, 10, 18)))
                : (isUnit02 ? Color.rgb(24, 10, 12) : (isUnit00 ? Color.rgb(8, 20, 34) : Color.rgb(14, 12, 24)));
        int strokeMuted = useGlass
                ? Color.argb(185, Color.red(accent), Color.green(accent), Color.blue(accent))
                : (isUnit02 ? Color.argb(190, 255, 59, 48)
                : (isUnit00 ? Color.argb(175, 56, 189, 248) : Color.argb(175, 132, 86, 224)));
        if (btnGear != null && useGlass) {
            btnGear.setBackground(new EvaThemeViews.ChamferButtonDrawable(fillMuted, strokeMuted, host.dp(4), host.dp(1)));
        }
        int ringStyle = PlaybackPrefs.getRingStyle(ctx);
        if (discView != null) discView.setRingStyle(ringStyle);
        if (hudBg != null) hudBg.setRingStyle(ringStyle);

        float uiDp = ctx.getResources().getDisplayMetrics().density;
        Button btnFavorites = refs.btnFavorites;
        Button btnPlaylist = refs.btnPlaylist;
        Button btnPrev = refs.btnPrev;
        Button btnNext = refs.btnNext;
        Button btnMode = refs.btnMode;
        Button btnPlay = refs.btnPlay;
        if (ringStyle != 0) {
            if (btnFavorites != null) btnFavorites.setBackground(EvaThemeViews.makeRingMatchedButtonDrawable(ringStyle, accent, uiDp, false));
            if (btnPlaylist != null) btnPlaylist.setBackground(EvaThemeViews.makeRingMatchedButtonDrawable(ringStyle, accent, uiDp, false));
            if (btnPrev != null) btnPrev.setBackground(EvaThemeViews.makeRingMatchedButtonDrawable(ringStyle, accent, uiDp, false));
            if (btnNext != null) btnNext.setBackground(EvaThemeViews.makeRingMatchedButtonDrawable(ringStyle, accent, uiDp, false));
            if (btnMode != null) btnMode.setBackground(EvaThemeViews.makeRingMatchedButtonDrawable(ringStyle, accent, uiDp, false));
            if (btnPlay != null) btnPlay.setBackground(EvaThemeViews.makeRingMatchedButtonDrawable(
                    ringStyle, PlaybackPrefs.isCombatMode(ctx) ? EvaThemeViews.COLOR_EMERGENCY_RED : accent, uiDp, true));
        } else {
            if (btnFavorites != null) btnFavorites.setBackground(host.makeThemeButtonBg(fillMuted, strokeMuted, 1.4f));
            if (btnPlaylist != null) btnPlaylist.setBackground(host.makeThemeButtonBg(fillMuted, strokeMuted, 1.4f));
            if (btnPrev != null) btnPrev.setBackground(host.makeThemeButtonBg(fillMuted, strokeMuted, 1.3f));
            if (btnNext != null) btnNext.setBackground(host.makeThemeButtonBg(fillMuted, strokeMuted, 1.3f));
            if (btnMode != null) btnMode.setBackground(host.makeThemeButtonBg(fillMuted, strokeMuted, 1.3f));
            if (btnPlay != null) {
                int playFill = useGlass
                        ? Color.argb(148, Color.red(accent) / 5, Color.green(accent) / 5, Color.blue(accent) / 5)
                        : Color.rgb(28, 18, 52);
                btnPlay.setBackground(spec.roundPlayButton
                        ? EvaThemeViews.makeCircularGlowButton(playFill, accent, host.dp(2))
                        : EvaThemeViews.makeOctagonButtonDrawable(playFill, accent, host.dp(2)));
            }
        }
        int panelFill = spec.panelFill;
        int panelStroke = spec.panelStroke;
        boolean glassBoost = !BuildConfig.HAS_CAR_LITE_MODE;
        float chamferPx = host.dp(spec.panelChamferDp);
        float strokePx = host.dpFloat(spec.panelStrokeDp);

        View nervLogoView = refs.nervLogoView;
        if (nervLogoView != null) {
            nervLogoView.setVisibility(View.GONE);
            nervLogoView.setBackground(null);
            nervLogoView.setPadding(0, 0, 0, 0);
        }
        LinearLayout settingsPanel = refs.settingsPanel;
        if (settingsPanel != null) {
            settingsPanel.setBackground(EvaThemeViews.makeRingMatchedDrawerDrawable(
                    ringStyle, panelFill, panelStroke, accent, chamferPx, strokePx, uiDp, glassBoost, false));
        }
        LinearLayout plPanel = refs.plPanel;
        if (plPanel != null) {
            plPanel.setBackground(EvaThemeViews.makeRingMatchedDrawerDrawable(
                    ringStyle, panelFill, panelStroke, accent, chamferPx, strokePx, uiDp, glassBoost, host.isPortraitUi()));
        }
        View bottomDockBar = refs.bottomDockBar;
        if (bottomDockBar != null) {
            bottomDockBar.setBackgroundColor(Color.TRANSPARENT);
        }
        int activeTab = host.activeDrawerTab();
        int softAccent = host.getUnitAccentSoftTextColor();
        Button tabQueueBtn = refs.tabQueueBtn;
        Button tabFavBtn = refs.tabFavBtn;
        Button tabLibBtn = refs.tabLibBtn;
        if (tabQueueBtn != null) {
            tabQueueBtn.setBackground(host.makeDrawerChamferBg(activeTab == 0));
            tabQueueBtn.setTextColor(activeTab == 0 ? softAccent : Color.rgb(214, 210, 234));
        }
        if (tabFavBtn != null) {
            tabFavBtn.setBackground(host.makeDrawerChamferBg(activeTab == 1));
            tabFavBtn.setTextColor(activeTab == 1 ? softAccent : Color.rgb(214, 210, 234));
        }
        if (tabLibBtn != null) {
            tabLibBtn.setBackground(host.makeDrawerChamferBg(activeTab == 2));
            tabLibBtn.setTextColor(activeTab == 2 ? softAccent : Color.rgb(214, 210, 234));
        }
        View drawerPanel = refs.drawerPanel;
        if (drawerPanel != null) {
            if (ringStyle != 0) {
                drawerPanel.setBackgroundColor(Color.TRANSPARENT);
            } else {
                drawerPanel.setBackground(new EvaThemeViews.ChamferButtonDrawable(panelFill, panelStroke, host.dp(8), host.dpFloat(1.2f), false));
            }
        }
        host.applySearchBarTheme();
        host.onPostThemeApplied();
    }
}
