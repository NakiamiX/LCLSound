package com.lclsound.player.ui;

import com.lclsound.player.EvaEmergencyAlertBackdropView;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.lclsound.player.EvaThemeViews;
import com.lclsound.player.PlaybackPrefs;
import com.lclsound.player.ZhConverter;

/**
 * Self-contained EVA emergency confirmation overlay with safe-inset handling
 * and optional secondary action button.
 */
public final class EvaEmergencyConfirmDialog {
    public interface Host {
        Context getUiContext();
        int dp(int value);
        FrameLayout rootFrame();
        Button makeDrawerChamferButton(String text, boolean active, View.OnClickListener click);
        int getStatusBarHeightFallback();
        void dismissEmergencyOverlay();
        void onOverlayCreated(FrameLayout root, LinearLayout card,
                              EvaEmergencyAlertBackdropView bg, int insetTop);
        void onSafeInsetsChanged(int insetTop, int insetBottom, int insetLeft, int insetRight);
        void updateEmergencyCardLayout();
        void applySystemBarsPreference();
    }

    private EvaEmergencyConfirmDialog() {}

    public static void show(final Host host,
                            String codeLine, String targetTitle, String message,
                            String confirmLabel, final Runnable onConfirm,
                            String secondaryLabel, final Runnable onSecondary) {
        final FrameLayout rootFrame = host.rootFrame();
        if (rootFrame == null) return;
        // Prevent duplicate stacked overlays on rapid taps
        host.dismissEmergencyOverlay();

        final Context ctx = host.getUiContext();
        final float density = ctx.getResources().getDisplayMetrics().density;
        boolean animOn = PlaybackPrefs.isAnimationsEnabled(ctx);
        final FrameLayout root = new FrameLayout(ctx);
        root.setClickable(true);
        root.setFocusable(true);
        root.setFocusableInTouchMode(true);
        root.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                v.performClick();
            }
            return true;
        });

        final EvaEmergencyAlertBackdropView bg =
                new EvaEmergencyAlertBackdropView(ctx, animOn);
        root.addView(bg, new FrameLayout.LayoutParams(-1, -1));
        root.setOnClickListener(v -> host.dismissEmergencyOverlay());

        final LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        card.setPadding(host.dp(20), host.dp(16), host.dp(20), host.dp(16));
        card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(236, 10, 4, 8), EvaThemeViews.COLOR_EMERGENCY_RED,
                host.dp(10), Math.max(2f, 1.8f * density), false));

        TextView secLine = new TextView(ctx);
        secLine.setText("SECURITY LEVEL: EEE   //   " + codeLine);
        secLine.setTextColor(EvaThemeViews.COLOR_AMBER);
        secLine.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        secLine.setTextSize(10.5f);
        secLine.setGravity(Gravity.CENTER);
        card.addView(secLine, new LinearLayout.LayoutParams(-1, -2));

        TextView titleView = new TextView(ctx);
        titleView.setText("FINAL GATE // " + targetTitle);
        titleView.setTextColor(Color.WHITE);
        titleView.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        titleView.setTextSize(17f);
        titleView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(-1, -2);
        tLp.setMargins(0, host.dp(8), 0, host.dp(10));
        card.addView(titleView, tLp);

        View sep = new View(ctx);
        sep.setBackgroundColor(Color.argb(170, 236, 48, 56));
        LinearLayout.LayoutParams sepLp = new LinearLayout.LayoutParams(-1, Math.max(1, host.dp(1)));
        sepLp.setMargins(0, 0, 0, host.dp(12));
        card.addView(sep, sepLp);

        TextView bodyView = new TextView(ctx);
        bodyView.setText(message);
        bodyView.setTextColor(Color.rgb(236, 226, 232));
        bodyView.setTextSize(13f);
        bodyView.setLineSpacing(host.dp(4), 1f);
        bodyView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(-1, -2);
        bLp.setMargins(0, 0, 0, host.dp(16));
        card.addView(bodyView, bLp);

        LinearLayout btnRow = new LinearLayout(ctx);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.CENTER);

        Button btnAbort = host.makeDrawerChamferButton(
                PlaybackPrefs.isSimplifiedChinese(ctx) ? "作战中止" : "作戦中止",
                false, v -> host.dismissEmergencyOverlay());
        btnAbort.setTag(ZhConverter.TAG_NO_CONVERT);
        btnAbort.setTextSize(12.5f);
        btnAbort.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(195, 22, 22, 28), Color.argb(190, 168, 174, 188),
                host.dp(6), Math.max(1.5f, 1.3f * density)));
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(0, host.dp(40), 1f);
        aLp.setMargins(0, 0, host.dp(8), 0);
        btnRow.addView(btnAbort, aLp);

        Button btnExec = new Button(ctx);
        btnExec.setText(confirmLabel);
        btnExec.setTextColor(Color.WHITE);
        btnExec.setTextSize(12.5f);
        btnExec.setTypeface(null, Typeface.BOLD);
        btnExec.setSingleLine(true);
        btnExec.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(230, 152, 20, 26), EvaThemeViews.COLOR_EMERGENCY_RED,
                host.dp(6), Math.max(1.5f, 1.5f * density)));
        btnExec.setOnClickListener(v -> {
            host.dismissEmergencyOverlay();
            if (onConfirm != null) onConfirm.run();
        });
        LinearLayout.LayoutParams execLp = new LinearLayout.LayoutParams(0, host.dp(40), 1f);
        boolean hasSecondary = secondaryLabel != null && !secondaryLabel.isEmpty() && onSecondary != null;
        if (hasSecondary) {
            execLp.setMargins(0, 0, host.dp(8), 0);
        }
        btnRow.addView(btnExec, execLp);
        if (hasSecondary) {
            Button btnAlt = new Button(ctx);
            btnAlt.setText(secondaryLabel);
            btnAlt.setTextColor(Color.WHITE);
            btnAlt.setTextSize(12.5f);
            btnAlt.setTypeface(null, Typeface.BOLD);
            btnAlt.setSingleLine(true);
            btnAlt.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                    Color.argb(230, 148, 86, 12), EvaThemeViews.COLOR_AMBER,
                    host.dp(6), Math.max(1.5f, 1.5f * density)));
            btnAlt.setOnClickListener(v -> {
                host.dismissEmergencyOverlay();
                onSecondary.run();
            });
            btnRow.addView(btnAlt, new LinearLayout.LayoutParams(0, host.dp(40), 1f));
        }
        card.addView(btnRow, new LinearLayout.LayoutParams(-1, -2));

        final FrameLayout.LayoutParams cLp = new FrameLayout.LayoutParams(
                host.dp(320), -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        root.addView(card, cLp);

        int insetT = PlaybackPrefs.isShowStatusBar(ctx) ? host.getStatusBarHeightFallback() : 0;
        host.onOverlayCreated(root, card, bg, insetT);
        bg.setSafeInsets(insetT, 0, 0, 0);
        host.updateEmergencyCardLayout();

        root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if ((r - l) != (or - ol) || (b - t) != (ob - ot)) {
                host.updateEmergencyCardLayout();
            }
        });
        if (Build.VERSION.SDK_INT >= 20) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                int it = insets.getSystemWindowInsetTop();
                int ib = insets.getSystemWindowInsetBottom();
                int il = insets.getSystemWindowInsetLeft();
                int ir = insets.getSystemWindowInsetRight();
                if (Build.VERSION.SDK_INT >= 28 && insets.getDisplayCutout() != null) {
                    DisplayCutout dc = insets.getDisplayCutout();
                    it = Math.max(it, dc.getSafeInsetTop());
                    ib = Math.max(ib, dc.getSafeInsetBottom());
                    il = Math.max(il, dc.getSafeInsetLeft());
                    ir = Math.max(ir, dc.getSafeInsetRight());
                }
                if (it == 0 && PlaybackPrefs.isShowStatusBar(ctx)) {
                    it = host.getStatusBarHeightFallback();
                }
                host.onSafeInsetsChanged(it, ib, il, ir);
                bg.setSafeInsets(it, ib, il, ir);
                host.updateEmergencyCardLayout();
                return insets;
            });
        }

        if (animOn) {
            card.setAlpha(0f);
            card.setScaleX(0.92f);
            card.setScaleY(0.92f);
            card.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(180L).setDuration(220L)
                    .setInterpolator(new OvershootInterpolator(1.1f)).start();
        }

        ZhConverter.applyToViewTree(root);
        rootFrame.addView(root, new FrameLayout.LayoutParams(-1, -1));
        host.applySystemBarsPreference();
        root.bringToFront();
        root.requestFocus();
        if (Build.VERSION.SDK_INT >= 20) {
            root.requestApplyInsets();
        }
    }
}
