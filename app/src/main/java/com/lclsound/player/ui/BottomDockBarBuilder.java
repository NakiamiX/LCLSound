package com.lclsound.player.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import com.lclsound.player.EvaThemeViews;
import com.lclsound.player.ZhConverter;

/**
 * Builds the bottom playback dock bar with graduated seek ruler, time labels,
 * and symmetric 3-zone driving-safe transport controls.
 */
public final class BottomDockBarBuilder {
    public interface Host {
        Context getContext();
        int dp(int v);
        Button makeHexPillButton(String text, int fillColor, int strokeColor, View.OnClickListener click);
        void applyEvaSeekBarStyle(SeekBar bar);
        void onSeekProgressChanged(int progress, boolean fromUser);
        void onSeekStart();
        void onSeekStop(int progress);
        void onToggleCombatMode();
        void onOpenFavorites();
        void onPrev();
        void onTogglePlay();
        void onNext();
        void onCycleMode();
        void onOpenPlaylist();
    }

    public static final class Result {
        public LinearLayout bottomBar;
        public TextView timeCurView;
        public SeekBar seekBar;
        public TextView timeDurView;
        public LinearLayout ctrlRow;
        public LinearLayout ctrlRow2;
        public LinearLayout leftZone;
        public LinearLayout centerZone;
        public LinearLayout rightZone;
        public Button btnCombat;
        public Button btnFavorites;
        public Button btnPrev;
        public Button btnPlay;
        public Button btnNext;
        public Button btnMode;
        public Button btnPlaylist;
    }

    private BottomDockBarBuilder() {}

