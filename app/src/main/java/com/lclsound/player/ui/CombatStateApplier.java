package com.lclsound.player.ui;

import com.lclsound.player.MagiHudBackgroundView;
import com.lclsound.player.LclSyncTurntableView;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import com.lclsound.player.EvaThemeViews;
import com.lclsound.player.LyricLine;
import com.lclsound.player.PlaybackPrefs;
import com.lclsound.player.ZhConverter;

import java.util.List;

/**
 * Applies combat / emergency visual state across HUD background, turntable, controls,
 * lyrics container, and active sweep animation.
 */
public final class CombatStateApplier {
    public interface Host {
        Context getContext();
        int dp(int v);
        float hudText(float baseSp);
        void refreshUiRuntimeFlags();
        boolean uiCombatModeCached();
        boolean uiAnimationsEnabledCached();
        int currentUiTheme();
        boolean isPortraitUi();
        boolean isCompactSplitUi();
        boolean isUltraShortSplitUi();
        boolean portraitLyricsExpanded();
        String currentEggQuoteText();
        void setHudLayerCombatAndPortrait(boolean combatExpand, boolean portraitFull);
        Drawable makeThemeButtonBg(int fillColor, int strokeColor, float strokeDp);
        void applyEvaSeekBarStyle(SeekBar bar);
        void refreshLyricTextSizes();
        void refreshActiveLyricStyle();
        boolean combatStateInitialized();
        boolean lastCombatState();
        void setCombatStateSnapshot(boolean combat);
        List<LyricLine> currentLyrics();
        int lastLyricIndex();
        int getSvcPosition();
        int svcDurationMs();
        boolean svcPlaying();
        int getUnitLyricSweepColor(boolean combat);
    }

    private CombatStateApplier() {}

