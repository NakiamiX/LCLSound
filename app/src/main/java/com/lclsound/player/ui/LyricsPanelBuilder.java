package com.lclsound.player.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;

import com.lclsound.player.EvaThemeViews;
import com.lclsound.player.PlaybackPrefs;
import com.lclsound.player.ZhConverter;

/**
 * Builds the right column open scrolling lyrics panel with touch-hold intercept,
 * combat mini title / sync ratio banners, and pure horizontal swipe LRC <-> LIST toggle.
 */
public final class LyricsPanelBuilder {
    public interface Host {
        Context getContext();
        int dp(int v);
        float hudText(float baseSp);
        void onLyricTouchDown(float x, float y);
        void onLyricTouchMovePastSlop();
        boolean consumeLyricLongHoldFired();
        void onLyricTouchUpOrCancel();
        void updateLyricScrollSpacers();
        void onLyricRowsClicked();
        void onRightPanelPageChanged(int page);
    }

    public static final class Result {
        public LinearLayout rightCol;
        public ScrollView lyricScroll;
        public LinearLayout lyricRows;
        public int lyricRowsGravity;
        public TextView combatMiniTitleView;
        public TextView syncRatioView;
        public ListView inlinePlaylistView;
    }

    private LyricsPanelBuilder() {}

    public static Result build(final Host host, View searchBarRow) {
        final Context ctx = host.getContext();
        final Result res = new Result();
        final int swipeSlop = Math.max(ViewConfiguration.get(ctx).getScaledTouchSlop() * 2, host.dp(44));
        final float[] swipeDown = new float[2];
        final boolean[] swipeActive = {false};

        res.rightCol = new LinearLayout(ctx) {
            @Override
            public boolean onInterceptTouchEvent(MotionEvent ev) {
                int act = ev.getActionMasked();
                if (act == MotionEvent.ACTION_DOWN) {
                    swipeDown[0] = ev.getX();
                    swipeDown[1] = ev.getY();
                    swipeActive[0] = false;
                } else if (act == MotionEvent.ACTION_MOVE) {
                    float dx = ev.getX() - swipeDown[0];
                    float dy = ev.getY() - swipeDown[1];
                    if (Math.abs(dx) > swipeSlop && Math.abs(dx) > Math.abs(dy) * 1.5f) {
                        swipeActive[0] = true;
                        host.onLyricTouchMovePastSlop();
                        return true;
                    }
                }
                return super.onInterceptTouchEvent(ev);
            }

            @Override
            public boolean onTouchEvent(MotionEvent ev) {
                int act = ev.getActionMasked();
                if (swipeActive[0] && (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL)) {
                    swipeActive[0] = false;
                    if (act == MotionEvent.ACTION_UP) {
                        int next = (PlaybackPrefs.getRightPanelPage(ctx) == 0) ? 1 : 0;
                        PlaybackPrefs.setRightPanelPage(ctx, next);
                        applyVisibility(res, next);
                        host.onRightPanelPageChanged(next);
                    }
                    return true;
                }
                return super.onTouchEvent(ev);
            }
        };
        res.rightCol.setOrientation(LinearLayout.VERTICAL);
        res.rightCol.addView(searchBarRow, new LinearLayout.LayoutParams(-1, -2));

        final int lyricHoldSlop = Math.max(ViewConfiguration.get(ctx).getScaledTouchSlop(), host.dp(18));
        final float[] downXY = new float[2];
        res.lyricScroll = new ScrollView(ctx) {
            @Override
            public boolean dispatchTouchEvent(MotionEvent ev) {
                int act = ev.getActionMasked();
                if (act == MotionEvent.ACTION_DOWN) {
                    downXY[0] = ev.getX();
                    downXY[1] = ev.getY();
                    host.onLyricTouchDown(downXY[0], downXY[1]);
                } else if (act == MotionEvent.ACTION_MOVE) {
                    if (Math.abs(ev.getX() - downXY[0]) > lyricHoldSlop
                            || Math.abs(ev.getY() - downXY[1]) > lyricHoldSlop) {
                        host.onLyricTouchMovePastSlop();
                    }
                } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                    host.onLyricTouchUpOrCancel();
                    if (host.consumeLyricLongHoldFired()) {
                        MotionEvent cancel = MotionEvent.obtain(ev);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);
                        super.dispatchTouchEvent(cancel);
                        cancel.recycle();
                        return true;
                    }
                }
                return super.dispatchTouchEvent(ev);
            }
        };
        res.lyricScroll.setFillViewport(true);
        res.lyricScroll.setVerticalScrollBarEnabled(false);
        res.lyricScroll.setVerticalFadingEdgeEnabled(true);
        res.lyricScroll.setFadingEdgeLength(host.dp(18));

        res.lyricRows = new LinearLayout(ctx);
        res.lyricRows.setTag(ZhConverter.TAG_NO_CONVERT);
        res.lyricRows.setOrientation(LinearLayout.VERTICAL);
        res.lyricRowsGravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        res.lyricRows.setGravity(res.lyricRowsGravity);
        res.lyricRows.setPadding(host.dp(8), host.dp(28), host.dp(6), host.dp(28));
        res.lyricScroll.addView(res.lyricRows);
        res.lyricScroll.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if ((bottom - top) != (oldBottom - oldTop)) {
                host.updateLyricScrollSpacers();
            }
        });
        res.rightCol.addView(res.lyricScroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        // Inline playlist sibling — toggled via horizontal swipe with zero extra tab bar clutter
        res.inlinePlaylistView = new ListView(ctx);
        res.inlinePlaylistView.setDivider(null);
        res.inlinePlaylistView.setDividerHeight(host.dp(2));
        res.inlinePlaylistView.setVerticalScrollBarEnabled(false);
        res.inlinePlaylistView.setPadding(host.dp(6), host.dp(4), host.dp(6), host.dp(8));
        res.inlinePlaylistView.setClipToPadding(false);
        res.inlinePlaylistView.setCacheColorHint(Color.TRANSPARENT);
        res.inlinePlaylistView.setSelector(android.R.color.transparent);
        res.inlinePlaylistView.setVisibility(View.GONE);
        res.rightCol.addView(res.inlinePlaylistView, new LinearLayout.LayoutParams(-1, 0, 1f));

        res.combatMiniTitleView = new TextView(ctx);
        res.combatMiniTitleView.setText("⚠ STANDBY");
        res.combatMiniTitleView.setTextColor(EvaThemeViews.COLOR_AMBER);
        res.combatMiniTitleView.setTextSize(host.hudText(12));
        res.combatMiniTitleView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        res.combatMiniTitleView.setSingleLine(true);
        res.combatMiniTitleView.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        res.combatMiniTitleView.setMarqueeRepeatLimit(-1);
        res.combatMiniTitleView.setHorizontallyScrolling(true);
        res.combatMiniTitleView.setSelected(true);
        res.combatMiniTitleView.setGravity(Gravity.CENTER);
        res.combatMiniTitleView.setPadding(host.dp(8), host.dp(2), host.dp(8), host.dp(6));
        res.combatMiniTitleView.setVisibility(View.GONE);

        res.syncRatioView = new TextView(ctx);
        res.syncRatioView.setText("SYNC RATIO  00.0%  //  BERSERK MODE");
        res.syncRatioView.setTextColor(Color.argb(190, 112, 224, 96));
        res.syncRatioView.setTextSize(host.hudText(10));
        res.syncRatioView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        res.syncRatioView.setGravity(Gravity.CENTER);
        res.syncRatioView.setPadding(host.dp(8), 0, host.dp(8), host.dp(4));
        res.syncRatioView.setVisibility(View.GONE);

        res.rightCol.addView(res.syncRatioView, 0, new LinearLayout.LayoutParams(-1, -2));
        res.rightCol.addView(res.combatMiniTitleView, 0, new LinearLayout.LayoutParams(-1, -2));

        res.lyricRows.setOnClickListener(v -> host.onLyricRowsClicked());
        applyVisibility(res, PlaybackPrefs.getRightPanelPage(ctx));
        return res;
    }

    public static void applyVisibility(Result res, int page) {
        boolean showList = (page == 1);
        res.lyricScroll.setVisibility(showList ? View.GONE : View.VISIBLE);
        res.inlinePlaylistView.setVisibility(showList ? View.VISIBLE : View.GONE);
    }
}
