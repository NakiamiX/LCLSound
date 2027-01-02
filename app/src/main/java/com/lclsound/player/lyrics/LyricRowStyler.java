package com.lclsound.player.lyrics;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.lclsound.player.EvaThemeViews;
import com.lclsound.player.PlaybackPrefs;

/**
 * Pure row-level visual styler for synchronized lyric lines in both standard and combat card modes.
 */
public final class LyricRowStyler {
    public interface Host {
        Context getUiContext();
        int dp(int value);
        boolean isPortraitUi();
        float getLyricFontSize(boolean selected);
    }

    private LyricRowStyler() {}

    public static void apply(Host host, int i, View child, int effActive,
                             boolean isUnit02, boolean isUnit00, boolean combatCard) {
        if (child instanceof LinearLayout && "empty_lyrics_wrap".equals(child.getTag())) {
            LinearLayout wrap = (LinearLayout) child;
            int targetGrav = Gravity.CENTER_HORIZONTAL;
            int targetTextGrav = Gravity.CENTER;
            wrap.setGravity(targetGrav);
            for (int j = 0; j < wrap.getChildCount(); j++) {
                View sub = wrap.getChildAt(j);
                if (sub instanceof TextView && !(sub instanceof Button)) {
                    ((TextView) sub).setGravity(targetTextGrav);
                }
                if (sub.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                    LinearLayout.LayoutParams slp = (LinearLayout.LayoutParams) sub.getLayoutParams();
                    if (slp.gravity != targetGrav) {
                        slp.gravity = targetGrav;
                        sub.setLayoutParams(slp);
                    }
                }
            }
            return;
        }
        if (child instanceof Button) {
            if ("inline_search_btn".equals(child.getTag()) && child.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams blp = (LinearLayout.LayoutParams) child.getLayoutParams();
                int targetGrav = Gravity.CENTER_HORIZONTAL;
                if (blp.gravity != targetGrav) {
                    blp.gravity = targetGrav;
                    child.setLayoutParams(blp);
                }
            }
            return;
        }
        if (!(child instanceof TextView)) return;

        Context ctx = host.getUiContext();
        float density = ctx.getResources().getDisplayMetrics().density;
        boolean portrait = host.isPortraitUi();
        TextView tv = (TextView) child;
        boolean sel = (i == effActive);
        Object rawTag = tv.getTag();
        String raw = rawTag != null ? rawTag.toString() : tv.getText().toString();
        if (combatCard) {
            if (tv.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams wlp = (LinearLayout.LayoutParams) tv.getLayoutParams();
                int wantW = sel ? -2 : -1;
                if (wlp.width != wantW || wlp.gravity != Gravity.CENTER_HORIZONTAL) {
                    wlp.width = wantW;
                    wlp.gravity = Gravity.CENTER_HORIZONTAL;
                    tv.setLayoutParams(wlp);
                }
            }
            tv.setText(raw);
            tv.setCompoundDrawables(null, null, null, null);
            tv.setGravity(Gravity.CENTER);
            int dist = effActive >= 0 ? Math.abs(i - effActive) : 2;
            if (sel) {
                boolean night = PlaybackPrefs.isNightMode(ctx);
                int bAcc = night ? EvaThemeViews.COLOR_AMBER : EvaThemeViews.COLOR_EMERGENCY_RED;
                tv.setBackground(new EvaThemeViews.SlantedLyricBarDrawable(bAcc, density, portrait));
                tv.setTextColor(night ? Color.rgb(232, 168, 73) : Color.WHITE);
                tv.setLetterSpacing(-0.02f);
                tv.setPadding(host.dp(portrait ? 18 : 16), host.dp(10), host.dp(portrait ? 16 : 16), host.dp(10));
            } else {
                tv.setBackgroundColor(Color.TRANSPARENT);
                if (tv instanceof EvaThemeViews.EvaLyricTextView) {
                    EvaThemeViews.EvaLyricTextView ev = (EvaThemeViews.EvaLyricTextView) tv;
                    ev.cancelDecodeReveal();
                    ev.clearSweep();
                }
                int alpha = dist == 1 ? 82 : 42;
                tv.setTextColor(Color.argb(alpha, 224, 220, 238));
                tv.setLetterSpacing(0f);
                tv.setPadding(host.dp(14), host.dp(5), host.dp(14), host.dp(5));
            }
            tv.setTextSize(host.getLyricFontSize(sel));
            tv.setTypeface(Typeface.SERIF, sel ? Typeface.BOLD : Typeface.NORMAL);
        } else {
            if (tv instanceof EvaThemeViews.EvaLyricTextView) {
                EvaThemeViews.EvaLyricTextView ev = (EvaThemeViews.EvaLyricTextView) tv;
                ev.cancelDecodeReveal();
                if (!sel) ev.clearSweep();
            }
            tv.setGravity(Gravity.CENTER);
            tv.setLetterSpacing(0f);
            tv.setPadding(host.dp(18), host.dp(7), host.dp(18), host.dp(7));
            if (tv.getLayoutParams() instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams wlp = (LinearLayout.LayoutParams) tv.getLayoutParams();
                int wantW = sel ? -2 : -1;
                int wantG = Gravity.CENTER_HORIZONTAL;
                if (wlp.width != wantW || wlp.gravity != wantG) {
                    wlp.width = wantW;
                    wlp.gravity = wantG;
                    tv.setLayoutParams(wlp);
                }
            }
            int dist = effActive >= 0 ? Math.abs(i - effActive) : 2;
            if (sel) {
                tv.setText(raw);
                tv.setCompoundDrawables(null, null, null, null);
                boolean isEm = PlaybackPrefs.isCombatMode(ctx) || PlaybackPrefs.isEmergencyStripes(ctx);
                boolean isNight = PlaybackPrefs.isNightMode(ctx);
                int unitLrAcc = isUnit02 ? EvaThemeViews.COLOR_UNIT02_PRIMARY
                        : (isUnit00 ? EvaThemeViews.COLOR_UNIT00_PRIMARY : EvaThemeViews.COLOR_GREEN);
                int acc = isEm ? EvaThemeViews.COLOR_EMERGENCY_RED
                        : (isNight ? Color.rgb(232, 168, 73) : unitLrAcc);
                int barSecondary = (!isEm && !isNight)
                        ? (isUnit02 ? EvaThemeViews.COLOR_UNIT02_SECONDARY
                            : (isUnit00 ? Color.rgb(224, 242, 254) : EvaThemeViews.COLOR_PURPLE))
                        : 0;
                if (portrait) {
                    tv.setPadding(host.dp(18), host.dp(6), host.dp(18), host.dp(6));
                }
                tv.setBackground(new EvaThemeViews.SlantedLyricBarDrawable(acc, density, true, barSecondary));
                tv.setTextColor(isNight ? Color.rgb(232, 168, 73) : Color.WHITE);
                tv.setAlpha(1f);
                tv.setScaleX(1f);
                tv.setScaleY(1f);
            } else {
                tv.setText(raw);
                tv.setCompoundDrawables(null, null, null, null);
                tv.setBackgroundColor(Color.TRANSPARENT);
                tv.setTextColor(Color.rgb(214, 210, 232));
                float depthAlpha = dist == 1 ? 0.84f : (dist == 2 ? 0.62f : 0.36f);
                float depthScale = dist == 1 ? 0.96f : (dist == 2 ? 0.93f : 0.91f);
                tv.setAlpha(depthAlpha);
                tv.setScaleX(depthScale);
                tv.setScaleY(depthScale);
            }
            tv.setTextSize(host.getLyricFontSize(sel));
            tv.setTypeface(Typeface.SERIF, sel ? Typeface.BOLD : Typeface.NORMAL);
        }
    }
}
