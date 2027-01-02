package com.lclsound.player.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.lclsound.player.EvaThemeViews;

/**
 * Shared row factory for queue, favorites, recent, and most-played lists.
 * Reuses convertView cleanly and delegates heart clicks via callback.
 */
public final class TrackRowFactory {
    private TrackRowFactory() {}

    public static View buildTrackRowWithHeart(Context ctx,
                                              View convertView,
                                              String title,
                                              Integer durationMs,
                                              boolean isCurrent,
                                              String prefix,
                                              boolean isFav,
                                              int accentColor,
                                              View.OnClickListener onHeartClick) {
        LinearLayout box;
        TextView tv;
        TextView heart;
        if (convertView instanceof LinearLayout && ((LinearLayout) convertView).getChildCount() == 2) {
            box = (LinearLayout) convertView;
            tv = (TextView) box.getChildAt(0);
            heart = (TextView) box.getChildAt(1);
        } else {
            box = new LinearLayout(ctx);
            box.setOrientation(LinearLayout.HORIZONTAL);
            box.setGravity(Gravity.CENTER_VERTICAL);
            box.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            tv = new TextView(ctx);
            tv.setTextSize(14);
            tv.setPadding(dp(ctx, 12), dp(ctx, 11), dp(ctx, 6), dp(ctx, 11));
            tv.setSingleLine(true);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            box.addView(tv, new LinearLayout.LayoutParams(0, -2, 1f));
            heart = new TextView(ctx);
            heart.setTextSize(16);
            heart.setGravity(Gravity.CENTER);
            heart.setPadding(dp(ctx, 10), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8));
            heart.setFocusable(false);
            heart.setFocusableInTouchMode(false);
            box.addView(heart, new LinearLayout.LayoutParams(-2, -2));
        }
        String durSuffix = (durationMs != null && durationMs > 0)
                ? ("  [" + PlayerFormatters.formatMs(durationMs) + "]") : "";
        tv.setText(prefix + (title == null ? "" : title) + durSuffix);
        tv.setTextColor(isCurrent ? accentColor : Color.WHITE);
        tv.setTypeface(null, isCurrent ? Typeface.BOLD : Typeface.NORMAL);
        if (isCurrent) {
            final int barW = dp(ctx, 3);
            final int barPad = dp(ctx, 4);
            final int barFill = Color.argb(46, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor));
            final int barColor = Color.argb(235, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor));
            box.setBackground(new Drawable() {
                private final Paint p = new Paint();
                @Override public void draw(Canvas c) {
                    Rect b = getBounds();
                    p.setColor(barFill);
                    c.drawRect(b, p);
                    p.setColor(barColor);
                    c.drawRect(b.left, b.top + barPad, b.left + barW, b.bottom - barPad, p);
                }
                @Override public void setAlpha(int a) { p.setAlpha(a); }
                @Override public void setColorFilter(ColorFilter cf) { p.setColorFilter(cf); }
                @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
            });
        } else {
            box.setBackgroundColor(Color.TRANSPARENT);
        }
        heart.setText(isFav ? "♥" : "♡");
        heart.setTextColor(isFav ? Color.rgb(255, 77, 106) : EvaThemeViews.COLOR_TEXT_MUTED);
        heart.setOnClickListener(onHeartClick);
        return box;
    }

    private static int dp(Context ctx, int value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }
}
