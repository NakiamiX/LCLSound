package com.lclsound.player.lyrics;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import com.lclsound.player.EvaThemeViews;
import com.lclsound.player.LyricLine;
import com.lclsound.player.LyricsParser;
import com.lclsound.player.PlaybackPrefs;
import com.lclsound.player.ui.MainUiRefs;

import java.util.List;
import java.util.Locale;

/**
 * Synchronizes seek bar progress, time labels, sync ratio readout, active lyric row
 * highlight, word/line sweep animation, and auto-scroll wave on playback ticks.
 */
public final class ProgressLyricSyncer {
    public interface Host {
        Context getContext();
        int getSvcPosition();
        int svcDurationMs();
        boolean svcPlaying();
        boolean isSeeking();
        int lastUiTimeCurSec();
        void setLastUiTimeCurSec(int v);
        int lastUiTimeDurSec();
        void setLastUiTimeDurSec(int v);
        int lastUiSeekProg();
        void setLastUiSeekProg(int v);
        int lastUiSyncRatioTenths();
        void setLastUiSyncRatioTenths(int v);
        String formatMs(long ms);
        List<LyricLine> currentLyrics();
        int currentLyricOffsetMs();
        boolean uiRuntimeFlagsInitialized();
        void refreshUiRuntimeFlags();
        boolean uiCombatModeCached();
        boolean uiAnimationsEnabledCached();
        int lastLyricIndex();
        void setLastLyricIndex(int v);
        boolean isPortraitUi();
        boolean portraitLyricsExpanded();
        long lyricManualScrollCooldownUntilMs();
        int getUnitLyricSweepColor(boolean combat);
        void refreshActiveLyricRows(int prevIdx, int curIdx);
        int computeLyricTargetScrollY(View target, int innerH);
        void animateLyricScrollTo(int targetY, boolean instant);
        void triggerAppleLyricWave(int activeIdx, int scrollDelta);
    }

    private ProgressLyricSyncer() {}