    public static Result build(final Host host) {
        final Context ctx = host.getContext();
        final Result res = new Result();

        res.bottomBar = new LinearLayout(ctx);
        res.bottomBar.setOrientation(LinearLayout.VERTICAL);
        res.bottomBar.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout seekRow = new LinearLayout(ctx);
        seekRow.setOrientation(LinearLayout.HORIZONTAL);
        seekRow.setGravity(Gravity.CENTER_VERTICAL);

        res.timeCurView = new TextView(ctx);
        res.timeCurView.setText("00:00");
        res.timeCurView.setTextColor(Color.WHITE);
        res.timeCurView.setTypeface(Typeface.MONOSPACE);
        res.timeCurView.setTextSize(12);
        res.timeCurView.setPadding(host.dp(4), 0, host.dp(10), 0);
        seekRow.addView(res.timeCurView);

        LinearLayout seekStack = new LinearLayout(ctx);
        seekStack.setOrientation(LinearLayout.VERTICAL);

        res.seekBar = new SeekBar(ctx);
        res.seekBar.setMax(1000);
        host.applyEvaSeekBarStyle(res.seekBar);
        res.seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                host.onSeekProgressChanged(progress, fromUser);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {
                host.onSeekStart();
            }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                host.onSeekStop(bar.getProgress());
            }
        });
        seekStack.addView(res.seekBar, new LinearLayout.LayoutParams(-1, -2));
        seekRow.addView(seekStack, new LinearLayout.LayoutParams(0, -2, 1f));

        res.timeDurView = new TextView(ctx);
        res.timeDurView.setText("00:00");
        res.timeDurView.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        res.timeDurView.setTypeface(Typeface.MONOSPACE);
        res.timeDurView.setTextSize(12);
        res.timeDurView.setPadding(host.dp(10), 0, host.dp(4), 0);
        seekRow.addView(res.timeDurView);
        res.bottomBar.addView(seekRow, new LinearLayout.LayoutParams(-1, -2));

        res.ctrlRow = new LinearLayout(ctx);
        res.ctrlRow.setOrientation(LinearLayout.HORIZONTAL);
        res.ctrlRow.setGravity(Gravity.CENTER_VERTICAL);
        res.ctrlRow.setPadding(0, host.dp(4), 0, 0);

        res.leftZone = new LinearLayout(ctx);
        res.leftZone.setOrientation(LinearLayout.HORIZONTAL);
        res.leftZone.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);

        res.btnCombat = host.makeHexPillButton(ZhConverter.tr("⚡ 通常待機"), Color.rgb(16, 28, 22), EvaThemeViews.COLOR_GREEN, v -> host.onToggleCombatMode());
        res.btnCombat.setTextSize(11);
        res.leftZone.addView(res.btnCombat, new LinearLayout.LayoutParams(host.dp(106), host.dp(42)));

        res.btnFavorites = host.makeHexPillButton(ZhConverter.tr("♡ 精選"), Color.rgb(24, 18, 44), EvaThemeViews.COLOR_PURPLE, v -> host.onOpenFavorites());
        res.btnFavorites.setTextSize(11);
        res.btnFavorites.setSingleLine(true);
        res.ctrlRow.addView(res.leftZone, new LinearLayout.LayoutParams(0, -2, 1f));

        res.centerZone = new LinearLayout(ctx);
        res.centerZone.setOrientation(LinearLayout.HORIZONTAL);
        res.centerZone.setGravity(Gravity.CENTER);

        res.btnPrev = host.makeHexPillButton("|◀", Color.rgb(18, 14, 34), EvaThemeViews.COLOR_PURPLE_DIM, v -> host.onPrev());
        res.btnPrev.setTextSize(15);
        res.centerZone.addView(res.btnPrev, new LinearLayout.LayoutParams(host.dp(82), host.dp(42)));

        res.btnPlay = new Button(ctx);
        res.btnPlay.setText("▶");
        res.btnPlay.setTextColor(Color.WHITE);
        res.btnPlay.setTextSize(21);
        res.btnPlay.setTypeface(null, Typeface.BOLD);
        res.btnPlay.setPadding(0, 0, 0, 0);
        res.btnPlay.setMinWidth(0);
        res.btnPlay.setMinimumWidth(0);
        res.btnPlay.setMinHeight(0);
        res.btnPlay.setMinimumHeight(0);
        res.btnPlay.setBackground(EvaThemeViews.makeCircularGlowButton(
                Color.rgb(34, 18, 66), EvaThemeViews.COLOR_PURPLE, host.dp(2)));
        res.btnPlay.setOnClickListener(v -> host.onTogglePlay());
        LinearLayout.LayoutParams playLp = new LinearLayout.LayoutParams(host.dp(62), host.dp(62));
        playLp.setMargins(host.dp(12), 0, host.dp(12), 0);
        res.centerZone.addView(res.btnPlay, playLp);

        res.btnNext = host.makeHexPillButton("▶|", Color.rgb(18, 14, 34), EvaThemeViews.COLOR_PURPLE_DIM, v -> host.onNext());
        res.btnNext.setTextSize(15);
        res.centerZone.addView(res.btnNext, new LinearLayout.LayoutParams(host.dp(82), host.dp(42)));
        res.ctrlRow.addView(res.centerZone, new LinearLayout.LayoutParams(-2, -2));

        res.rightZone = new LinearLayout(ctx);
        res.rightZone.setOrientation(LinearLayout.HORIZONTAL);
        res.rightZone.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);

        res.btnMode = host.makeHexPillButton(ZhConverter.tr("↻ 順序"), Color.rgb(18, 14, 34), EvaThemeViews.COLOR_PURPLE_DIM, v -> host.onCycleMode());
        res.btnMode.setTextSize(11);
        LinearLayout.LayoutParams mLpInit = new LinearLayout.LayoutParams(host.dp(84), host.dp(42));
        mLpInit.setMargins(host.dp(8), 0, 0, 0);
        res.leftZone.addView(res.btnMode, mLpInit);

        res.rightZone.addView(res.btnFavorites, new LinearLayout.LayoutParams(host.dp(100), host.dp(42)));

        res.btnPlaylist = host.makeHexPillButton(ZhConverter.tr("▤ 檔案庫"), Color.rgb(24, 18, 44), EvaThemeViews.COLOR_PURPLE, v -> host.onOpenPlaylist());
        res.btnPlaylist.setTextSize(10.5f);
        res.btnPlaylist.setSingleLine(true);
        LinearLayout.LayoutParams pLpInit = new LinearLayout.LayoutParams(host.dp(112), host.dp(42));
        pLpInit.setMargins(host.dp(8), 0, 0, 0);
        res.rightZone.addView(res.btnPlaylist, pLpInit);
        res.ctrlRow.addView(res.rightZone, new LinearLayout.LayoutParams(0, -2, 1f));

        res.bottomBar.addView(res.ctrlRow, new LinearLayout.LayoutParams(-1, -2));

        res.ctrlRow2 = new LinearLayout(ctx);
        res.ctrlRow2.setOrientation(LinearLayout.HORIZONTAL);
        res.ctrlRow2.setGravity(Gravity.CENTER_VERTICAL);
        res.ctrlRow2.setPadding(0, host.dp(6), 0, 0);
        res.ctrlRow2.setVisibility(View.GONE);
        res.bottomBar.addView(res.ctrlRow2, new LinearLayout.LayoutParams(-1, -2));

        return res;
    }
}
