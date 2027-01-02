package com.lclsound.player.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.os.Build;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.lclsound.player.EvaThemeViews;
import com.lclsound.player.R;
import com.lclsound.player.ZhConverter;

/**
 * Builds the middle column HUD info panel (title, subtitle, telemetry pills,
 * lyric status row, favorite button, egg quote, and sleep mini badge).
 */
public final class MidInfoPanelBuilder {
    public interface Host {
        Context getContext();
        int dp(int v);
        int dp(float v);
        float hudText(float baseSp);
        TextView makeTelemetryPill(String text, int strokeColor, int bgColor);
        void onMainFavClicked();
        void onSleepMiniBadgeClicked(View anchor);
    }

    public static final class Result {
        public LinearLayout midCol;
        public TextView trackTitleView;
        public TextView trackSubView;
        public LinearLayout specPillsRow;
        public TextView specSampleView;
        public TextView specBitrateView;
        public TextView specCodecView;
        public TextView specInlineView;
        public LinearLayout lyricStatusRow;
        public TextView lyricStatusView;
        public ImageView mainFavBtn;
        public TextView eggQuoteView;
        public TextView sleepMiniBadge;
    }

    private MidInfoPanelBuilder() {}

    public static Result build(final Host host) {
        final Context ctx = host.getContext();
        final Result res = new Result();

        res.midCol = new LinearLayout(ctx);
        res.midCol.setOrientation(LinearLayout.VERTICAL);
        res.midCol.setGravity(Gravity.CENTER);

        res.trackTitleView = new TextView(ctx);
        res.trackTitleView.setTag(ZhConverter.TAG_NO_CONVERT);
        res.trackTitleView.setText("點擊「檔案庫」接入曲目");
        res.trackTitleView.setTextColor(Color.rgb(245, 243, 255));
        res.trackTitleView.setTextSize(host.hudText(20));
        res.trackTitleView.setGravity(Gravity.CENTER);
        res.trackTitleView.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        res.trackTitleView.setPaintFlags(res.trackTitleView.getPaintFlags() | Paint.FAKE_BOLD_TEXT_FLAG);
        if (Build.VERSION.SDK_INT >= 21) {
            res.trackTitleView.setLetterSpacing(-0.02f);
        }
        res.trackTitleView.setSingleLine(true);
        res.trackTitleView.setEllipsize(TextUtils.TruncateAt.END);
        res.trackTitleView.setMarqueeRepeatLimit(-1);
        res.trackTitleView.setHorizontallyScrolling(true);
        res.trackTitleView.setPadding(host.dp(6), host.dp(2), host.dp(6), host.dp(2));
        res.trackTitleView.setSelected(true);
        res.midCol.addView(res.trackTitleView, new LinearLayout.LayoutParams(-1, -2));

        res.trackSubView = new TextView(ctx);
        res.trackSubView.setTag(ZhConverter.TAG_NO_CONVERT);
        res.trackSubView.setText("LCL Sound · MAGI SYSTEM");
        res.trackSubView.setTextColor(Color.rgb(208, 204, 228));
        res.trackSubView.setTextSize(host.hudText(12));
        res.trackSubView.setGravity(Gravity.CENTER);
        res.trackSubView.setSingleLine(true);
        res.trackSubView.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        res.trackSubView.setMarqueeRepeatLimit(-1);
        res.trackSubView.setHorizontallyScrolling(true);
        res.trackSubView.setPadding(host.dp(6), host.dp(4), host.dp(6), host.dp(6));
        res.trackSubView.setSelected(true);
        res.midCol.addView(res.trackSubView, new LinearLayout.LayoutParams(-1, -2));

        res.specPillsRow = new LinearLayout(ctx);
        res.specPillsRow.setOrientation(LinearLayout.HORIZONTAL);
        res.specPillsRow.setGravity(Gravity.CENTER);
        res.specSampleView = host.makeTelemetryPill("44.1kHz", EvaThemeViews.COLOR_GREEN, Color.rgb(16, 30, 22));
        res.specBitrateView = host.makeTelemetryPill("LOSSLESS", EvaThemeViews.COLOR_GREEN, Color.rgb(16, 30, 22));
        res.specCodecView = host.makeTelemetryPill("LCL-LINK", EvaThemeViews.COLOR_PURPLE, Color.rgb(26, 18, 46));
        LinearLayout.LayoutParams pillLp1 = new LinearLayout.LayoutParams(-2, -2);
        pillLp1.setMargins(0, 0, host.dp(6), 0);
        LinearLayout.LayoutParams pillLp2 = new LinearLayout.LayoutParams(-2, -2);
        pillLp2.setMargins(0, 0, host.dp(6), 0);
        res.specPillsRow.addView(res.specSampleView, pillLp1);
        res.specPillsRow.addView(res.specBitrateView, pillLp2);
        res.specPillsRow.addView(res.specCodecView, new LinearLayout.LayoutParams(-2, -2));
        res.midCol.addView(res.specPillsRow, new LinearLayout.LayoutParams(-1, -2));

        res.specInlineView = new TextView(ctx);
        res.specInlineView.setText("44.1kHz  │  LOSSLESS  │  LCL-LINK");
        res.specInlineView.setTextColor(Color.rgb(174, 168, 200));
        res.specInlineView.setTypeface(Typeface.MONOSPACE);
        res.specInlineView.setGravity(Gravity.CENTER);
        res.specInlineView.setTextSize(host.hudText(11));
        res.specInlineView.setSingleLine(true);
        res.specInlineView.setEllipsize(TextUtils.TruncateAt.END);
        res.midCol.addView(res.specInlineView, new LinearLayout.LayoutParams(-1, -2));

        res.lyricStatusRow = new LinearLayout(ctx);
        res.lyricStatusRow.setOrientation(LinearLayout.HORIZONTAL);
        res.lyricStatusRow.setBaselineAligned(false);
        res.lyricStatusRow.setGravity(Gravity.CENTER);

        res.lyricStatusView = new TextView(ctx);
        res.lyricStatusView.setText("NO-LRC 待接入");
        res.lyricStatusView.setTextColor(Color.rgb(186, 182, 206));
        res.lyricStatusView.setTypeface(Typeface.MONOSPACE);
        res.lyricStatusView.setIncludeFontPadding(false);
        res.lyricStatusView.setGravity(Gravity.CENTER);
        res.lyricStatusView.setTextSize(host.hudText(10));
        res.lyricStatusView.setSingleLine(true);
        res.lyricStatusView.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams statusTextLp = new LinearLayout.LayoutParams(-2, -2);
        statusTextLp.gravity = Gravity.CENTER_VERTICAL;
        res.lyricStatusRow.addView(res.lyricStatusView, statusTextLp);

        res.mainFavBtn = new ImageView(ctx);
        res.mainFavBtn.setImageResource(R.drawable.ic_notif_heart_outline);
        res.mainFavBtn.setColorFilter(EvaThemeViews.COLOR_TEXT_MUTED, PorterDuff.Mode.SRC_IN);
        res.mainFavBtn.setScaleType(ImageView.ScaleType.FIT_CENTER);
        res.mainFavBtn.setPadding(host.dp(6), host.dp(6), host.dp(6), host.dp(6));
        res.mainFavBtn.setContentDescription("收藏當前曲目");
        res.mainFavBtn.setClickable(true);
        res.mainFavBtn.setOnClickListener(v -> host.onMainFavClicked());
        LinearLayout.LayoutParams favLp = new LinearLayout.LayoutParams(host.dp(26), host.dp(26));
        favLp.gravity = Gravity.CENTER_VERTICAL;
        res.lyricStatusRow.addView(res.mainFavBtn, favLp);

        res.eggQuoteView = new TextView(ctx);
        res.eggQuoteView.setTextColor(Color.argb(175, 214, 206, 232));
        res.eggQuoteView.setTextSize(host.hudText(9.5f));
        res.eggQuoteView.setGravity(Gravity.CENTER);
        res.eggQuoteView.setSingleLine(true);
        res.eggQuoteView.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        res.eggQuoteView.setMarqueeRepeatLimit(-1);
        res.eggQuoteView.setHorizontallyScrolling(true);
        res.eggQuoteView.setIncludeFontPadding(false);
        res.eggQuoteView.setSelected(true);
        res.eggQuoteView.setVisibility(View.GONE);

        res.sleepMiniBadge = new TextView(ctx);
        res.sleepMiniBadge.setText("末曲終止");
        res.sleepMiniBadge.setTextColor(EvaThemeViews.COLOR_AMBER);
        res.sleepMiniBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        res.sleepMiniBadge.setIncludeFontPadding(false);
        res.sleepMiniBadge.setTextSize(host.hudText(9f));
        res.sleepMiniBadge.setSingleLine(true);
        res.sleepMiniBadge.setPadding(host.dp(6), host.dp(2), host.dp(6), host.dp(2));
        res.sleepMiniBadge.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(150, 42, 28, 10), Color.argb(190, 255, 176, 48), host.dp(4), host.dp(0.9f)));
        res.sleepMiniBadge.setVisibility(View.GONE);
        res.sleepMiniBadge.setOnClickListener(host::onSleepMiniBadgeClicked);
        LinearLayout.LayoutParams smLp = new LinearLayout.LayoutParams(-2, -2);
        smLp.leftMargin = host.dp(6);
        smLp.gravity = Gravity.CENTER_VERTICAL;
        res.lyricStatusRow.addView(res.sleepMiniBadge, smLp);

        res.midCol.addView(res.lyricStatusRow, new LinearLayout.LayoutParams(-1, -2));
        return res;
    }
}