    public static void sync(final MainUiRefs refs, final Host host) {
        final Context ctx = host.getContext();
        final int pos = host.getSvcPosition();
        final int dur = host.svcDurationMs();

        if (!host.isSeeking()) {
            int curSec = Math.max(0, pos / 1000);
            int durSec = Math.max(0, dur / 1000);
            if (curSec != host.lastUiTimeCurSec()) {
                host.setLastUiTimeCurSec(curSec);
                TextView tc = refs.timeCurView;
                if (tc != null) tc.setText(host.formatMs(pos));
            }
            if (durSec != host.lastUiTimeDurSec()) {
                host.setLastUiTimeDurSec(durSec);
                TextView td = refs.timeDurView;
                if (td != null) td.setText(host.formatMs(dur));
            }
            int targetProg = dur > 0 ? (int) ((long) pos * 1000L / dur) : 0;
            if (targetProg != host.lastUiSeekProg()) {
                host.setLastUiSeekProg(targetProg);
                SeekBar sb = refs.seekBar;
                if (sb != null) {
                    sb.setProgress(targetProg);
                    Drawable pd = sb.getProgressDrawable();
                    if (pd != null) pd.setLevel(targetProg * 10);
                }
            }
        }

        TextView syncRatioView = refs.syncRatioView;
        if (syncRatioView != null && syncRatioView.getVisibility() == View.VISIBLE) {
            float pct = dur > 0 ? Math.max(0f, Math.min(100f, pos * 100f / dur)) : 0f;
            int tenths = Math.round(pct * 10f);
            if (tenths != host.lastUiSyncRatioTenths()) {
                host.setLastUiSyncRatioTenths(tenths);
                syncRatioView.setText(String.format(Locale.US, "SYNC RATIO  %04.1f%%  //  BERSERK MODE", pct));
                boolean night = PlaybackPrefs.isNightMode(ctx);
                syncRatioView.setTextColor(night ? Color.argb(210, 128, 224, 124) : Color.argb(235, 118, 240, 104));
            }
        }

        List<LyricLine> currentLyrics = host.currentLyrics();
        LinearLayout lyricRows = refs.lyricRows;
        if (currentLyrics == null || currentLyrics.isEmpty() || lyricRows == null) return;

        long lyricPos = Math.max(0L, (long) pos + host.currentLyricOffsetMs());
        int active = LyricsParser.activeIndex(currentLyrics, lyricPos);
        if (!host.uiRuntimeFlagsInitialized()) host.refreshUiRuntimeFlags();
        boolean combatCard = host.uiCombatModeCached();
        boolean animOn = host.uiAnimationsEnabledCached();

        int lastIdx = host.lastLyricIndex();
        if (active == lastIdx) {
            if (active >= 0 && active < lyricRows.getChildCount()) {
                View curView = lyricRows.getChildAt(active);
                if (curView instanceof EvaThemeViews.EvaLyricTextView) {
                    if (curView.getAlpha() < 0.99f && !animOn) curView.setAlpha(1f);
                    EvaThemeViews.EvaLyricTextView ev = (EvaThemeViews.EvaLyricTextView) curView;
                    LyricLine activeLine = currentLyrics.get(active);
                    if (activeLine.hasWordTimings()) {
                        long lineStart = activeLine.timeMs;
                        long lineEnd = (active + 1 < currentLyrics.size())
                                ? currentLyrics.get(active + 1).timeMs
                                : Math.max(lineStart + 4000L, (long) dur);
                        ev.resyncWordSweep(activeLine, lyricPos, Math.max(0L, lineEnd - lyricPos),
                                host.getUnitLyricSweepColor(combatCard), host.svcPlaying(), animOn);
                    } else {
                        long lineStart = activeLine.timeMs;
                        long lineEnd = (active + 1 < currentLyrics.size())
                                ? currentLyrics.get(active + 1).timeMs
                                : Math.max(lineStart + 4000L, (long) dur);
                        long lineDur = Math.max(600L, lineEnd - lineStart);
                        float frac = Math.max(0f, Math.min(1f, (lyricPos - lineStart) / (float) lineDur));
                        if (!host.svcPlaying()) {
                            ev.setSweepProgress(frac);
                        } else if (animOn && !ev.isSweepAnimating() && frac < 0.995f) {
                            ev.startSweep(frac, Math.max(0L, lineEnd - lyricPos), host.getUnitLyricSweepColor(combatCard), true);
                        }
                    }
                }
            }
            return;
        }

        int prevActive = lastIdx;
        host.setLastLyricIndex(active);
        host.refreshActiveLyricRows(prevActive, active);

        if (prevActive >= 0 && prevActive < lyricRows.getChildCount()) {
            final View prev = lyricRows.getChildAt(prevActive);
            prev.animate().cancel();
            if (combatCard && animOn) {
                prev.animate().scaleX(0.92f).scaleY(0.92f).setDuration(160).withEndAction(() -> {
                    prev.setScaleX(1f);
                    prev.setScaleY(1f);
                }).start();
            } else {
                prev.setScaleX(1f);
                prev.setScaleY(1f);
            }
        }

        if (active >= 0 && active < lyricRows.getChildCount()) {
            final View target = lyricRows.getChildAt(active);
            if (target instanceof TextView) {
                if (target instanceof EvaThemeViews.EvaLyricTextView) {
                    EvaThemeViews.EvaLyricTextView ev = (EvaThemeViews.EvaLyricTextView) target;
                    long lineStart = currentLyrics.get(active).timeMs;
                    long lineEnd = (active + 1 < currentLyrics.size())
                            ? currentLyrics.get(active + 1).timeMs
                            : Math.max(lineStart + 4000L, (long) dur);
                    long lineDur = Math.max(600L, lineEnd - lineStart);
                    float frac = Math.max(0f, Math.min(1f, (lyricPos - lineStart) / (float) lineDur));
                    long remain = Math.max(0L, lineEnd - lyricPos);
                    LyricLine switchLine = currentLyrics.get(active);
                    if (switchLine.hasWordTimings()) {
                        ev.startWordSweep(switchLine, lyricPos, remain, host.getUnitLyricSweepColor(combatCard), animOn && host.svcPlaying());
                    } else {
                        ev.startSweep(frac, remain, host.getUnitLyricSweepColor(combatCard), animOn && host.svcPlaying());
                    }
                    if (combatCard && animOn) {
                        ev.setAlpha(1f);
                        ev.setTranslationX(0f);
                        ev.setScaleX(0.90f);
                        ev.setScaleY(0.90f);
                        ev.animate().scaleX(1f).scaleY(1f).setDuration(220)
                                .setInterpolator(new OvershootInterpolator(1.35f)).start();
                        ev.startDecodeReveal(EvaThemeViews.COLOR_AMBER);
                    } else if (animOn) {
                        ev.animate().cancel();
                        ev.setTranslationX(0f);
                        ev.setAlpha(0.62f);
                        boolean fsPop = host.isPortraitUi() && host.portraitLyricsExpanded();
                        float startScale = fsPop ? 0.94f : 0.97f;
                        ev.setScaleX(startScale);
                        ev.setScaleY(startScale);
                        ev.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(fsPop ? 260 : 240)
                                .setInterpolator(fsPop ? new OvershootInterpolator(1.1f) : new DecelerateInterpolator(2.0f)).start();
                    } else {
                        ev.setTranslationX(0f);
                        ev.setScaleX(1f);
                        ev.setScaleY(1f);
                    }
                }
                final int activeForWave = active;
                final ScrollView lyricScroll = refs.lyricScroll;
                if (lyricScroll != null) {
                    lyricScroll.post(() -> {
                        ScrollView sc = refs.lyricScroll;
                        LinearLayout lr = refs.lyricRows;
                        if (sc == null || lr == null || target.getParent() != lr) return;
                        if (SystemClock.uptimeMillis() < host.lyricManualScrollCooldownUntilMs()) return;
                        int innerH = sc.getHeight() - sc.getPaddingTop() - sc.getPaddingBottom();
                        if (innerH <= 0) return;
                        int targetY = host.computeLyricTargetScrollY(target, innerH);
                        int scrollDelta = targetY - sc.getScrollY();
                        host.animateLyricScrollTo(targetY, false);
                        host.triggerAppleLyricWave(activeForWave, scrollDelta);
                    });
                }
            }
        }
    }
}
