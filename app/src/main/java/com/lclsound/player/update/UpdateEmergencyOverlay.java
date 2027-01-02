package com.lclsound.player.update;

import com.lclsound.player.EvaEmergencyAlertBackdropView;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import com.lclsound.player.AppUpdateManager;
import com.lclsound.player.BuildConfig;
import com.lclsound.player.EvaThemeViews;
import com.lclsound.player.PlaybackPrefs;
import com.lclsound.player.ZhConverter;

import java.io.File;

/**
 * Self-contained emergency alert overlay for in-app release update prompt and foreground download progress.
 */
public final class UpdateEmergencyOverlay {
    public interface Host {
        Context getUiContext();
        int dp(int value);
        boolean isDestroyed();
        FrameLayout rootFrame();
        Button makeDrawerChamferButton(String text, boolean active, View.OnClickListener click);
        int getStatusBarHeightFallback();
        void dismissEmergencyOverlay();
        void onOverlayCreated(FrameLayout root, LinearLayout card,
                              EvaEmergencyAlertBackdropView bg, int insetTop);
        void updateEmergencyCardLayout();
        void applySystemBarsPreference();
        void showToast(String message, int duration);
    }

    private UpdateEmergencyOverlay() {}

    public static void show(final Host host, final AppUpdateManager.UpdateInfo info) {
        final FrameLayout rootFrame = host.rootFrame();
        if (rootFrame == null || info == null) return;
        host.dismissEmergencyOverlay();

        final Context ctx = host.getUiContext();
        final float density = ctx.getResources().getDisplayMetrics().density;
        boolean animOn = PlaybackPrefs.isAnimationsEnabled(ctx);
        final FrameLayout root = new FrameLayout(ctx);
        root.setClickable(true);
        root.setFocusable(true);
        root.setFocusableInTouchMode(true);
        root.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) v.performClick();
            return true;
        });

        EvaEmergencyAlertBackdropView bg = new EvaEmergencyAlertBackdropView(ctx, animOn);
        root.addView(bg, new FrameLayout.LayoutParams(-1, -1));

        final LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        card.setPadding(host.dp(20), host.dp(16), host.dp(20), host.dp(16));
        card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(238, 10, 4, 8), EvaThemeViews.COLOR_EMERGENCY_RED, host.dp(10),
                Math.max(2f, 1.8f * density), false));

        TextView secLine = new TextView(ctx);
        secLine.setText("SECURITY LEVEL: EEE   //   SYSTEM UPDATE");
        secLine.setTextColor(EvaThemeViews.COLOR_AMBER);
        secLine.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        secLine.setTextSize(10.5f);
        secLine.setGravity(Gravity.CENTER);
        card.addView(secLine, new LinearLayout.LayoutParams(-1, -2));

        TextView titleView = new TextView(ctx);
        titleView.setText(ZhConverter.tr("檢測到新版本 // " + info.tagName));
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

        String flavorTag = BuildConfig.HAS_CAR_LITE_MODE ? "carLite" : "full";
        String sizeText = info.apkSizeBytes > 0 ? (" · " + AppUpdateManager.formatBytes(info.apkSizeBytes)) : "";
        String cleanNotes = "";
        if (info.releaseNotes != null && !info.releaseNotes.isEmpty()) {
            cleanNotes = info.releaseNotes
                    .replaceAll("(?m)^#{1,6}\\s*", "")
                    .replace("**", "")
                    .replace("`", "")
                    .trim();
        }
        final LinearLayout bodyContent = new LinearLayout(ctx);
        bodyContent.setOrientation(LinearLayout.VERTICAL);
        final TextView bodyHeader = new TextView(ctx);
        bodyHeader.setText(ZhConverter.tr(
                "當前：v" + BuildConfig.VERSION_NAME + "  →  新版：v" + info.versionName + " (" + flavorTag + ")" + sizeText
                + "\n覆蓋安裝將完整保留所有設定與歌單。"));
        bodyHeader.setTextColor(Color.rgb(236, 226, 232));
        bodyHeader.setTextSize(12f);
        bodyHeader.setLineSpacing(host.dp(2), 1f);
        bodyHeader.setGravity(Gravity.CENTER);
        bodyContent.addView(bodyHeader, new LinearLayout.LayoutParams(-1, -2));
        if (!cleanNotes.isEmpty()) {
            final TextView bodyView = new TextView(ctx);
            bodyView.setText(ZhConverter.tr(cleanNotes));
            bodyView.setTextColor(Color.rgb(218, 212, 228));
            bodyView.setTextSize(11.5f);
            bodyView.setLineSpacing(host.dp(3), 1f);
            bodyView.setGravity(Gravity.START);
            LinearLayout.LayoutParams nvLp = new LinearLayout.LayoutParams(-1, -2);
            nvLp.topMargin = host.dp(10);
            bodyContent.addView(bodyView, nvLp);
        }
        bodyContent.setPadding(0, 0, 0, host.dp(6));
        final ScrollView bodyScroll = new ScrollView(ctx);
        bodyScroll.setVerticalScrollBarEnabled(true);
        bodyScroll.addView(bodyContent, new ScrollView.LayoutParams(-1, -2));
        int widthPx = ctx.getResources().getDisplayMetrics().widthPixels;
        int heightPx = ctx.getResources().getDisplayMetrics().heightPixels;
        boolean isLandDlg = widthPx > heightPx;
        int maxBodyH = isLandDlg
                ? Math.max(host.dp(64), Math.round(heightPx * 0.21f))
                : Math.min(host.dp(280), Math.round(heightPx * 0.34f));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(-1, maxBodyH);
        bLp.setMargins(0, 0, 0, host.dp(10));
        card.addView(bodyScroll, bLp);

        final LinearLayout progWrap = new LinearLayout(ctx);
        progWrap.setOrientation(LinearLayout.VERTICAL);
        progWrap.setVisibility(View.GONE);
        final TextView progText = new TextView(ctx);
        progText.setTextColor(EvaThemeViews.COLOR_GREEN);
        progText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        progText.setTextSize(11f);
        progText.setMaxLines(2);
        progText.setGravity(Gravity.CENTER);
        progText.setPadding(0, 0, 0, host.dp(6));
        progWrap.addView(progText, new LinearLayout.LayoutParams(-1, -2));

        final ProgressBar progBar = new ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal);
        progBar.setMax(100);
        progBar.setProgress(0);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(-1, host.dp(10));
        pbLp.setMargins(0, 0, 0, host.dp(14));
        progWrap.addView(progBar, pbLp);
        card.addView(progWrap, new LinearLayout.LayoutParams(-1, -2));

        final LinearLayout actionRow = new LinearLayout(ctx);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER);

        final boolean[] inBgMode = {false};
        final Button btnAbort = host.makeDrawerChamferButton(ZhConverter.tr("作戰中止"), false, v -> {
            if (AppUpdateManager.isDownloading()) {
                AppUpdateManager.cancelDownload();
            }
            host.dismissEmergencyOverlay();
        });
        btnAbort.setTextSize(12f);
        btnAbort.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(195, 22, 22, 28), Color.argb(190, 168, 174, 188), host.dp(6),
                Math.max(1.5f, 1.3f * density)));
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(0, host.dp(40), 1f);
        aLp.setMargins(0, 0, host.dp(6), 0);
        actionRow.addView(btnAbort, aLp);

        final Button btnBg = host.makeDrawerChamferButton(ZhConverter.tr("後台下載"), false, null);
        btnBg.setTextSize(12f);
        btnBg.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(200, 26, 20, 42), EvaThemeViews.COLOR_AMBER, host.dp(6),
                Math.max(1.5f, 1.3f * density)));
        LinearLayout.LayoutParams bgLp = new LinearLayout.LayoutParams(0, host.dp(40), 1f);
        bgLp.setMargins(0, 0, host.dp(6), 0);
        actionRow.addView(btnBg, bgLp);

        final Button btnExec = new Button(ctx);
        btnExec.setText(ZhConverter.tr(info.apkUrl != null && !info.apkUrl.isEmpty() ? "立即更新" : "瀏覽器打開"));
        btnExec.setTextColor(Color.WHITE);
        btnExec.setTextSize(12f);
        btnExec.setTypeface(null, Typeface.BOLD);
        btnExec.setSingleLine(true);
        btnExec.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(230, 152, 20, 26), EvaThemeViews.COLOR_EMERGENCY_RED, host.dp(6),
                Math.max(1.5f, 1.5f * density)));
        actionRow.addView(btnExec, new LinearLayout.LayoutParams(0, host.dp(40), 1.1f));
        card.addView(actionRow, new LinearLayout.LayoutParams(-1, -2));

        final TextView browserLink = new TextView(ctx);
        browserLink.setText(ZhConverter.tr("無法直連？點此用瀏覽器開啟 Release 頁面"));
        browserLink.setTextColor(Color.argb(190, 180, 198, 224));
        browserLink.setTextSize(10.5f);
        browserLink.setGravity(Gravity.CENTER);
        browserLink.setPadding(host.dp(4), host.dp(10), host.dp(4), host.dp(2));
        browserLink.setOnClickListener(v -> {
            try {
                ctx.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(info.htmlUrl)));
            } catch (Throwable ignored) {}
            host.dismissEmergencyOverlay();
        });
        card.addView(browserLink, new LinearLayout.LayoutParams(-1, -2));

        final Runnable[] startDlHolder = new Runnable[1];
        startDlHolder[0] = () -> {
            if (info.apkUrl == null || info.apkUrl.isEmpty()) {
                try { ctx.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(info.htmlUrl))); } catch (Throwable ignored) {}
                host.dismissEmergencyOverlay();
                return;
            }
            progWrap.setVisibility(View.VISIBLE);
            progText.setText(ZhConverter.tr("DOWNLOADING 0%"));
            btnExec.setEnabled(false);
            btnExec.setAlpha(0.45f);
            btnBg.setText(ZhConverter.tr("轉入後台"));
            btnAbort.setText(ZhConverter.tr("取消下載"));
            AppUpdateManager.startDownload(ctx, info, inBgMode[0], new AppUpdateManager.DownloadCallback() {
                @Override public void onProgress(int percent, long downloadedBytes, long totalBytes) {
                    if (host.isDestroyed() || inBgMode[0]) return;
                    progBar.setProgress(percent);
                    String sz = AppUpdateManager.formatBytes(downloadedBytes)
                            + (totalBytes > 0 ? " / " + AppUpdateManager.formatBytes(totalBytes) : "");
                    progText.setText("DOWNLOADING " + percent + "%  ·  " + sz);
                }
                @Override public void onCompleted(File apkFile) {
                    if (host.isDestroyed()) {
                        AppUpdateManager.launchInstaller(ctx.getApplicationContext(), apkFile);
                        return;
                    }
                    if (!inBgMode[0]) host.dismissEmergencyOverlay();
                    if (!AppUpdateManager.launchInstaller(ctx, apkFile)) {
                        host.showToast(ZhConverter.tr("無法拉起安裝器，請點擊通知或瀏覽器安裝"), android.widget.Toast.LENGTH_LONG);
                    }
                }
                @Override public void onCancelled() {
                    if (host.isDestroyed()) return;
                    if (!inBgMode[0]) host.dismissEmergencyOverlay();
                    host.showToast(ZhConverter.tr("已取消更新下載"), android.widget.Toast.LENGTH_SHORT);
                }
                @Override public void onError(String message) {
                    if (host.isDestroyed()) return;
                    if (!inBgMode[0]) {
                        progText.setText(ZhConverter.tr("下載失敗：" + message));
                        btnExec.setEnabled(true);
                        btnExec.setAlpha(1f);
                        btnExec.setText(ZhConverter.tr("重試下載"));
                    } else {
                        host.showToast(ZhConverter.tr("後台下載失敗：" + message), android.widget.Toast.LENGTH_LONG);
                    }
                }
            });
        };

        btnExec.setOnClickListener(v -> startDlHolder[0].run());
        btnBg.setOnClickListener(v -> {
            if (info.apkUrl == null || info.apkUrl.isEmpty()) {
                try { ctx.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(info.htmlUrl))); } catch (Throwable ignored) {}
                host.dismissEmergencyOverlay();
                return;
            }
            inBgMode[0] = true;
            if (!AppUpdateManager.isDownloading()) {
                startDlHolder[0].run();
            }
            host.dismissEmergencyOverlay();
            host.showToast(ZhConverter.tr("已轉入後台下載，完成後自動拉起安裝"), android.widget.Toast.LENGTH_SHORT);
        });

        final FrameLayout.LayoutParams cLp = new FrameLayout.LayoutParams(host.dp(336), -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        root.addView(card, cLp);

        int insetT = PlaybackPrefs.isShowStatusBar(ctx) ? host.getStatusBarHeightFallback() : 0;
        host.onOverlayCreated(root, card, bg, insetT);
        bg.setSafeInsets(insetT, 0, 0, 0);
        host.updateEmergencyCardLayout();
        rootFrame.addView(root, new FrameLayout.LayoutParams(-1, -1));
        host.applySystemBarsPreference();
        root.bringToFront();
        root.requestFocus();
        if (Build.VERSION.SDK_INT >= 20) root.requestApplyInsets();
        root.post(host::updateEmergencyCardLayout);
    }
}
