package com.lclsound.player.layout;

import com.lclsound.player.LclSyncTurntableView;

import android.content.Context;
import android.view.View;
import android.widget.ScrollView;
import android.widget.TextView;

import com.lclsound.player.EvaThemeViews;
import com.lclsound.player.PlaybackPrefs;
import com.lclsound.player.ZhConverter;
import com.lclsound.player.ui.MainUiRefs;

/**
 * Coordinates portrait full-screen lyrics expansion/collapse animations using shared MainUiRefs.
 */
public final class PortraitLyricsExpandHelper {
    public interface Host {
        Context getUiContext();
        int dp(int value);
        boolean isPortraitUi();
        boolean isCompactSplitUi();
        boolean isPortraitLyricsExpanded();
        void setPortraitLyricsExpanded(boolean expanded);
        void setHudLayerPortraitLyricsExpanded(boolean expanded);
        String currentEggQuoteText();
        Runnable getExpandSyncRunnable();
        void setExpandSyncRunnable(Runnable r);
        void updateLyricFadingEdge();
        void resetManualScrollCooldown();
        void syncProgressAndLyrics();
        void refreshActiveLyricStyle();
        void recenterActiveLyric();
        void refreshLyricTextSizes();
    }

    private PortraitLyricsExpandHelper() {}

    public static void setExpanded(final MainUiRefs refs, final Host host, boolean expanded) {
        final Context ctx = host.getUiContext();
        if (host.isPortraitUi() && PlaybackPrefs.isCombatMode(ctx)) return;
        final boolean isExpanded = expanded && host.isPortraitUi();
        host.setPortraitLyricsExpanded(isExpanded);
        host.setHudLayerPortraitLyricsExpanded(isExpanded);

        if (refs.discTapZone != null) {
            refs.discTapZone.setVisibility(isExpanded ? View.GONE : View.VISIBLE);
            refs.discTapZone.setContentDescription(ZhConverter.tr(
                    host.isPortraitUi() ? "輕點啟動 AT 力場，按住展開全屏歌詞；待命時再次點擊也可展開"
                            : "點擊切換播放或暫停"));
        }
        if (refs.eggQuoteView != null) {
            String quote = host.currentEggQuoteText();
            boolean showEq = !isExpanded && !host.isCompactSplitUi() && quote != null && !quote.isEmpty();
            refs.eggQuoteView.setVisibility(showEq ? View.VISIBLE : View.GONE);
        }
        boolean animOn = PlaybackPrefs.isAnimationsEnabled(ctx);
        host.updateLyricFadingEdge();

        LclSyncTurntableView discView = refs.discView;
        if (discView != null) {
            discView.animate().cancel();
            if (animOn) {
                if (isExpanded) discView.triggerSyncPulse();
                discView.animate()
                        .alpha(isExpanded ? 0f : 1f)
                        .scaleX(isExpanded ? 0.92f : 1f)
                        .scaleY(isExpanded ? 0.92f : 1f)
                        .setDuration(200).start();
            } else {
                discView.setAlpha(isExpanded ? 0f : 1f);
                discView.setScaleX(1f);
                discView.setScaleY(1f);
            }
        }
        TextView trackTitleView = refs.trackTitleView;
        if (trackTitleView != null && trackTitleView.getParent() instanceof View) {
            final View mid = (View) trackTitleView.getParent();
            mid.animate().cancel();
            if (isExpanded) {
                if (animOn) {
                    mid.animate().alpha(0f).translationY(-host.dp(18)).setDuration(170).withEndAction(() -> {
                        if (host.isPortraitLyricsExpanded()) mid.setVisibility(View.INVISIBLE);
                    }).start();
                } else {
                    mid.setAlpha(0f);
                    mid.setVisibility(View.INVISIBLE);
                }
            } else {
                mid.setVisibility(View.VISIBLE);
                if (animOn) {
                    mid.setTranslationY(-host.dp(14));
                    mid.animate().alpha(1f).translationY(0f).setDuration(200).start();
                } else {
                    mid.setAlpha(1f);
                    mid.setTranslationY(0f);
                }
            }
        }
        ScrollView lyricScroll = refs.lyricScroll;
        if (lyricScroll != null) {
            Runnable prev = host.getExpandSyncRunnable();
            if (prev != null) {
                lyricScroll.removeCallbacks(prev);
                host.setExpandSyncRunnable(null);
            }
            if (isExpanded) {
                Runnable sync = () -> {
                    host.setExpandSyncRunnable(null);
                    if (!host.isPortraitLyricsExpanded() || refs.lyricRows == null) return;
                    host.resetManualScrollCooldown();
                    host.syncProgressAndLyrics();
                    host.refreshActiveLyricStyle();
                    host.recenterActiveLyric();
                };
                host.setExpandSyncRunnable(sync);
                lyricScroll.postDelayed(sync, 120);
            } else {
                host.refreshActiveLyricStyle();
                host.refreshLyricTextSizes();
            }
        }
    }
}