    public static void apply(final MainUiRefs refs, final Host host) {
        final Context ctx = host.getContext();
        host.refreshUiRuntimeFlags();
        final boolean combat = host.uiCombatModeCached();
        final boolean emergency = combat || PlaybackPrefs.isEmergencyStripes(ctx);
        final int currentUiTheme = host.currentUiTheme();
        final boolean isUnit02 = (currentUiTheme == EvaThemeViews.THEME_UNIT_02);
        final boolean isUnit00 = (currentUiTheme == EvaThemeViews.THEME_UNIT_00);
        final boolean animCached = host.uiAnimationsEnabledCached();
        final boolean portrait = host.isPortraitUi();
        final boolean compactSplit = host.isCompactSplitUi();
        final boolean ultraShort = host.isUltraShortSplitUi();

        final MagiHudBackgroundView hudBg = refs.hudBg;
        final LclSyncTurntableView discView = refs.discView;
        if (hudBg != null) {
            hudBg.setAnimationsEnabled(animCached);
            hudBg.setAmbientStyle(PlaybackPrefs.getAmbientStyle(ctx));
            hudBg.setAmbientBlurEnabled(PlaybackPrefs.isAmbientBlurEnabled(ctx));
            hudBg.setEmergencyMode(emergency);
            if (discView != null) discView.setEmergencyMode(emergency);
        }

        Button btnCombat = refs.btnCombat;
        Button btnPlay = refs.btnPlay;
        if (btnCombat != null) {
            boolean useGlassC = hudBg != null && hudBg.hasActiveAmbientBlur();
            int cUnit = isUnit02 ? EvaThemeViews.COLOR_UNIT02_PRIMARY
                    : (isUnit00 ? EvaThemeViews.COLOR_UNIT00_PRIMARY : EvaThemeViews.COLOR_PURPLE);
            int cAcc = (isUnit02 || isUnit00) ? cUnit : (useGlassC ? hudBg.getAmbientAccentColor() : cUnit);
            int fill = combat
                    ? Color.rgb(72, 22, 24)
                    : (useGlassC
                        ? (isUnit02 ? Color.argb(130, 22, 9, 11) : (isUnit00 ? Color.argb(122, 7, 18, 30) : Color.argb(115, 10, 10, 18)))
                        : (isUnit02 ? Color.rgb(24, 10, 12) : (isUnit00 ? Color.rgb(8, 20, 34) : Color.rgb(14, 18, 24))));
            int stroke = combat
                    ? EvaThemeViews.COLOR_EMERGENCY_RED
                    : ((isUnit02 || isUnit00) ? Color.argb(185, Color.red(cAcc), Color.green(cAcc), Color.blue(cAcc))
                        : (useGlassC ? Color.argb(185, Color.red(cAcc), Color.green(cAcc), Color.blue(cAcc))
                                     : Color.argb(175, 132, 86, 224)));
            int ringStyle = PlaybackPrefs.getRingStyle(ctx);
            float uiDp = ctx.getResources().getDisplayMetrics().density;
            if (ringStyle != 0) {
                btnCombat.setBackground(EvaThemeViews.makeRingMatchedButtonDrawable(
                        ringStyle, combat ? EvaThemeViews.COLOR_EMERGENCY_RED : cAcc, uiDp, false));
            } else {
                btnCombat.setBackground(host.makeThemeButtonBg(fill, stroke, 1.5f));
            }
            btnCombat.setTextColor(combat ? EvaThemeViews.COLOR_AMBER : Color.WHITE);
            ZhConverter.setText(btnCombat, combat ? "⚠ 暴走模式" : "◉ 通常待機");
            if (btnPlay != null && ringStyle != 0) {
                btnPlay.setBackground(EvaThemeViews.makeRingMatchedButtonDrawable(
                        ringStyle, combat ? EvaThemeViews.COLOR_EMERGENCY_RED : cAcc, uiDp, true));
            }
        }
        View specPillsRow = refs.specPillsRow;
        if (specPillsRow != null) specPillsRow.setVisibility(View.GONE);
        TextView specInlineView = refs.specInlineView;
        if (specInlineView != null) specInlineView.setVisibility(View.GONE);

        TextView trackTitleView = refs.trackTitleView;
        if (trackTitleView != null) {
            trackTitleView.setGravity(Gravity.CENTER);
            if (!portrait) {
                trackTitleView.setTextSize(compactSplit ? 16.5f : 24);
                trackTitleView.setPadding(host.dp(6), host.dp(2), host.dp(6), host.dp(2));
            } else {
                trackTitleView.setTextSize(compactSplit ? 17f : 22);
                trackTitleView.setPadding(host.dp(6), host.dp(2), host.dp(6), host.dp(2));
            }
        }
        TextView trackSubView = refs.trackSubView;
        if (trackSubView != null) {
            trackSubView.setGravity(Gravity.CENTER);
            if (!portrait) {
                trackSubView.setTextSize(compactSplit ? 11f : 14);
                trackSubView.setPadding(host.dp(6), host.dp(4), host.dp(6), host.dp(4));
            } else {
                trackSubView.setTextSize(compactSplit ? 11f : host.hudText(12));
                trackSubView.setPadding(host.dp(6), host.dp(4), host.dp(6), host.dp(6));
            }
        }
        TextView lyricStatusView = refs.lyricStatusView;
        if (lyricStatusView != null) {
            boolean showStatus = !combat && PlaybackPrefs.isShowLyricStatus(ctx);
            lyricStatusView.setVisibility(showStatus ? View.VISIBLE : View.GONE);
            ImageView mainFavBtn = refs.mainFavBtn;
            if (mainFavBtn != null) mainFavBtn.setVisibility(View.VISIBLE);
            lyricStatusView.setGravity(Gravity.CENTER);
            LinearLayout lyricStatusRow = refs.lyricStatusRow;
            if (lyricStatusRow != null) lyricStatusRow.setGravity(Gravity.CENTER);
            lyricStatusView.setPadding(0, 0, 0, 0);
        }
        boolean expandCombatLyrics = combat && !portrait;
        boolean portraitFull = portrait && host.portraitLyricsExpanded();
        if (hudBg != null) {
            boolean listPage = (PlaybackPrefs.getRightPanelPage(ctx) == 1);
            hudBg.setHideMidDivider(expandCombatLyrics || ultraShort || listPage);
        }
        host.setHudLayerCombatAndPortrait(expandCombatLyrics, portraitFull);

        View discTapZone = refs.discTapZone;
        if (discTapZone != null) discTapZone.setVisibility(portraitFull ? View.GONE : View.VISIBLE);

        TextView eggQuoteView = refs.eggQuoteView;
        if (eggQuoteView != null) {
            String quote = host.currentEggQuoteText();
            boolean showEq = !portraitFull && !host.portraitLyricsExpanded() && !compactSplit && quote != null && !quote.isEmpty();
            eggQuoteView.setVisibility(showEq ? View.VISIBLE : View.GONE);
        }
        boolean animOn = PlaybackPrefs.isAnimationsEnabled(ctx);
        if (discView != null) {
            discView.animate().cancel();
            if (portraitFull) {
                if (animOn) {
                    discView.animate().alpha(0f).scaleX(0.92f).scaleY(0.92f).setDuration(180).start();
                } else {
                    discView.setAlpha(0f);
                    discView.setScaleX(0.92f);
                    discView.setScaleY(0.92f);
                }
            } else {
                if (animOn) {
                    discView.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(200).start();
                } else {
                    discView.setAlpha(1f);
                    discView.setScaleX(1f);
                    discView.setScaleY(1f);
                }
            }
        }
        TextView combatMiniTitleView = refs.combatMiniTitleView;
        if (combatMiniTitleView != null) {
            combatMiniTitleView.setVisibility(combat ? View.VISIBLE : View.GONE);
            if (combat) combatMiniTitleView.setSelected(true);
        }
        TextView syncRatioView = refs.syncRatioView;
        if (syncRatioView != null) syncRatioView.setVisibility(combat ? View.VISIBLE : View.GONE);

        if (combatMiniTitleView != null) {
            combatMiniTitleView.setPadding(
                    host.dp(10),
                    host.dp(combat ? (portrait ? 6 : 8) : 2),
                    host.dp(10),
                    host.dp(combat ? (portrait ? 4 : 4) : 6));
            combatMiniTitleView.setTextSize(host.hudText(combat ? (portrait ? 13.5f : 15f) : 12f));
        }
        if (syncRatioView != null && combat) {
            syncRatioView.setTextSize(host.hudText(portrait ? 10f : 11f));
            syncRatioView.setPadding(host.dp(8), 0, host.dp(8), host.dp(portrait ? 4 : 8));
        }
        ScrollView lyricScroll = refs.lyricScroll;
        if (lyricScroll != null) {
            lyricScroll.setPadding(0, combat ? host.dp(portrait ? 6 : 4) : 0, 0, combat ? host.dp(portrait ? 6 : 6) : 0);
            lyricScroll.setClipToPadding(true);
        }
        if (trackTitleView != null && trackTitleView.getParent() instanceof View) {
            final View mid = (View) trackTitleView.getParent();
            mid.animate().cancel();
            boolean hideMid = combat || portraitFull;
            if (hideMid) {
                if (animOn && mid.getVisibility() == View.VISIBLE) {
                    mid.animate().alpha(0f).translationY(-host.dp(10)).setDuration(180).withEndAction(() -> {
                        boolean cNow = PlaybackPrefs.isCombatMode(ctx);
                        if (cNow || (host.isPortraitUi() && host.portraitLyricsExpanded())) {
                            mid.setVisibility(View.INVISIBLE);
                        }
                    }).start();
                } else {
                    mid.setAlpha(0f);
                    mid.setVisibility(View.INVISIBLE);
                }
            } else {
                mid.setVisibility(View.VISIBLE);
                if (animOn) {
                    mid.setTranslationY(-host.dp(8));
                    mid.animate().alpha(1f).translationY(0f).setDuration(220).start();
                } else {
                    mid.setAlpha(1f);
                    mid.setTranslationY(0f);
                }
            }
        }
        if (host.combatStateInitialized() && combat != host.lastCombatState()) {
            if (hudBg != null) hudBg.triggerCombatFlash(combat);
            if (discView != null && animOn) discView.triggerSyncPulse();
        }
        host.setCombatStateSnapshot(combat);
        host.refreshLyricTextSizes();
        SeekBar seekBar = refs.seekBar;
        if (seekBar != null) host.applyEvaSeekBarStyle(seekBar);
        host.refreshActiveLyricStyle();

        List<LyricLine> currentLyrics = host.currentLyrics();
        LinearLayout lyricRows = refs.lyricRows;
        int lastIdx = host.lastLyricIndex();
        if (currentLyrics != null && !currentLyrics.isEmpty() && lyricRows != null
                && lastIdx >= 0 && lastIdx < lyricRows.getChildCount()) {
            View curV = lyricRows.getChildAt(lastIdx);
            if (curV instanceof EvaThemeViews.EvaLyricTextView) {
                int posNow = host.getSvcPosition();
                long ls = currentLyrics.get(lastIdx).timeMs;
                long le = (lastIdx + 1 < currentLyrics.size())
                        ? currentLyrics.get(lastIdx + 1).timeMs
                        : Math.max(ls + 4000L, (long) host.svcDurationMs());
                long ld = Math.max(600L, le - ls);
                float frac = Math.max(0f, Math.min(1f, (posNow - ls) / (float) ld));
                long rem = Math.max(0L, le - posNow);
                ((EvaThemeViews.EvaLyricTextView) curV).startSweep(
                        frac, rem, host.getUnitLyricSweepColor(combat), animOn && host.svcPlaying());
            }
        }
    }
}
