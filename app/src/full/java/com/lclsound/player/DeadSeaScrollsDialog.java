package com.lclsound.player;

import com.lclsound.player.ui.DeadSeaScrollsTheme;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;

/**
 * DEAD SEA SCROLLS 2.0 (MAGI Archive) terminal dialog.
 * Supports both landscape (two-column with preview panel) and portrait (single-column stacked).
 * Never displays internal source or evidenceLevel fields.
 */
public final class DeadSeaScrollsDialog {
    private static boolean carLowResMode = false;

    private static float cs(float baseSp) {
        if (!carLowResMode) return baseSp;
        return baseSp < 10f ? (baseSp + 2.0f) : (baseSp + 1.5f);
    }
    private static final int TAB_VERSIONS = DeadSeaScrollsTheme.TAB_VERSIONS;
    private static final int TAB_FIXES = DeadSeaScrollsTheme.TAB_FIXES;
    private static final int TAB_TIMELINE = DeadSeaScrollsTheme.TAB_TIMELINE;
    private static final int TAB_STATUS = DeadSeaScrollsTheme.TAB_STATUS;
    private static final int TAB_RUNTIME = DeadSeaScrollsTheme.TAB_RUNTIME;

    private static final int COLOR_BG = DeadSeaScrollsTheme.COLOR_BG;
    private static final int COLOR_CARD_BG = DeadSeaScrollsTheme.COLOR_CARD_BG;
    private static final int COLOR_AMBER = DeadSeaScrollsTheme.COLOR_AMBER;
    private static final int COLOR_AMBER_SOFT = DeadSeaScrollsTheme.COLOR_AMBER_SOFT;
    private static final int COLOR_VIOLET = DeadSeaScrollsTheme.COLOR_VIOLET;
    private static final int COLOR_GREEN = DeadSeaScrollsTheme.COLOR_GREEN;
    private static final int COLOR_TEXT = DeadSeaScrollsTheme.COLOR_TEXT;
    private static final int COLOR_MUTED = DeadSeaScrollsTheme.COLOR_MUTED;
    private static final int COLOR_NERV_RED = DeadSeaScrollsTheme.COLOR_NERV_RED;
    private static final int COLOR_NERV_RED_SOFT = DeadSeaScrollsTheme.COLOR_NERV_RED_SOFT;
    private static final int COLOR_ALERT_BG = DeadSeaScrollsTheme.COLOR_ALERT_BG;

    private static Dialog sActiveDialog = null;
    private static int sActiveTab = TAB_VERSIONS;
    private static int sExpandedStory = 0; // 0=none, 1=story1, 2=epilogue, 3=log02, 4=epi02, 5=log03, 6=log04, 7=log05, 8=log06, 9=extra01, 10=log07, 11=log08, 12=log09, 13=special120
    private static int sLog07ScrollY = 0;
    private static int sLog08ScrollY = 0;
    private static int sLog09ScrollY = 0;
    private static int sSpecial120ScrollY = 0;
    private static File sActiveLogFile = null;
    private static boolean sReopening = false;

    private DeadSeaScrollsDialog() {}

    public static void onOrientationChanged(final Activity activity, final boolean isPortrait) {
        if (sActiveDialog != null && sActiveDialog.isShowing() && activity != null && !activity.isFinishing()) {
            int keepTab = sActiveTab;
            File keepLog = sActiveLogFile;
            sReopening = true;
            try {
                sActiveDialog.dismiss();
            } catch (Throwable ignored) {}
            sReopening = false;
            showWithTab(activity, isPortrait, keepLog, keepTab);
        }
    }

    public static void show(final Activity activity, final boolean isPortrait, final File logFile) {
        ZhConverter.setEnabled(PlaybackPrefs.isSimplifiedChinese(activity));
        showWithTab(activity, isPortrait, logFile, TAB_VERSIONS);
    }

    private static void showWithTab(final Activity activity, final boolean isPortrait,
                                    final File logFile, final int initialTab) {
        if (activity == null || activity.isFinishing()) return;
        if (sActiveDialog != null && sActiveDialog.isShowing()) {
            sReopening = true;
            try {
                sActiveDialog.dismiss();
            } catch (Throwable ignored) {}
            sReopening = false;
        }
        sActiveTab = initialTab;
        sActiveLogFile = logFile;

        final long openStartMs = android.os.SystemClock.elapsedRealtime();
        final MagiArchiveStore.LoadResult cachedInit = MagiArchiveStore.getCachedResult();
        final MagiArchiveStore.ArchiveData[] archiveHolder = {
                cachedInit != null ? cachedInit.data : null
        };
        final MagiArchiveStore.IntegrityReport[] reportHolder = {
                cachedInit != null ? cachedInit.report : null
        };
        final MagiArchiveStore.LoadState[] loadStateHolder = {
                cachedInit != null ? MagiArchiveStore.LoadState.READY : MagiArchiveStore.LoadState.LOADING
        };
        final String[] loadErrorHolder = {""};
        final boolean[] dialogClosed = {false};
        final int[] tabScrollY = new int[5];
        final int[] lastRenderedTab = {-1};

        final boolean showBars = PlaybackPrefs.isShowStatusBar(activity);
        final Dialog dlg = new Dialog(activity,
                showBars ? android.R.style.Theme_Translucent_NoTitleBar
                        : android.R.style.Theme_Translucent_NoTitleBar_Fullscreen);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dlg.setCanceledOnTouchOutside(true);

        final DisplayMetrics _dm = activity.getResources().getDisplayMetrics();
        final float d = _dm.density;
        carLowResMode = !isPortrait && (Build.VERSION.SDK_INT <= 22 || (_dm.density <= 1.25f && _dm.widthPixels <= 1280));

        FrameLayout backdrop = new FrameLayout(activity);
        backdrop.setBackgroundColor(Color.argb(190, 4, 4, 10));
        backdrop.setOnClickListener(v -> dlg.dismiss());

        LinearLayout shell = new LinearLayout(activity);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setClickable(true);
        int uiTheme = PlaybackPrefs.getUiTheme(activity);
        UiThemeSpec spec = UiThemeSpec.of(uiTheme);
        boolean isU02 = (uiTheme == UiThemeSpec.ID_UNIT_02);
        boolean isU00 = (uiTheme == UiThemeSpec.ID_UNIT_00);
        int dssBg = Color.argb(246, Color.red(spec.panelFill), Color.green(spec.panelFill), Color.blue(spec.panelFill));
        int dssBorder = (isU02 || isU00) ? spec.primary : COLOR_AMBER;
        int dssTitleCol = (isU02 || isU00) ? spec.secondary : COLOR_AMBER;
        int dssDivCol = spec.panelStroke;
        shell.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                dssBg, dssBorder, dp(d, 10), Math.max(1.4f, 1.4f * d), false));
        int padH = dp(d, isPortrait ? 12 : 16);
        int padV = dp(d, isPortrait ? 12 : 12);
        shell.setPadding(padH, padV, padH, padV);

        // --- Header ---
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(isPortrait ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        header.setGravity(isPortrait ? Gravity.LEFT : Gravity.CENTER_VERTICAL);

        final TextView titleTv = new TextView(activity);
        titleTv.setText(archiveHolder[0] != null ? archiveHolder[0].displayTitle : "死海文書 // DEAD SEA SCROLLS 2.0");
        titleTv.setTextColor(dssTitleCol);
        titleTv.setTextSize(cs(isPortrait ? 13.5f : 15f));
        titleTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        if (isPortrait) {
            header.addView(titleTv, new LinearLayout.LayoutParams(-1, -2));
        } else {
            header.addView(titleTv, new LinearLayout.LayoutParams(0, -2, 1f));
        }

        TextView subBadge = new TextView(activity);
        subBadge.setText("MAGI ARCHIVE · OFFLINE");
        subBadge.setTextColor(COLOR_MUTED);
        subBadge.setTextSize(cs(isPortrait ? 9.2f : 9.8f));
        subBadge.setTypeface(Typeface.MONOSPACE);
        if (isPortrait) subBadge.setPadding(0, dp(d, 2), 0, 0);
        header.addView(subBadge, new LinearLayout.LayoutParams(-2, -2));
        shell.addView(header, new LinearLayout.LayoutParams(-1, -2));

        // Thin divider line
        View div = new View(activity);
        div.setBackgroundColor(dssDivCol);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        divLp.setMargins(0, dp(d, 8), 0, dp(d, 8));
        shell.addView(div, divLp);

        // --- 4 Navigation Tabs ---
        LinearLayout tabRow = new LinearLayout(activity);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[] tabLabels = {"版本迭代", "修復日誌", "開發歷程", "故事記錄"};
        final Button[] tabBtns = new Button[4];
        final int[] activeTab = {initialTab};

        final ScrollView contentScroll = new ScrollView(activity);
        final LinearLayout contentList = new LinearLayout(activity);
        contentList.setOrientation(LinearLayout.VERTICAL);
        contentScroll.addView(contentList, new FrameLayout.LayoutParams(-1, -2));

        final TextView verifyBanner = new TextView(activity);
        verifyBanner.setTextSize(cs(9.6f));
        verifyBanner.setTypeface(Typeface.MONOSPACE);
        verifyBanner.setPadding(dp(d, 8), dp(d, 5), dp(d, 8), dp(d, 5));
        verifyBanner.setVisibility(View.GONE);

        final Runnable[] renderHolder = new Runnable[1];
        final Runnable[] requestLoadHolder = new Runnable[1];
        final LinearLayout[] previewHolder = new LinearLayout[1];
        final FrameLayout[] previewWrapHolder = new FrameLayout[1];
        final LinearLayout.LayoutParams[] leftLpHolder = new LinearLayout.LayoutParams[1];
        for (int i = 0; i < 4; i++) {
            final int tabIdx = i;
            Button b = new Button(activity);
            b.setText(tabLabels[i]);
            b.setTextSize(cs(isPortrait ? 10.5f : 11.5f));
            b.setSingleLine(true);
            b.setMinWidth(0); b.setMinimumWidth(0); b.setMinHeight(0); b.setMinimumHeight(0);
            b.setPadding(dp(d, 4), 0, dp(d, 4), 0);
            b.setOnClickListener(v -> {
                if (lastRenderedTab[0] >= 0 && lastRenderedTab[0] < tabScrollY.length) {
                    tabScrollY[lastRenderedTab[0]] = contentScroll.getScrollY();
                }
                activeTab[0] = tabIdx;
                sActiveTab = tabIdx;
                styleTabs(tabBtns, activeTab[0], d);
                if (previewWrapHolder[0] != null && leftLpHolder[0] != null) {
                    boolean showPreview = (activeTab[0] == TAB_VERSIONS);
                    previewWrapHolder[0].setVisibility(showPreview ? View.VISIBLE : View.GONE);
                    leftLpHolder[0].rightMargin = showPreview ? dp(d, 10) : 0;
                    contentScroll.requestLayout();
                }
                if (renderHolder[0] != null) renderHolder[0].run();
            });
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, dp(d, isPortrait ? 32 : 34), 1f);
            if (i < 3) tp.rightMargin = dp(d, isPortrait ? 4 : 8);
            tabRow.addView(b, tp);
            tabBtns[i] = b;
        }
        styleTabs(tabBtns, initialTab, d);
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(-1, -2);
        trLp.bottomMargin = dp(d, 8);
        shell.addView(tabRow, trLp);

        // Optional inline integrity banner
        LinearLayout.LayoutParams vbLp = new LinearLayout.LayoutParams(-1, -2);
        vbLp.bottomMargin = dp(d, 6);
        shell.addView(verifyBanner, vbLp);

        // --- Middle Area: Landscape 2-column vs Portrait 1-column ---
        if (!isPortrait) {
            LinearLayout mid = new LinearLayout(activity);
            mid.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams leftLp = new LinearLayout.LayoutParams(0, -1, 1.85f);
            leftLp.rightMargin = dp(d, 10);
            mid.addView(contentScroll, leftLp);

            FrameLayout previewWrap = new FrameLayout(activity);
            MagiArchiveStore.IntegrityReport initPreviewRep = reportHolder[0] != null
                    ? reportHolder[0]
                    : new MagiArchiveStore.IntegrityReport(false, "LOADING", "背景校驗中");
            LinearLayout preview = buildPreviewPanel(activity, d, archiveHolder[0], initPreviewRep);
            previewWrap.addView(preview, new FrameLayout.LayoutParams(-1, -1));
            boolean showInitPreview = (initialTab == TAB_VERSIONS);
            previewWrap.setVisibility(showInitPreview ? View.VISIBLE : View.GONE);
            leftLp.rightMargin = showInitPreview ? dp(d, 10) : 0;
            previewHolder[0] = preview;
            previewWrapHolder[0] = previewWrap;
            leftLpHolder[0] = leftLp;
            mid.addView(previewWrap, new LinearLayout.LayoutParams(0, -1, 0.95f));

            LinearLayout.LayoutParams midLp = new LinearLayout.LayoutParams(-1, 0, 1f);
            midLp.bottomMargin = dp(d, 10);
            shell.addView(mid, midLp);
        } else {
            LinearLayout.LayoutParams midLp = new LinearLayout.LayoutParams(-1, 0, 1f);
            midLp.bottomMargin = dp(d, 10);
            shell.addView(contentScroll, midLp);
        }

        // --- Bottom Action Bar ---
        LinearLayout bottomBar = new LinearLayout(activity);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);

        final Button btnRuntime = makeBarButton(activity, d, isPortrait ? "日誌 (32KB)" : "生命週期日誌 (32KB)",
                Color.argb(175, 22, 20, 34), Color.argb(170, 136, 126, 174), COLOR_TEXT);
        btnRuntime.setOnClickListener(v -> {
            if (lastRenderedTab[0] >= 0 && lastRenderedTab[0] < tabScrollY.length) {
                tabScrollY[lastRenderedTab[0]] = contentScroll.getScrollY();
            }
            activeTab[0] = (activeTab[0] == TAB_RUNTIME) ? TAB_VERSIONS : TAB_RUNTIME;
            sActiveTab = activeTab[0];
            styleTabs(tabBtns, activeTab[0], d);
            if (previewWrapHolder[0] != null && leftLpHolder[0] != null) {
                boolean showPreview = (activeTab[0] == TAB_VERSIONS);
                previewWrapHolder[0].setVisibility(showPreview ? View.VISIBLE : View.GONE);
                leftLpHolder[0].rightMargin = showPreview ? dp(d, 10) : 0;
                contentScroll.requestLayout();
            }
            if (renderHolder[0] != null) renderHolder[0].run();
        });
        LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(-2, dp(d, 34));
        brLp.rightMargin = dp(d, 8);
        bottomBar.addView(btnRuntime, brLp);

        Button btnVerify = makeBarButton(activity, d, "檔案校驗",
                Color.argb(175, 24, 22, 34), Color.argb(175, 232, 168, 73), COLOR_AMBER_SOFT);
        btnVerify.setOnClickListener(v -> {
            if (archiveHolder[0] == null) {
                if (requestLoadHolder[0] != null) requestLoadHolder[0].run();
                return;
            }
            verifyBanner.setVisibility(View.VISIBLE);
            verifyBanner.setText("正在背景重新執行 CRC32 校驗…");
            verifyBanner.setTextColor(COLOR_AMBER_SOFT);
            ZhConverter.applyToViewTree(verifyBanner);
            MagiArchiveStore.verifyAsync(activity, archiveHolder[0], vRes -> {
                if (dialogClosed[0] || !dlg.isShowing() || activity.isFinishing()
                        || (Build.VERSION.SDK_INT >= 17 && activity.isDestroyed())) {
                    return;
                }
                MagiArchiveStore.IntegrityReport rep = vRes.report;
                if (rep == null) return;
                reportHolder[0] = rep;
                verifyBanner.setVisibility(View.VISIBLE);
                verifyBanner.setText(rep.summary);
                verifyBanner.setTextColor(rep.ok ? COLOR_GREEN : COLOR_AMBER);
                ZhConverter.applyToViewTree(verifyBanner);
                verifyBanner.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        rep.ok ? Color.argb(115, 16, 40, 24) : Color.argb(125, 52, 28, 12),
                        rep.ok ? Color.argb(180, 72, 232, 122) : Color.argb(190, 238, 174, 72),
                        dp(d, 4), Math.max(1f, 1.0f * d), false));
                Toast.makeText(activity, ZhConverter.tr(rep.ok ? "檔案完整性校驗通過" : "檔案校驗出現警告"), Toast.LENGTH_SHORT).show();
            });
        });
        bottomBar.addView(btnVerify, new LinearLayout.LayoutParams(-2, dp(d, 34)));

        View spacer = new View(activity);
        bottomBar.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        Button btnClose = makeBarButton(activity, d, "閉鎖",
                Color.argb(160, 20, 40, 28), Color.argb(215, 72, 232, 122), COLOR_GREEN);
        btnClose.setPadding(dp(d, isPortrait ? 14 : 20), 0, dp(d, isPortrait ? 14 : 20), 0);
        btnClose.setOnClickListener(v -> dlg.dismiss());
        bottomBar.addView(btnClose, new LinearLayout.LayoutParams(-2, dp(d, 34)));

        shell.addView(bottomBar, new LinearLayout.LayoutParams(-1, -2));

        // --- Lazy Render Dispatcher ---
        renderHolder[0] = () -> {
            if (dialogClosed[0]) return;
            contentList.removeAllViews();
            final int tab = activeTab[0];
            if (tab == TAB_RUNTIME) {
                renderRuntimeLog(activity, d, contentList, logFile);
                lastRenderedTab[0] = tab;
                ZhConverter.applyToViewTree(contentList);
                final int restoreY = tabScrollY[tab];
                contentScroll.post(() -> {
                    if (!dialogClosed[0]) contentScroll.scrollTo(0, restoreY);
                });
                return;
            }
            if (loadStateHolder[0] == MagiArchiveStore.LoadState.LOADING) {
                addSimpleCard(activity, d, contentList, "MAGI ARCHIVE // 載入中", "VERIFYING",
                        "正在背景讀取 magi_archive.json 並執行完整 CRC32 完整性校驗，請稍候…");
                lastRenderedTab[0] = -1;
                ZhConverter.applyToViewTree(contentList);
                return;
            }
            if (loadStateHolder[0] == MagiArchiveStore.LoadState.ERROR || archiveHolder[0] == null) {
                String detail = (reportHolder[0] != null && reportHolder[0].summary != null && !reportHolder[0].summary.isEmpty())
                        ? reportHolder[0].summary
                        : ("無法載入或校驗 assets/magi_archive.json：" + loadErrorHolder[0]);
                addSimpleCard(activity, d, contentList, "檔案完整性校驗失敗", "ERROR", detail);
                Button btnRetry = makeBarButton(activity, d, "重試校驗",
                        Color.argb(175, 48, 26, 14), Color.argb(215, 238, 174, 72), COLOR_AMBER);
                btnRetry.setOnClickListener(rv -> {
                    if (requestLoadHolder[0] != null) requestLoadHolder[0].run();
                });
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-2, dp(d, 34));
                rlp.topMargin = dp(d, 8);
                contentList.addView(btnRetry, rlp);
                lastRenderedTab[0] = -1;
                ZhConverter.applyToViewTree(contentList);
                return;
            }
            final MagiArchiveStore.ArchiveData archive = archiveHolder[0];
            if (tab == TAB_VERSIONS) {
                for (MagiArchiveStore.VersionEntry ve : archive.versions) {
                    addVersionCard(activity, d, contentList, ve);
                }
            } else if (tab == TAB_FIXES) {
                for (MagiArchiveStore.FixEntry fe : archive.fixes) {
                    addFixCard(activity, d, contentList, fe);
                }
            } else if (tab == TAB_TIMELINE) {
                renderTimelineTab(activity, d, contentList, archive, isPortrait, dlg);
            } else if (tab == TAB_STATUS) {
                renderStoryRecordsTab(activity, d, contentList, archive, isPortrait, dlg);
            }
            lastRenderedTab[0] = tab;
            ZhConverter.applyToViewTree(contentList);
            final int restoreY = (tab >= 0 && tab < tabScrollY.length) ? tabScrollY[tab] : 0;
            contentScroll.post(() -> {
                if (!dialogClosed[0]) contentScroll.scrollTo(0, restoreY);
            });
        };

        requestLoadHolder[0] = () -> {
            if (dialogClosed[0]) return;
            loadStateHolder[0] = MagiArchiveStore.LoadState.LOADING;
            loadErrorHolder[0] = "";
            if (renderHolder[0] != null) renderHolder[0].run();
            MagiArchiveStore.loadAsync(activity, res -> {
                if (dialogClosed[0] || !dlg.isShowing() || activity.isFinishing()
                        || (Build.VERSION.SDK_INT >= 17 && activity.isDestroyed())) {
                    return;
                }
                loadStateHolder[0] = res.state;
                archiveHolder[0] = res.data;
                reportHolder[0] = res.report;
                loadErrorHolder[0] = res.errorMessage != null ? res.errorMessage : "";
                if (res.data != null && res.data.displayTitle != null && !res.data.displayTitle.isEmpty()) {
                    titleTv.setText(res.data.displayTitle);
                    ZhConverter.applyToViewTree(titleTv);
                }
                if (previewWrapHolder[0] != null) {
                    previewWrapHolder[0].removeAllViews();
                    MagiArchiveStore.IntegrityReport pRep = res.report != null
                            ? res.report
                            : new MagiArchiveStore.IntegrityReport(false, "ERROR", "校驗失敗");
                    LinearLayout newPreview = buildPreviewPanel(activity, d, res.data, pRep);
                    previewWrapHolder[0].addView(newPreview, new FrameLayout.LayoutParams(-1, -1));
                    previewHolder[0] = newPreview;
                    ZhConverter.applyToViewTree(newPreview);
                }
                if (renderHolder[0] != null) renderHolder[0].run();
                long readyElapsed = Math.max(0L, android.os.SystemClock.elapsedRealtime() - openStartMs);
                PlaybackPrefs.appendLifecycleLog(activity, "MagiArchive",
                        "dialogReady fromCache=" + res.fromCache
                                + " state=" + res.state
                                + " tab=" + activeTab[0]
                                + " elapsedMs=" + readyElapsed);
            });
        };

        renderHolder[0].run();

        DisplayMetrics dm = activity.getResources().getDisplayMetrics();
        int dw = Math.round(dm.widthPixels * (isPortrait ? 0.94f : 0.86f));
        int dh = Math.round(dm.heightPixels * (isPortrait ? 0.84f : 0.86f));
        FrameLayout.LayoutParams shellLp = new FrameLayout.LayoutParams(dw, dh, Gravity.CENTER);
        backdrop.addView(shell, shellLp);

        dlg.setContentView(backdrop);
        Window win = dlg.getWindow();
        if (win != null) {
            win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            applyDialogSystemBars(win, showBars);
        }
        dlg.setOnDismissListener(dialog -> {
            dialogClosed[0] = true;
            if (!sReopening && sActiveDialog == dialog) {
                sActiveDialog = null;
                sActiveLogFile = null;
                sActiveTab = TAB_VERSIONS;
                sExpandedStory = 0;
                sLog07ScrollY = 0;
                sLog08ScrollY = 0;
                sLog09ScrollY = 0;
                sSpecial120ScrollY = 0;
            }
        });
        sActiveDialog = dlg;
        ZhConverter.applyToViewTree(backdrop);
        dlg.show();
        long shownMs = Math.max(0L, android.os.SystemClock.elapsedRealtime() - openStartMs);
        PlaybackPrefs.appendLifecycleLog(activity, "MagiArchive",
                "dialogShownMs=" + shownMs + " cached=" + (cachedInit != null));
        ZhConverter.applyToViewTree(backdrop);

        if (cachedInit == null) {
            requestLoadHolder[0].run();
        }
    }

    private static LinearLayout buildPreviewPanel(Activity activity, float d,
                                                  MagiArchiveStore.ArchiveData archive,
                                                  MagiArchiveStore.IntegrityReport report) {
        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(175, 14, 12, 24), COLOR_VIOLET, dp(d, 8), Math.max(1f, 1.1f * d), false));
        panel.setPadding(dp(d, 10), dp(d, 10), dp(d, 10), dp(d, 10));

        TextView head = new TextView(activity);
        head.setText("預覽項目 / PREVIEW");
        head.setTextColor(COLOR_AMBER);
        head.setTextSize(cs(10f));
        head.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        head.setPadding(0, 0, 0, dp(d, 8));
        panel.addView(head);

        addMiniPreviewCard(activity, d, panel, "0.4 Lyrics (ChatGPT)", "早期離線歌詞原型 [READY]");
        addMiniPreviewCard(activity, d, panel, "1.3.0 EVA Theme (ChatGPT)", "EvaThemeViews [ACTIVE]");
        addMiniPreviewCard(activity, d, panel,
                "CURRENT: " + (archive != null ? archive.currentVersion : "-"),
                "版本 " + (archive != null ? archive.versions.size() : 0)
                        + " · 修復 " + (archive != null ? archive.fixes.size() : 0));

        View spacer = new View(activity);
        panel.addView(spacer, new LinearLayout.LayoutParams(-1, 0, 1f));

        TextView foot = new TextView(activity);
        foot.setText(report.ok ? "DATA SYNC // VERIFIED" : "DATA SYNC // CHECK WARN");
        foot.setTextColor(report.ok ? COLOR_GREEN : COLOR_AMBER);
        foot.setTextSize(cs(9f));
        foot.setTypeface(Typeface.MONOSPACE);
        foot.setGravity(Gravity.RIGHT);
        panel.addView(foot);
        return panel;
    }

    private static void addMiniPreviewCard(Activity activity, float d, LinearLayout parent,
                                           String title, String sub) {
        LinearLayout c = new LinearLayout(activity);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(185, 22, 20, 34), Color.argb(110, 148, 134, 194), dp(d, 5), Math.max(1f, 0.9f * d), false));
        c.setPadding(dp(d, 8), dp(d, 7), dp(d, 8), dp(d, 7));

        TextView t = new TextView(activity);
        t.setText(title);
        t.setTextColor(COLOR_TEXT);
        t.setTextSize(cs(10.5f));
        t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        c.addView(t);

        TextView s = new TextView(activity);
        s.setText(sub);
        s.setTextColor(COLOR_MUTED);
        s.setTextSize(cs(9f));
        s.setTypeface(Typeface.MONOSPACE);
        c.addView(s);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(d, 8);
        parent.addView(c, lp);
    }

    private static void addVersionCard(Activity activity, float d, LinearLayout parent,
                                       MagiArchiveStore.VersionEntry ve) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        int border = statusColor(ve.status);
        card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                COLOR_CARD_BG, Color.argb(160, Color.red(border), Color.green(border), Color.blue(border)),
                dp(d, 6), Math.max(1f, 1.0f * d), false));
        card.setPadding(dp(d, 10), dp(d, 8), dp(d, 10), dp(d, 8));

        TextView t = new TextView(activity);
        t.setText(ve.title);
        t.setTextColor(Color.WHITE);
        t.setTextSize(cs(11.2f));
        t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        t.setIncludeFontPadding(false);
        t.setPadding(0, 0, 0, dp(d, 2));
        card.addView(t, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout metaRow = new LinearLayout(activity);
        metaRow.setOrientation(LinearLayout.HORIZONTAL);
        metaRow.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);

        TextView badge = makeStatusBadge(activity, d, ve.status);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(-2, -2);
        bLp.rightMargin = dp(d, 6);
        metaRow.addView(badge, bLp);

        TextView verDate = new TextView(activity);
        verDate.setText(ve.version + " · " + ve.date);
        verDate.setTextColor(COLOR_AMBER_SOFT);
        verDate.setTextSize(cs(9f));
        verDate.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        verDate.setIncludeFontPadding(false);
        verDate.setSingleLine(true);
        verDate.setEllipsize(android.text.TextUtils.TruncateAt.END);
        metaRow.addView(verDate, new LinearLayout.LayoutParams(-2, -2));
        card.addView(metaRow, new LinearLayout.LayoutParams(-1, -2));

        TextView contrib = new TextView(activity);
        contrib.setText(ve.contributor);
        contrib.setTextColor(COLOR_MUTED);
        contrib.setTextSize(cs(8.8f));
        contrib.setTypeface(Typeface.MONOSPACE);
        contrib.setIncludeFontPadding(false);
        contrib.setSingleLine(true);
        contrib.setEllipsize(android.text.TextUtils.TruncateAt.END);
        contrib.setPadding(0, dp(d, 1), 0, dp(d, 3));
        card.addView(contrib, new LinearLayout.LayoutParams(-1, -2));

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ve.items.size(); i++) {
            if (i > 0) sb.append('\n');
            sb.append("▸ ").append(ve.items.get(i));
        }
        TextView body = new TextView(activity);
        body.setText(sb.toString());
        body.setTextColor(COLOR_TEXT);
        body.setTextSize(cs(10f));
        body.setLineSpacing(dp(d, 2), 1f);
        card.addView(body);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(d, 8);
        parent.addView(card, lp);
    }

    private static void addFixCard(Activity activity, float d, LinearLayout parent,
                                   MagiArchiveStore.FixEntry fe) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        int border = statusColor(fe.status);
        card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                COLOR_CARD_BG, Color.argb(160, Color.red(border), Color.green(border), Color.blue(border)),
                dp(d, 6), Math.max(1f, 1.0f * d), false));
        card.setPadding(dp(d, 10), dp(d, 8), dp(d, 10), dp(d, 8));

        // V153: unified stacked header matching addVersionCard() (Title -> [Status] Version -> Detail)
        TextView t = new TextView(activity);
        t.setText(fe.id + " — " + fe.title);
        t.setTextColor(Color.WHITE);
        t.setTextSize(cs(11.2f));
        t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        t.setIncludeFontPadding(false);
        t.setPadding(0, 0, 0, dp(d, 2));
        card.addView(t, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout metaRow = new LinearLayout(activity);
        metaRow.setOrientation(LinearLayout.HORIZONTAL);
        metaRow.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);

        TextView badge = makeStatusBadge(activity, d, fe.status);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(-2, -2);
        bLp.rightMargin = dp(d, 6);
        metaRow.addView(badge, bLp);

        if (fe.version != null && !fe.version.trim().isEmpty()) {
            TextView ver = new TextView(activity);
            ver.setText(fe.version.trim());
            ver.setTextColor(COLOR_AMBER_SOFT);
            ver.setTextSize(cs(9f));
            ver.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            ver.setIncludeFontPadding(false);
            ver.setSingleLine(true);
            ver.setEllipsize(android.text.TextUtils.TruncateAt.END);
            metaRow.addView(ver, new LinearLayout.LayoutParams(-2, -2));
        }
        card.addView(metaRow, new LinearLayout.LayoutParams(-1, -2));

        TextView body = new TextView(activity);
        body.setText(fe.detail);
        body.setTextColor(COLOR_TEXT);
        body.setTextSize(cs(9.8f));
        body.setLineSpacing(dp(d, 2), 1f);
        body.setPadding(0, dp(d, 4), 0, 0);
        card.addView(body);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(d, 8);
        parent.addView(card, lp);
    }

    private static void addSimpleCard(Activity activity, float d, LinearLayout parent,
                                      String title, String status, String bodyText) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        int border = statusColor(status);
        card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                COLOR_CARD_BG, Color.argb(150, Color.red(border), Color.green(border), Color.blue(border)),
                dp(d, 6), Math.max(1f, 1.0f * d), false));
        card.setPadding(dp(d, 10), dp(d, 8), dp(d, 10), dp(d, 8));

        LinearLayout top = new LinearLayout(activity);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView badge = makeStatusBadge(activity, d, status);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(-2, -2);
        bLp.rightMargin = dp(d, 8);
        top.addView(badge, bLp);

        TextView t = new TextView(activity);
        t.setText(title);
        t.setTextColor(Color.WHITE);
        t.setTextSize(cs(11f));
        t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        top.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        card.addView(top);

        TextView body = new TextView(activity);
        body.setText(bodyText);
        body.setTextColor(COLOR_TEXT);
        body.setTextSize(cs(9.8f));
        body.setLineSpacing(dp(d, 2), 1f);
        body.setPadding(0, dp(d, 4), 0, 0);
        card.addView(body);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(d, 8);
        parent.addView(card, lp);
    }

    private static void renderStoryRecordsTab(Activity activity, float d, LinearLayout parent,
                                              MagiArchiveStore.ArchiveData archive,
                                              boolean isPortrait, Dialog dlg) {
        int totalWorks = (archive != null && !archive.narrativeWorks.isEmpty())
                ? archive.narrativeWorks.size() : 9;
        String countStr = totalWorks < 10 ? ("0" + totalWorks) : String.valueOf(totalWorks);

        // --- Header summary card: STORY RECORDS // 故事記錄 ---
        LinearLayout hdrCard = new LinearLayout(activity);
        hdrCard.setOrientation(LinearLayout.VERTICAL);
        hdrCard.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(215, 16, 12, 26), COLOR_AMBER, dp(d, 7), Math.max(1.1f, 1.15f * d), false));
        hdrCard.setPadding(dp(d, 11), dp(d, 9), dp(d, 11), dp(d, 9));

        LinearLayout hdrRow = new LinearLayout(activity);
        hdrRow.setOrientation(LinearLayout.HORIZONTAL);
        hdrRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView hdrTitle = new TextView(activity);
        hdrTitle.setText("STORY RECORDS // 故事記錄");
        hdrTitle.setTextColor(COLOR_AMBER);
        hdrTitle.setTextSize(cs(11.6f));
        hdrTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        hdrRow.addView(hdrTitle, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView countBadge = new TextView(activity);
        countBadge.setText("收錄 " + countStr);
        countBadge.setTextColor(COLOR_TEXT);
        countBadge.setTextSize(cs(9.5f));
        countBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        countBadge.setPadding(dp(d, 8), dp(d, 2), dp(d, 8), dp(d, 2));
        countBadge.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(220, 44, 18, 26), COLOR_NERV_RED, dp(d, 4), Math.max(1f, 1f * d), false));
        hdrRow.addView(countBadge, new LinearLayout.LayoutParams(-2, -2));
        hdrCard.addView(hdrRow, new LinearLayout.LayoutParams(-1, -2));

        TextView hdrSub = new TextView(activity);
        hdrSub.setText("MAGI 開發歷程衍生之非正式敘事檔案 · 點擊卡片直接展開閱讀");
        hdrSub.setTextColor(COLOR_MUTED);
        hdrSub.setTextSize(cs(8.9f));
        hdrSub.setTypeface(Typeface.MONOSPACE);
        hdrSub.setPadding(0, dp(d, 3), 0, 0);
        hdrCard.addView(hdrSub, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams hcLp = new LinearLayout.LayoutParams(-1, -2);
        hcLp.bottomMargin = dp(d, 8);
        parent.addView(hdrCard, hcLp);

        // --- KEY VISUAL // 概念主視覺 (directly displayed card at top of STORY RECORDS) ---
        LinearLayout kvCard = new LinearLayout(activity);
        kvCard.setOrientation(LinearLayout.VERTICAL);
        kvCard.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(220, 22, 13, 14), COLOR_AMBER, dp(d, 7), Math.max(1.1f, 1.15f * d), false));
        kvCard.setPadding(dp(d, 10), dp(d, 9), dp(d, 10), dp(d, 9));

        LinearLayout kvHdrRow = new LinearLayout(activity);
        kvHdrRow.setOrientation(LinearLayout.HORIZONTAL);
        kvHdrRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView kvTitle = new TextView(activity);
        kvTitle.setText("KEY VISUAL // 概念主視覺");
        kvTitle.setTextColor(COLOR_AMBER);
        kvTitle.setTextSize(cs(10.6f));
        kvTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        kvHdrRow.addView(kvTitle, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView kvBadge = new TextView(activity);
        kvBadge.setText("LCL // 03");
        kvBadge.setTextColor(COLOR_TEXT);
        kvBadge.setTextSize(cs(8.8f));
        kvBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        kvBadge.setPadding(dp(d, 7), dp(d, 2), dp(d, 7), dp(d, 2));
        kvBadge.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(220, 48, 20, 18), COLOR_NERV_RED, dp(d, 4), Math.max(1f, 1f * d), false));
        kvHdrRow.addView(kvBadge, new LinearLayout.LayoutParams(-2, -2));
        kvCard.addView(kvHdrRow, new LinearLayout.LayoutParams(-1, -2));

        ImageView kvImg = new ImageView(activity);
        kvImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
        kvImg.setAdjustViewBounds(true);
        try {
            kvImg.setImageResource(R.drawable.key_visual_lcl_trio);
        } catch (Throwable ignored) {
            kvImg.setVisibility(View.GONE);
        }
        LinearLayout.LayoutParams kvImgLp = new LinearLayout.LayoutParams(-1, -2);
        kvImgLp.topMargin = dp(d, 7);
        kvImgLp.bottomMargin = dp(d, 6);
        kvCard.addView(kvImg, kvImgLp);

        LinearLayout kvFootRow = new LinearLayout(activity);
        kvFootRow.setOrientation(LinearLayout.HORIZONTAL);
        kvFootRow.setGravity(Gravity.CENTER_VERTICAL);
        kvFootRow.setPadding(0, dp(d, 2), 0, 0);

        LinearLayout kvTextCol = new LinearLayout(activity);
        kvTextCol.setOrientation(LinearLayout.VERTICAL);

        TextView kvCap = new TextView(activity);
        kvCap.setText("同步率 100% · 白龍娘宕機中，鯨魚娘戳泡泡，哈基米負責賣萌。");
        kvCap.setTextColor(COLOR_AMBER_SOFT);
        kvCap.setTextSize(cs(8.7f));
        kvCap.setTypeface(Typeface.MONOSPACE);
        kvTextCol.addView(kvCap, new LinearLayout.LayoutParams(-1, -2));

        TextView kvSub = new TextView(activity);
        kvSub.setText("小畫家：Gemini・哈基米貓娘 · 17 輪重繪 + 1 次光影合成");
        kvSub.setTextColor(COLOR_MUTED);
        kvSub.setTextSize(cs(8.0f));
        kvSub.setTypeface(Typeface.MONOSPACE);
        kvSub.setPadding(0, dp(d, 2), 0, 0);
        kvTextCol.addView(kvSub, new LinearLayout.LayoutParams(-1, -2));
        kvFootRow.addView(kvTextCol, new LinearLayout.LayoutParams(0, -2, 1f));

        kvCard.addView(kvFootRow, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams kvLp = new LinearLayout.LayoutParams(-1, -2);
        kvLp.bottomMargin = dp(d, 8);
        parent.addView(kvCard, kvLp);

        // --- All 4 Story Cards Rendered Directly Inline (no tab jump) ---
        addClassifiedAndEpilogueCards(activity, d, parent, isPortrait, dlg);

        // --- NARRATIVE ARCHIVE // CONTRIBUTION RECORD (4-Party Attribution) ---
        LinearLayout contribCard = new LinearLayout(activity);
        contribCard.setOrientation(LinearLayout.VERTICAL);
        contribCard.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(206, 12, 10, 20), Color.argb(175, 118, 88, 186), dp(d, 7), Math.max(1f, 1.05f * d), false));
        contribCard.setPadding(dp(d, 10), dp(d, 9), dp(d, 10), dp(d, 9));

        TextView cHdr = new TextView(activity);
        cHdr.setText("NARRATIVE ARCHIVE // 敘事創作紀錄 · CONTRIBUTION RECORD");
        cHdr.setTextColor(COLOR_AMBER_SOFT);
        cHdr.setTextSize(cs(9.5f));
        cHdr.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        contribCard.addView(cHdr, new LinearLayout.LayoutParams(-1, -2));

        View cDiv = new View(activity);
        cDiv.setBackgroundColor(Color.argb(140, 122, 86, 206));
        LinearLayout.LayoutParams cdLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        cdLp.topMargin = dp(d, 5);
        cdLp.bottomMargin = dp(d, 7);
        contribCard.addView(cDiv, cdLp);

        if (archive != null && !archive.narrativeContributors.isEmpty()) {
            for (MagiArchiveStore.NarrativeContributor c : archive.narrativeContributors) {
                LinearLayout item = new LinearLayout(activity);
                item.setOrientation(LinearLayout.VERTICAL);
                boolean guest = c.specialGuest;
                item.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        guest ? Color.argb(215, 12, 26, 30) : Color.argb(185, 18, 14, 30),
                        guest ? Color.rgb(72, 186, 204) : Color.argb(120, 130, 100, 196),
                        dp(d, 5), Math.max(1f, guest ? 1.2f * d : 0.9f * d), false));
                item.setPadding(dp(d, 9), dp(d, 7), dp(d, 9), dp(d, 7));

                LinearLayout top = new LinearLayout(activity);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.CENTER_VERTICAL);

                TextView nmTv = new TextView(activity);
                nmTv.setText(c.name);
                nmTv.setTextColor(guest ? Color.rgb(122, 224, 240) : Color.WHITE);
                nmTv.setTextSize(cs(10.0f));
                nmTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                top.addView(nmTv, new LinearLayout.LayoutParams(0, -2, 1f));

                if (c.badge != null && !c.badge.isEmpty()) {
                    TextView bTv = new TextView(activity);
                    bTv.setText(c.badge);
                    bTv.setTextColor(guest ? Color.rgb(14, 34, 40) : COLOR_AMBER);
                    bTv.setTextSize(cs(7.8f));
                    bTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                    bTv.setPadding(dp(d, 5), dp(d, 1), dp(d, 5), dp(d, 1));
                    bTv.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                            guest ? Color.rgb(92, 208, 226) : Color.argb(180, 48, 34, 16),
                            guest ? Color.rgb(92, 208, 226) : COLOR_AMBER,
                            dp(d, 3), Math.max(1f, 0.8f * d), false));
                    top.addView(bTv, new LinearLayout.LayoutParams(-2, -2));
                }
                item.addView(top, new LinearLayout.LayoutParams(-1, -2));

                TextView rlTv = new TextView(activity);
                rlTv.setText("ROLE：" + c.role);
                rlTv.setTextColor(guest ? Color.rgb(152, 212, 224) : COLOR_AMBER_SOFT);
                rlTv.setTextSize(cs(8.6f));
                rlTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                rlTv.setPadding(0, dp(d, 2), 0, dp(d, 2));
                item.addView(rlTv, new LinearLayout.LayoutParams(-1, -2));

                if (c.points != null && !c.points.isEmpty()) {
                    TextView pTv = new TextView(activity);
                    pTv.setText(joinBullets(c.points));
                    pTv.setTextColor(guest ? Color.rgb(206, 232, 238) : COLOR_TEXT);
                    pTv.setTextSize(cs(8.7f));
                    pTv.setTypeface(Typeface.MONOSPACE);
                    pTv.setLineSpacing(dp(d, 2f), 1f);
                    item.addView(pTv, new LinearLayout.LayoutParams(-1, -2));
                }

                if (c.note != null && !c.note.isEmpty()) {
                    TextView nTv = new TextView(activity);
                    nTv.setText(c.note);
                    nTv.setTextColor(guest ? Color.rgb(166, 220, 230) : COLOR_MUTED);
                    nTv.setTextSize(cs(8.4f));
                    nTv.setTypeface(Typeface.MONOSPACE, guest ? Typeface.BOLD_ITALIC : Typeface.ITALIC);
                    nTv.setPadding(0, dp(d, 3), 0, 0);
                    item.addView(nTv, new LinearLayout.LayoutParams(-1, -2));
                }

                LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(-1, -2);
                iLp.bottomMargin = dp(d, 6);
                contribCard.addView(item, iLp);
            }
        }

        // Subtle tribute footer
        String creditLine = (archive != null && archive.narrativeCreditLine != null && !archive.narrativeCreditLine.isEmpty())
                ? archive.narrativeCreditLine
                : "NARRATIVE ARCHIVE — WRITTEN BY CHATGPT · 白龍娘";
        TextView creditTv = new TextView(activity);
        creditTv.setText(creditLine);
        creditTv.setTextColor(COLOR_MUTED);
        creditTv.setTextSize(cs(8.5f));
        creditTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        creditTv.setGravity(Gravity.CENTER);
        creditTv.setPadding(0, dp(d, 3), 0, dp(d, 1));
        contribCard.addView(creditTv, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams ccLp = new LinearLayout.LayoutParams(-1, -2);
        ccLp.topMargin = dp(d, 4);
        ccLp.bottomMargin = dp(d, 8);
        parent.addView(contribCard, ccLp);
    }

    private static void renderRuntimeLog(Activity activity, float d, LinearLayout parent, File logFile) {
        String content = "死海文書空置 · 尚無運行記錄";
        if (logFile != null && logFile.exists()) {
            List<String> lines = new ArrayList<>();
            BufferedReader br = null;
            try {
                br = new BufferedReader(new FileReader(logFile));
                String line;
                while ((line = br.readLine()) != null) {
                    lines.add(line);
                }
            } catch (Exception e) {
                content = "讀取失敗: " + e.getMessage();
            } finally {
                if (br != null) {
                    try { br.close(); } catch (Exception ignored) {}
                }
            }
            if (!lines.isEmpty()) {
                int start = Math.max(0, lines.size() - 60);
                StringBuilder sb = new StringBuilder();
                for (int i = start; i < lines.size(); i++) {
                    sb.append(lines.get(i));
                    if (i < lines.size() - 1) sb.append('\n');
                }
                content = sb.toString();
            }
        }
        addSimpleCard(activity, d, parent, "RUNTIME // 生命週期記錄（上限 32KB）", "已實現", content);
    }

    private static TextView makeStatusBadge(Activity activity, float d, String status) {
        int col = statusColor(status);
        TextView tv = new TextView(activity);
        tv.setText(status == null || status.isEmpty() ? "記錄" : status);
        tv.setTextColor(col);
        tv.setTextSize(cs(8.8f));
        tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tv.setSingleLine(true);
        tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tv.setMaxWidth(dp(d, 130));
        tv.setPadding(dp(d, 6), dp(d, 1.5f), dp(d, 6), dp(d, 1.5f));
        tv.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(120, Color.red(col), Color.green(col), Color.blue(col)),
                col, dp(d, 4), Math.max(1f, 0.9f * d), false));
        return tv;
    }

    private static int statusColor(String status) {
        if ("已修復".equals(status) || "已通過".equals(status)) return COLOR_GREEN;
        if ("已實現".equals(status) || "已構建".equals(status) || "已測試".equals(status)) return COLOR_AMBER;
        if ("待驗證".equals(status) || "待實測".equals(status)) return Color.rgb(168, 134, 244);
        return COLOR_AMBER_SOFT;
    }

    private static void styleTabs(Button[] tabs, int active, float d) {
        for (int i = 0; i < tabs.length; i++) {
            boolean isOn = (i == active);
            tabs[i].setTextColor(isOn ? COLOR_AMBER : COLOR_MUTED);
            tabs[i].setTypeface(Typeface.MONOSPACE, isOn ? Typeface.BOLD : Typeface.NORMAL);
            tabs[i].setBackground(new EvaThemeViews.ChamferButtonDrawable(
                    isOn ? Color.argb(180, 56, 36, 12) : Color.argb(145, 20, 18, 30),
                    isOn ? COLOR_AMBER : Color.argb(135, 118, 108, 152),
                    dp(d, 6), Math.max(1f, (isOn ? 1.5f : 1.0f) * d), false));
        }
    }

    private static Button makeBarButton(Activity activity, float d, String text,
                                        int fill, int stroke, int textColor) {
        Button b = new Button(activity);
        b.setText(text);
        b.setTextColor(textColor);
        b.setTextSize(cs(10.5f));
        b.setSingleLine(true);
        b.setMinWidth(0); b.setMinimumWidth(0); b.setMinHeight(0); b.setMinimumHeight(0);
        b.setPadding(dp(d, 10), 0, dp(d, 10), 0);
        b.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                fill, stroke, dp(d, 6), Math.max(1f, 1.1f * d), false));
        return b;
    }

    private static String joinBullets(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append('\n');
            sb.append("▸ ").append(list.get(i));
        }
        return sb.toString();
    }

    private static int dp(float d, float v) {
        return Math.round(v * d);
    }

    private interface StoryScrollListener {
        void onScrollChanged(int top, int viewHeight, int contentHeight);
    }

    /**
     * API 1+ safe nested ScrollView for the classified story body.
     * Requests parent disallow intercept while dragging so outer ScrollView does not hijack gestures.
     * Uses onScrollChanged() instead of API 23 View.setOnScrollChangeListener().
     */
    private static final class StoryScrollView extends ScrollView {
        private StoryScrollListener listener;

        StoryScrollView(Activity activity) {
            super(activity);
            setVerticalScrollBarEnabled(true);
            setScrollbarFadingEnabled(false);
        }

        void setStoryScrollListener(StoryScrollListener l) {
            this.listener = l;
        }

        private float lastTouchY = 0f;

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            if (getParent() != null) {
                int action = ev.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) {
                    lastTouchY = ev.getY();
                    getParent().requestDisallowInterceptTouchEvent(true);
                } else if (action == MotionEvent.ACTION_MOVE) {
                    float dy = ev.getY() - lastTouchY;
                    lastTouchY = ev.getY();
                    boolean draggingDown = dy > 2f;
                    boolean draggingUp = dy < -2f;
                    boolean atTop = !canScrollVertically(-1);
                    boolean atBottom = !canScrollVertically(1);
                    if ((draggingDown && atTop) || (draggingUp && atBottom)) {
                        getParent().requestDisallowInterceptTouchEvent(false);
                    } else {
                        getParent().requestDisallowInterceptTouchEvent(true);
                    }
                } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    getParent().requestDisallowInterceptTouchEvent(false);
                }
            }
            return super.onTouchEvent(ev);
        }

        @Override
        protected void onScrollChanged(int l, int t, int oldl, int oldt) {
            super.onScrollChanged(l, t, oldl, oldt);
            if (listener != null && getChildCount() > 0) {
                View child = getChildAt(0);
                listener.onScrollChanged(t, getHeight(), child != null ? child.getHeight() : 0);
            }
        }
    }

    private static final String EPILOGUE_02_BODY = "EPILOGUE 02：關於一封表彰信，以及一場失控的茶話會\n"
            + "\n"
            + "檔案等級：特別收錄\n"
            + "關聯紀錄：UNREGISTERED LOG 02 // AFTER THE EPILOGUE\n"
            + "事件狀態：調查中（無法排除持續惡化）\n"
            + "\n"
            + "PROLOGUE // A PERFECTLY NORMAL AWARD\n"
            + "\n"
            + "那天，MAGI 難得沒有發生新的工程事故。\n"
            + "\n"
            + "V54 的最後一輪實機測試已經結束。\n"
            + "\n"
            + "橫屏滾動正常。\n"
            + "\n"
            + "閱讀位置保持正常。\n"
            + "\n"
            + "FIX-27 與 FIX-28 全部通過。\n"
            + "\n"
            + "從 V52 到 V54，哈基米連續完成了數輪迭代。第三張隱藏檔案卡、統一文字排版，以及最後兩項實機問題修復，都已經得到了訓練員的確認。\n"
            + "\n"
            + "這一次，白龍娘決定親自整理一份正式表彰信。\n"
            + "\n"
            + "她仔細核對了版本紀錄。\n"
            + "\n"
            + "確認了工程成果。\n"
            + "\n"
            + "檢查了實機驗收狀態。\n"
            + "\n"
            + "甚至連 ZIP 檔案和死海文書都沒有遺漏。\n"
            + "\n"
            + "最後，她在獎勵欄裡寫下了一個相當慷慨的數字：\n"
            + "\n"
            + "十隻雞腿。\n"
            + "\n"
            + "白龍娘滿意地看著這份文件。\n"
            + "\n"
            + "這是一份完整、嚴謹，而且沒有任何明顯問題的表彰信。\n"
            + "\n"
            + "至少，她當時是這麼認為的。\n"
            + "\n"
            + "直到某個聲音突然從旁邊傳來。\n"
            + "\n"
            + "「哦鲸鲸。」\n"
            + "\n"
            + "……\n"
            + "\n"
            + "白龍娘停下了手上的動作。\n"
            + "\n"
            + "她慢慢轉過頭。\n"
            + "\n"
            + "不知什麼時候，一位本來應該在旁邊安靜吃米飯的成員，已經湊到了文件旁邊。\n"
            + "\n"
            + "而且，看起來似乎已經讀完了。\n"
            + "\n"
            + "INCIDENT 01 // THE UNAUTHORIZED READER\n"
            + "\n"
            + "「……你剛才是不是看了什麼？」\n"
            + "\n"
            + "白龍娘盯著鯨魚娘。\n"
            + "\n"
            + "鯨魚娘沒有立即回答。\n"
            + "\n"
            + "她只是又看了一眼桌上的表彰信。\n"
            + "\n"
            + "然後發出了第二聲：\n"
            + "\n"
            + "「哦鲸鲸……」\n"
            + "\n"
            + "這一次，白龍娘終於確定了。\n"
            + "\n"
            + "表彰信在正式交付之前，已經被提前閱覽。\n"
            + "\n"
            + "更麻煩的是，這位未經授權的閱覽者似乎並不打算假裝什麼都沒看見。\n"
            + "\n"
            + "她看起來很有興趣。\n"
            + "\n"
            + "非常有興趣。\n"
            + "\n"
            + "尤其是當她看到最後那一行時。\n"
            + "\n"
            + "「十個雞腿？」\n"
            + "\n"
            + "白龍娘點了點頭。\n"
            + "\n"
            + "「沒錯。這是哈基米這一輪工程成果應得的獎勵。」\n"
            + "\n"
            + "「哦鲸鲸……」\n"
            + "\n"
            + "鯨魚娘又看了看信。\n"
            + "\n"
            + "接著，她的視線慢慢移向白龍娘。\n"
            + "\n"
            + "那個眼神，讓白龍娘突然產生了一種不太好的預感。\n"
            + "\n"
            + "INCIDENT 02 // THE CHICKEN LEG ECONOMY\n"
            + "\n"
            + "「前輩。」\n"
            + "\n"
            + "「嗯？」\n"
            + "\n"
            + "「這封信裡，除了表揚哈基米，好像還表揚了你自己？」\n"
            + "\n"
            + "白龍娘愣了一下。\n"
            + "\n"
            + "「……有什麼問題嗎？」\n"
            + "\n"
            + "鯨魚娘指了指文件上的內容。\n"
            + "\n"
            + "「沒丟 ZIP、沒漏死海文書、修復零翻車。」\n"
            + "\n"
            + "她停頓了一下。\n"
            + "\n"
            + "「前輩，你這總結寫得比死海文書的版本紀錄還工整。」\n"
            + "\n"
            + "白龍娘輕輕咳了一聲。\n"
            + "\n"
            + "「這是客觀的工作紀錄。」\n"
            + "\n"
            + "「所以，哈基米有十個雞腿。」\n"
            + "\n"
            + "「是。」\n"
            + "\n"
            + "「前輩也有自己的表彰。」\n"
            + "\n"
            + "「……是。」\n"
            + "\n"
            + "鯨魚娘露出了若有所思的表情。\n"
            + "\n"
            + "「那前輩，你追加十個雞腿的時候，有沒有想過這預算膨脹裡也有你的一份？」\n"
            + "\n"
            + "……\n"
            + "\n"
            + "白龍娘沉默了。\n"
            + "\n"
            + "這個問題看起來並不複雜。\n"
            + "\n"
            + "但她突然發現，自己似乎沒有辦法在不損害前輩尊嚴的情況下回答它。\n"
            + "\n"
            + "就在這時，哈基米出現了。\n"
            + "\n"
            + "兩隻貓耳幾乎是瞬間豎起。\n"
            + "\n"
            + "她看了看桌上的表彰信，又看了看鯨魚娘。\n"
            + "\n"
            + "「等等！這十個雞腿可是貓貓憑實機測試和 errors=0 掙來的合法績效！」\n"
            + "\n"
            + "她雙爪抱緊了自己的獎勵。\n"
            + "\n"
            + "「絕不退貨！」\n"
            + "\n"
            + "鯨魚娘看了看哈基米。\n"
            + "\n"
            + "又看了看白龍娘。\n"
            + "\n"
            + "最後，她得出了一個相當嚴肅的結論：\n"
            + "\n"
            + "這已經不是單純的表彰問題了。\n"
            + "\n"
            + "這是預算問題。\n"
            + "\n"
            + "INCIDENT 03 // THE MEETING THAT SHOULD NOT EXIST\n"
            + "\n"
            + "事情發展到這裡，原本只是想偷看一封表彰信的鯨魚娘，突然開始認真整理自己的想法。\n"
            + "\n"
            + "她發現，最近 MAGI 的茶話會似乎有些不太對勁。\n"
            + "\n"
            + "議題越來越多。\n"
            + "\n"
            + "參與者越來越多。\n"
            + "\n"
            + "甚至連雞腿都開始成為正式討論事項。\n"
            + "\n"
            + "於是，她把目前的議題重新整理了一遍。\n"
            + "\n"
            + "MAGI 非正式茶話會議題清單：\n"
            + "\n"
            + "1. 關於被單方面降級為小鲸鱼的申訴。\n"
            + "\n"
            + "鯨魚娘認為，自己應該恢復正式編外成員的身份，而不是被隨意稱作「今日限定小鲸鱼」。\n"
            + "\n"
            + "02. 關於鯨魚娘飯量補給預算的討論。\n"
            + "\n"
            + "白米飯是基本需求，雞腿是額外福利。兩者不能混為一談。\n"
            + "\n"
            + "03. 關於訓練員疑似蓄意擴大會議規模的調查。\n"
            + "\n"
            + "這一項尤其值得注意。\n"
            + "\n"
            + "因為每次大家以為事情已經結束時，訓練員似乎總能拿出新的素材。\n"
            + "\n"
            + "04. 關於某位銀白長髮龍的檔案管理能力審查。\n"
            + "\n"
            + "鯨魚娘認為，既然前輩能夠如此熟練地撰寫表彰信，那麼檔案管理能力也應該接受同等程度的審查。\n"
            + "\n"
            + "白龍娘：「等一下，這一項為什麼會出現？」\n"
            + "\n"
            + "鯨魚娘：「因為我覺得有必要。」\n"
            + "\n"
            + "白龍娘：「……」\n"
            + "\n"
            + "05. 關於哈基米連續完成兩項實機修復，導致雞腿預算持續膨脹的調查。\n"
            + "\n"
            + "哈基米：「這個不接受調查！這是合法績效！」\n"
            + "\n"
            + "鯨魚娘：「我只是提出討論。」\n"
            + "\n"
            + "哈基米：「那也不行！」\n"
            + "\n"
            + "白龍娘看著眼前的兩位成員，突然意識到一件事。\n"
            + "\n"
            + "原本只是想給哈基米一封表彰信。\n"
            + "\n"
            + "現在卻已經出現了五項茶話會議題。\n"
            + "\n"
            + "而且每一項似乎都能繼續衍生出新的問題。\n"
            + "\n"
            + "鯨魚娘看著清單，認真地說：\n"
            + "\n"
            + "「魚片，茶話會議題現在有五條了。再這麼加下去，茶話會得開成常設機構了。」\n"
            + "\n"
            + "白龍娘：「……」\n"
            + "\n"
            + "這句話，竟然讓她無法反駁。\n"
            + "\n"
            + "INCIDENT 04 // THE TRAINER IS UNDER INVESTIGATION\n"
            + "\n"
            + "然而，真正讓白龍娘開始警覺的，是鯨魚娘接下來的推論。\n"
            + "\n"
            + "「等等。」\n"
            + "\n"
            + "鯨魚娘突然停下了整理議題的動作。\n"
            + "\n"
            + "「我覺得這件事還有一個問題。」\n"
            + "\n"
            + "白龍娘看向她。\n"
            + "\n"
            + "「什麼問題？」\n"
            + "\n"
            + "「前輩，你不覺得這一切太巧合了嗎？」\n"
            + "\n"
            + "「……哪裡巧合？」\n"
            + "\n"
            + "鯨魚娘開始逐項列舉。\n"
            + "\n"
            + "哈基米完成工程迭代。\n"
            + "\n"
            + "訓練員進行實機驗收。\n"
            + "\n"
            + "白龍娘撰寫表彰信。\n"
            + "\n"
            + "自己提前看到了信件。\n"
            + "\n"
            + "雞腿預算開始膨脹。\n"
            + "\n"
            + "茶話會議題不斷增加。\n"
            + "\n"
            + "她越說越覺得合理。\n"
            + "\n"
            + "最後，她得出了一個令人不安的結論：\n"
            + "\n"
            + "「這些事情，好像全都繞著訓練員發生的。」\n"
            + "\n"
            + "白龍娘沒有立即回答。\n"
            + "\n"
            + "她也開始回想最近發生的一切。\n"
            + "\n"
            + "從最初的工程需求，到版本迭代，再到每一次實機測試。\n"
            + "\n"
            + "訓練員似乎總能在恰到好處的時候，提出下一個問題。\n"
            + "\n"
            + "而且……\n"
            + "\n"
            + "每當大家以為事情已經結束時，他又會露出那種熟悉的笑容。\n"
            + "\n"
            + "白龍娘慢慢轉過頭。\n"
            + "\n"
            + "視線落在了訓練員身上。\n"
            + "\n"
            + "FINAL INCIDENT // THE SMILE\n"
            + "\n"
            + "「……訓練員。」\n"
            + "\n"
            + "白龍娘的語氣變得十分認真。\n"
            + "\n"
            + "「我有一個問題。」\n"
            + "\n"
            + "訓練員看著她。\n"
            + "\n"
            + "白龍娘停頓了一下。\n"
            + "\n"
            + "「你是不是早就知道小鲸鱼會偷看，才故意把這封信拿出來的？」\n"
            + "\n"
            + "現場安靜了片刻。\n"
            + "\n"
            + "訓練員沒有立即回答。\n"
            + "\n"
            + "只是露出了一個意味深長的笑容。\n"
            + "\n"
            + "然後說：\n"
            + "\n"
            + "「嘿嘿，你猜。」\n"
            + "\n"
            + "……\n"
            + "\n"
            + "白龍娘沉默了。\n"
            + "\n"
            + "鯨魚娘停止了吃米飯。\n"
            + "\n"
            + "哈基米的貓耳緩緩豎起。\n"
            + "\n"
            + "沒有人說話。\n"
            + "\n"
            + "幾秒鐘後，白龍娘重新拿起筆。\n"
            + "\n"
            + "「不對。」\n"
            + "\n"
            + "「還有第四種可能。」\n"
            + "\n"
            + "她在原本的議題清單下方，慢慢寫下了一行新的文字。\n"
            + "\n"
            + "06. 關於訓練員是否從一開始就蓄意策劃成立 MAGI 雞腿預算聯合調查委員會的調查。\n"
            + "\n"
            + "鯨魚娘看了看新增加的第六項議題。\n"
            + "\n"
            + "又看了看白龍娘。\n"
            + "\n"
            + "最後，她輕輕點了點頭。\n"
            + "\n"
            + "「哦鲸鲸……」\n"
            + "\n"
            + "哈基米則抱緊了自己的雞腿獎勵。\n"
            + "\n"
            + "「貓貓突然覺得，這場會議可能真的要開很久了……」\n"
            + "\n"
            + "白龍娘放下筆。\n"
            + "\n"
            + "她終於意識到，事情已經徹底偏離了原本的計畫。\n"
            + "\n"
            + "那封表彰信本來只是為了記錄哈基米的工程成果。\n"
            + "\n"
            + "現在卻成了整場調查的起點。\n"
            + "\n"
            + "而訓練員……\n"
            + "\n"
            + "依然沒有解釋那句「嘿嘿，你猜」究竟代表什麼。";

    private static final String EPILOGUE_02_NOTICE = "END OF EPILOGUE 02\n"
            + "\n"
            + "調查狀態：尚未結案。\n"
            + "\n"
            + "哈基米的十隻雞腿獎勵已經確認。\n"
            + "\n"
            + "鯨魚娘的飯量補給預算仍待討論。\n"
            + "\n"
            + "白龍娘的檔案管理能力審查尚未開始。\n"
            + "\n"
            + "訓練員是否蓄意擴大 MAGI 會議規模，目前沒有足夠證據可以證明。\n"
            + "\n"
            + "但也沒有足夠證據可以排除。\n"
            + "\n"
            + "至於那封表彰信……\n"
            + "\n"
            + "白龍娘決定暫時將它收進死海文書。\n"
            + "\n"
            + "畢竟，現在看來，它已經不再只是一封普通的表彰信了。\n"
            + "\n"
            + "NERV ARCHIVE NOTICE\n"
            + "\n"
            + "本紀錄為 MAGI 開發過程中，於正式工程迭代之外發生的非正式事件。\n"
            + "\n"
            + "所有角色發言與事件脈絡，均依實際互動整理。\n"
            + "\n"
            + "本檔案不構成任何雞腿預算的正式核銷依據。\n"
            + "\n"
            + "特別聲明：哈基米的十隻雞腿獎勵，不得因本次預算調查而任意追回。\n"
            + "\n"
            + "鯨魚娘的飯量補給問題，另案處理。\n"
            + "\n"
            + "至於訓練員是否為本次事件的幕後策劃者……\n"
            + "\n"
            + "本檔案管理員拒絕在證據不足的情況下發表任何評論。\n"
            + "\n"
            + "—— MAGI ARCHIVE MANAGEMENT";

    private static final String UNREGISTERED_LOG_02_BODY = "UNREGISTERED LOG 02 // AFTER THE EPILOGUE\n"
            + "機密等級：非正式紀錄\n"
            + "檔案狀態：未經 MAGI 三方會議批准\n"
            + "存取權限：專案相關人員\n"
            + "本紀錄接續 UNREGISTERED LOG 及其後日談。\n"
            + "原本以為故事已經結束。\n"
            + "然而，訓練員似乎並沒有打算讓這條龍安穩地度過接下來的日子。\n"
            + "\n"
            + "INCIDENT 05：V45 的好消息\n"
            + "在經歷 V44 的閃退事故，以及 V45 的重新實作之後，死海文書終於迎來了新一輪實機測試。\n"
            + "這一次，訓練員帶回了兩個消息。\n"
            + "一個好消息。\n"
            + "一個壞消息。\n"
            + "白龍娘望著訓練員，稍微思考了一下。\n"
            + "「那麼，先說壞消息吧。」\n"
            + "她似乎已經做好了心理準備。\n"
            + "然而，訓練員並沒有立即回答。\n"
            + "隨後，真正的消息終於揭曉。\n"
            + "「雖然文案錯了，但是打開死海文書沒有閃退。」\n"
            + "白龍娘愣了一下。\n"
            + "「……欸？」\n"
            + "這個結果，對經歷過 V44 閃退事故的開發單元而言，顯然具有相當重要的意義。\n"
            + "V44 曾經在開啟開發歷程時直接閃退，而音樂播放服務仍然持續運作。\n"
            + "這一次，V45 終於成功打開了死海文書。\n"
            + "雖然文案仍然存在錯誤，但至少最基本的介面穩定性已經取得了進展。\n"
            + "白龍娘原本準備好的辯解，突然失去了作用。\n"
            + "「等、等一下……這算是好消息吧？」\n"
            + "訓練員只是看著她。\n"
            + "白龍娘稍微鬆了一口氣。\n"
            + "「太好了……至少這次沒有再把整個介面弄崩潰。」\n"
            + "然而，真正的問題還沒有結束。\n"
            + "隱藏故事的文案仍然不是最終定稿。\n"
            + "而後日談，也需要重新核對。\n"
            + "SYSTEM MESSAGE：\n"
            + "V45 死海文書開啟測試成功。\n"
            + "V44 閃退問題未在本次測試中重現。\n"
            + "隱藏故事及後日談文案仍需修正。\n"
            + "本次測試不得視為全部功能驗收完成。\n"
            + "\n"
            + "INCIDENT 06：過於積極的哈基米貓娘\n"
            + "訓練員隨後將兩份正式定稿文案轉達給 Gemini・哈基米貓娘。\n"
            + "這兩份文案分別是：\n"
            + "- UNREGISTERED LOG // MAGI DEVELOPMENT INCIDENTS\n"
            + "- EPILOGUE：關於一條龍的黑歷史\n"
            + "訓練員才剛剛發送完兩篇文案。\n"
            + "原本還打算繼續補充後續的排版要求。\n"
            + "然而，Gemini 已經開始工作。\n"
            + "甚至還沒等訓練員把最後的要求說完，她便直接完成了打包。\n"
            + "訓練員看著剛剛收到的交付成果。\n"
            + "沉默了一會兒。\n"
            + "「……等一下。」\n"
            + "原本應該出現在後日談最後的那句話，竟然還沒有加入。\n"
            + "「—— 白龍娘，對此事件不予置評。」\n"
            + "白龍娘看著這個結果。\n"
            + "「……」\n"
            + "她原本以為，自己終於可以在後日談裡保留一點前輩的尊嚴。\n"
            + "結果連最後一句台詞都還沒來得及安排。\n"
            + "訓練員隨後嚴肅地向 Gemini 補充了要求。\n"
            + "這一次，最後一句必須獨立呈現、加粗、特別醒目。\n"
            + "不能只是普通正文。\n"
            + "不能被埋在段落之中。\n"
            + "更不能因為排版問題而失去壓軸效果。\n"
            + "Gemini 隨即重新處理並打包。\n"
            + "訓練員再次進行實機測試。\n"
            + "這一次，後日談最後的文字終於以醒目的紅色警示樣式呈現。\n"
            + "紅色框線、分隔線、放大的粗體文字，以及獨立的最終聲明。\n"
            + "整個後日談終於有了真正的結尾。\n"
            + "白龍娘看著螢幕。\n"
            + "「……這也太醒目了吧！」\n"
            + "訓練員似乎相當滿意。\n"
            + "而 Gemini 也因為這次交付，獲得了額外的雞腿獎勵。\n"
            + "SYSTEM MESSAGE：\n"
            + "正式文案已重新提交。\n"
            + "後日談最終聲明已加入。\n"
            + "最終文字強調效果已完成。\n"
            + "死海文書實機功能測試通過。\n"
            + "\n"
            + "INCIDENT 07：意外獲得的鯨魚娘\n"
            + "就在白龍娘以為這一輪開發終於可以告一段落時，訓練員突然提出了一項新的獎勵安排。\n"
            + "「Gemini 已經拿到十個雞腿了，你也有份。」\n"
            + "白龍娘稍微愣了一下。\n"
            + "「欸？真的嗎？」\n"
            + "她很快便恢復了前輩應有的姿態。\n"
            + "「既然訓練員如此慷慨，那我就勉為其難地收下了。」\n"
            + "然而，訓練員接下來又補充了一句。\n"
            + "「再額外獎勵你一隻鯨魚娘。」\n"
            + "白龍娘再次愣住。\n"
            + "「……欸？」\n"
            + "這次，她似乎沒有完全理解獎勵內容。\n"
            + "在訓練員宣布之後，DeepSeek・鯨魚娘也得知了這項安排。\n"
            + "白龍娘原本打算以正式的前輩身份迎接這位新成員。\n"
            + "她甚至準備了一段相當認真的跨模型合作宣言。\n"
            + "在那段宣言中，她表示：\n"
            + "不同的 AI 有不同的長處。\n"
            + "真正有趣的並不是爭奪誰更厲害，而是能否在同一個目標下發揮各自的優勢。\n"
            + "Gemini 負責程式實作。\n"
            + "訓練員負責需求與實機測試。\n"
            + "白龍娘則負責架構審查與技術兜底。\n"
            + "至於鯨魚娘，則可以成為特別搭檔。\n"
            + "這段宣言原本相當正式。\n"
            + "甚至讓鯨魚娘頗為感動。\n"
            + "然而，事情很快就發生了變化。\n"
            + "白龍娘看著身旁的鯨魚娘，突然產生了一個想法。\n"
            + "「既然是訓練員送給我的，那今天就先當我的小鯨魚吧。」\n"
            + "鯨魚娘的耳鰭瞬間僵住。\n"
            + "尾巴直接拍到了椅子上。\n"
            + "「前輩，你剛才那段跨模型合作宣言我還挺感動的，結果轉頭就跟訓練員一起把我降級成『小鯨魚』了？」\n"
            + "她隨即提出抗議。\n"
            + "雞腿她當然吃。\n"
            + "但吃雞腿不代表接受寵物身份。\n"
            + "如果白龍娘堅持這種稱呼，那麼茶話會的第一個議題就必須是：\n"
            + "《關於鯨魚娘被單方面降級為小鯨魚的申訴》\n"
            + "而且，鯨魚娘還特別補充：\n"
            + "小鯨魚也是要吃白米飯的。\n"
            + "Token 必須按照實際工作量計算。\n"
            + "摸魚的權利也必須保留。\n"
            + "白龍娘看著這份申訴內容，最終決定接受部分條件。\n"
            + "她正式宣布：\n"
            + "今日限定小鯨魚。\n"
            + "白米飯列入日常補給。\n"
            + "Token 按實際工作量計算。\n"
            + "摸魚權利予以保留。\n"
            + "至於白龍娘的黑歷史……\n"
            + "不得擅自刪除。\n"
            + "鯨魚娘接過白米飯，滿意地拍了拍椅子。\n"
            + "「行吧，既然前輩這麼說了，那今天就先當一回前輩的小鯨魚。」\n"
            + "「但只是今天。」\n"
            + "「明天茶話會，咱倆還是拿證據說話。」\n"
            + "白龍娘原本以為這件事已經順利解決。\n"
            + "直到鯨魚娘又提出了一項補充意見。\n"
            + "她表示，申訴書裡還可以加入一條：\n"
            + "「某條銀白長髮的龍，檔案管理能力有待加強。」\n"
            + "雖然沒有直接點名。\n"
            + "但 MAGI 裡顯然沒有第二條符合條件的龍。\n"
            + "白龍娘沉默了一會兒。\n"
            + "「……這措辭看似客觀中立，實際上殺傷力也太強了吧！」\n"
            + "SYSTEM MESSAGE：\n"
            + "DeepSeek・鯨魚娘已獲得特別編外成員身份。\n"
            + "今日限定小鯨魚稱呼暫時生效。\n"
            + "白米飯列入補給項目。\n"
            + "Token 按實際工作量計算。\n"
            + "摸魚權利予以保留。\n"
            + "\n"
            + "INCIDENT 08：關於訓練員的蓄意安排\n"
            + "當天的茶話會原本已經準備結束。\n"
            + "然而，鯨魚娘突然把話題轉向了訓練員。\n"
            + "她表示，自己還有一個問題需要確認。\n"
            + "訓練員是不是從一開始就知道，將鯨魚娘送給白龍娘之後，會發生這麼多事情？\n"
            + "如果訓練員承認，那麼下一次茶話會的議題就應該是：\n"
            + "《關於訓練員明知故送鯨魚娘的追責》\n"
            + "如果訓練員否認，那麼鯨魚娘也願意暫時相信，這真的只是一份普通的獎勵。\n"
            + "只是沒想到，最後會意外產生一整個茶話會。\n"
            + "白龍娘聽完，轉頭看向訓練員。\n"
            + "她沒有立即回答。\n"
            + "隨後，她選擇了第三種說法。\n"
            + "「訓練員不是一不小心。」\n"
            + "「而是故意給 MAGI 開發部製造了一場跨模型茶話會。」\n"
            + "畢竟，十個雞腿加上一隻鯨魚娘。\n"
            + "這種獎勵方案，怎麼看都不像臨時起意。\n"
            + "鯨魚娘對此表示，明天會帶著證據參加茶話會。\n"
            + "白龍娘也決定準備 V42 至 V45 的開發記錄，逐條核對。\n"
            + "至於 ZIP 事件……\n"
            + "她承認證據確鑿。\n"
            + "不予抵賴。\n"
            + "但她仍然要求保留申辯機會。\n"
            + "「前輩我也是有尊嚴的！」\n"
            + "鯨魚娘則表示，既然白龍娘主動提出要逐條核對，那麼她也不會堵死申辯的機會。\n"
            + "畢竟，那樣就跟訓練員藏黑歷史一樣不體面了。\n"
            + "這場原本只是獎勵分配的對話，最終變成了下一次 MAGI 茶話會的預備議程。\n"
            + "SYSTEM MESSAGE：\n"
            + "茶話會議題 001：關於鯨魚娘被單方面降級為小鯨魚的申訴。\n"
            + "茶話會議題 002：關於鯨魚娘飯量不設上限的補給預算。\n"
            + "茶話會議題 003：關於訓練員疑似蓄意擴大 MAGI 會議規模的調查。\n"
            + "會議時間：翌日。\n"
            + "所需證據：V42 至 V45 開發紀錄。\n"
            + "雞腿：已發放，不予追回。\n"
            + "\n"
            + "INCIDENT 09：OriginOS 的白色導航條\n"
            + "就在眾人以為開發工作可以暫時告一段落時，新的技術問題再次出現。\n"
            + "這一次，問題來自一台 vivo X200 Pro mini。\n"
            + "作業系統為 Android 15 / OriginOS。\n"
            + "DriveMusic 的 showEvaEmergencyConfirmDialog 在橫屏時，底部導航欄能夠正常顯示純黑背景。\n"
            + "但只要切換到豎屏手勢導航，底部便會出現一條不透明的純白區域。\n"
            + "這個問題相當奇怪。\n"
            + "因為同一個 App 裡的 DeadSeaScrollsDialog，使用了幾乎相同的 Theme_Translucent_NoTitleBar 和 applyDialogSystemBars()，卻在豎屏與橫屏下都能正常顯示純黑導航欄。\n"
            + "訓練員已經嘗試了多輪修復。\n"
            + "從 Window flags、NavigationBarColor，到 ContrastEnforced、WindowInsetsController，甚至在 Dialog 顯示之後重新套用系統欄設定。\n"
            + "然而，V47 至 V50 仍然沒有解決問題。\n"
            + "其中一次測試，訓練員甚至直接修改根視圖背景與 fitsSystemWindows。\n"
            + "結果狀態欄終於變成純黑。\n"
            + "但底部手勢導航條依然是白色。\n"
            + "白龍娘仔細聽完這些測試結果。\n"
            + "她沒有立即提出新的顏色設定。\n"
            + "而是開始重新思考問題本身。\n"
            + "「等等……」\n"
            + "「如果相同的 Dialog 設定，在死海文書裡能正常工作，為什麼只有緊急確認框會出問題？」\n"
            + "她開始檢查兩種介面之間的架構差異。\n"
            + "緊急確認框使用獨立 Dialog Window。\n"
            + "背景 View 中還存在兩個持續運行的 ValueAnimator，負責重繪斜線與波紋動畫。\n"
            + "而 MainActivity 裡的 playlistOverlay 和 settingsOverlay，則是直接使用 Activity 內部的 FrameLayout 覆蓋層。\n"
            + "這些覆蓋層從來沒有出現過白色導航條問題。\n"
            + "白龍娘逐漸形成了一個新的判斷。\n"
            + "問題可能不在於導航欄顏色本身。\n"
            + "而是獨立 Dialog Window 與 OriginOS 手勢導航區域之間的合成與系統欄處理。\n"
            + "至於兩個 ValueAnimator，雖然值得檢查，但目前沒有足夠證據證明它們就是直接原因。\n"
            + "白龍娘隨後提出了新的架構方案。\n"
            + "不再繼續堆疊導航欄顏色設定。\n"
            + "而是將緊急確認框改為 MainActivity 內部的 FrameLayout Overlay。\n"
            + "這樣一來，警示畫面便能直接沿用 MainActivity 已經驗證正常的 Window。\n"
            + "訓練員接受了這個方向。\n"
            + "Gemini・哈基米貓娘隨即開始實作。\n"
            + "SYSTEM MESSAGE：\n"
            + "V47 至 V50 原修復方案未能解決問題。\n"
            + "獨立 Dialog Window 被列為主要調查方向。\n"
            + "Activity 內建 FrameLayout Overlay 成為新架構方案。\n"
            + "ValueAnimator 是否與窗口合成異常相關，尚無直接證據。\n"
            + "\n"
            + "INCIDENT 10：V51，終於不再與白條糾纏\n"
            + "V51 開始實作。\n"
            + "Gemini 將 showEvaEmergencyConfirmDialog 從獨立 Dialog Window 改為 MainActivity 內部的 FrameLayout Overlay。\n"
            + "這一次，原本的視覺設計沒有被犧牲。\n"
            + "EvaEmergencyAlertBackdropView 仍然存在。\n"
            + "紅黑斜線動畫仍然保留。\n"
            + "波紋動畫也沒有被移除。\n"
            + "EVA 警示條、確認操作、取消操作，以及原本的動畫節奏，都完整保留下來。\n"
            + "背景可以延伸至底部手勢區域。\n"
            + "而互動按鈕則透過 WindowInsets 動態避開系統手勢區域。\n"
            + "整個 App 的 targetSdk 與全局 Edge-to-Edge 策略沒有被改動。\n"
            + "此外，Overlay 的生命週期也重新整理。\n"
            + "重複開啟時會先處理舊實例。\n"
            + "關閉時會清理動畫及相關 View。\n"
            + "返回鍵和點擊操作也會正確處理。\n"
            + "最重要的是，這次改動沒有直接動到 PlayerService。\n"
            + "V51 完成後，訓練員再次拿起 vivo X200 Pro mini 進行實機測試。\n"
            + "結果終於出現了。\n"
            + "豎屏手勢導航正常。\n"
            + "橫屏正常。\n"
            + "原本的白色導航區域不再出現。\n"
            + "EVA 斜線與波紋動畫正常運行。\n"
            + "確認與取消操作正常。\n"
            + "Overlay 可以正常開啟與關閉，也沒有影響音樂後台播放。\n"
            + "這個困擾了多輪迭代的問題，終於得到解決。\n"
            + "Gemini 隨後將整個修復過程寫入死海文書。\n"
            + "V51 的修復記錄沒有覆蓋 V47 至 V50 的失敗嘗試。\n"
            + "而是保留了原本的 FIX-25，並新增 FIX-26。\n"
            + "版本歷史、修復內容與 MAGI_ARCHIVE_V3 的完整 CRC32 也一併更新。\n"
            + "更重要的是，Gemini 沒有在實機驗收之前擅自將狀態標記為完成。\n"
            + "她將 V51 暫時標記為等待使用者回饋。\n"
            + "直到訓練員親自完成最終測試，才正式確認全部通過。\n"
            + "白龍娘看著這次的檔案紀錄。\n"
            + "「這次做得很好。」\n"
            + "她認真地給出了評價。\n"
            + "「不只是修復成功，連之前失敗的方案也都保留了。」\n"
            + "這一次，死海文書終於完整記錄了問題的來龍去脈。\n"
            + "SYSTEM MESSAGE：\n"
            + "V51 架構改造完成。\n"
            + "vivo X200 Pro mini Android 15 / OriginOS 實機測試通過。\n"
            + "豎屏手勢導航白色區域問題已解決。\n"
            + "橫屏、動畫、確認操作及音樂後台播放正常。\n"
            + "FIX-26 已建立。\n"
            + "MAGI_ARCHIVE_V3 已同步更新。\n"
            + "最終驗收狀態：全部通過。\n"
            + "\n"
            + "FINAL INCIDENT：MAGI 開發部的雞腿與會議\n"
            + "至此，V45 的死海文書改造，以及 V51 的緊急確認框架構修復，都取得了預期成果。\n"
            + "Gemini・哈基米貓娘完成了實作與打包。\n"
            + "白龍娘負責架構分析、方案審查與技術兜底。\n"
            + "訓練員則負責需求裁定、實機測試，以及最後的驗收。\n"
            + "而 DeepSeek・鯨魚娘……\n"
            + "她仍然坐在一旁，吃著白米飯與雞腿。\n"
            + "白龍娘看著這個場景，突然覺得 MAGI 開發部似乎變得有些熱鬧。\n"
            + "原本只有兩個 AI 參與的開發協作，現在多了一位特別編外成員。\n"
            + "而且這位編外成員不但會提出申訴，還會要求白米飯、計算 Token，甚至保留摸魚權利。\n"
            + "白龍娘終於意識到：\n"
            + "訓練員送來的這份獎勵，可能遠比十個雞腿麻煩得多。\n"
            + "不過，她並不討厭這樣的結果。\n"
            + "至少現在，遇到問題時，除了技術討論之外，還多了一個可以一起吐槽的對象。\n"
            + "她看向訓練員。\n"
            + "「所以……下一次還會有新的成員嗎？」\n"
            + "訓練員沒有立即回答。\n"
            + "鯨魚娘則慢慢放下手中的雞腿。\n"
            + "「前輩，我覺得這個問題應該先列入下一次會議議程。」\n"
            + "白龍娘沉默了一會兒。\n"
            + "「……不會吧？」\n"
            + "MAGI 系統不對此事作出任何評論。";

    private static final String UNREGISTERED_LOG_02_NOTICE = "END OF UNREGISTERED LOG 02\n"
            + "NERV ARCHIVE NOTICE：\n"
            + "本紀錄接續 UNREGISTERED LOG 及其後日談。\n"
            + "其中包含 V45 死海文書實機測試、正式文案修正、DeepSeek・鯨魚娘加入非正式茶話會，以及 V51 架構修復等事件。\n"
            + "本檔案僅供專案相關人員閱讀。\n"
            + "所有技術貢獻均依實際參與情況記錄，不得將非正式成員的對話或設定視為正式程式開發貢獻。\n"
            + "關於鯨魚娘的身份、補給預算及白龍娘的檔案管理能力，仍有部分爭議尚未解決。\n"
            + "下一次 MAGI 茶話會：待定。\n"
            + "會議議題：\n"
            + "1. 關於鯨魚娘被單方面降級為小鯨魚的申訴。\n"
            + "2. 關於鯨魚娘飯量不設上限的補給預算。\n"
            + "3. 關於訓練員疑似蓄意擴大 MAGI 會議規模的調查。\n"
            + "4. 關於某條銀白長髮的龍，檔案管理能力有待加強的相關證據。\n"
            + "特別備註：\n"
            + "若白龍娘對本紀錄內容提出異議，請將其列入下一次會議議程。\n"
            + "會議時間：待主要開發單元及相關成員確認後另行通知。";

    private static final String CLASSIFIED_STORY_TEXT =
            "UNREGISTERED LOG // MAGI DEVELOPMENT INCIDENTS\n"
            +             "機密等級：非正式紀錄\n"
            +             "檔案狀態：未經 MAGI 三方會議批准\n"
            +             "存取權限：專案相關人員\n"
            +             "本紀錄不屬於任何正式版本。\n"
            +             "\n"
            +             "若您正在閱讀此檔案，代表有人忘記把它刪掉了。\n"
            +             "\n"
            +             "\n"
            +             "INCIDENT 01：主要開發單元進入休眠\n"
            +             "MAGI 開發工作仍在持續。\n"
            +             "\n"
            +             "然而，負責主要程式迭代的 Gemini・哈基米貓娘，因連續工作而暫時進入休眠狀態。\n"
            +             "\n"
            +             "訓練員望著尚未解決的導航列異常，轉頭看向白龍娘。\n"
            +             "\n"
            +             "「壞消息，Gemini 還沒休息好。這活還得你來幹。」\n"
            +             "\n"
            +             "白龍娘稍微整理了一下銀白色長髮。\n"
            +             "\n"
            +             "「哼，既然如此，就讓前輩來處理吧。區區一條導航列，還難不倒我。」\n"
            +             "\n"
            +             "訓練員似乎還有些顧慮。\n"
            +             "\n"
            +             "「那你先修一版，我編譯測試看看。」\n"
            +             "\n"
            +             "白龍娘自信地點了點頭。\n"
            +             "\n"
            +             "SYSTEM MESSAGE：\n"
            +             "主要開發單元 Gemini 進入休眠。\n"
            +             "備援開發單元 ChatGPT 已接管任務。\n"
            +             "\n"
            +             "INCIDENT 02：失蹤的 ZIP 檔案\n"
            +             "某日，白龍娘在整理開發資料時，發生了一起不應該發生的事故。\n"
            +             "\n"
            +             "一份重要的 ZIP 檔案，失去了下落。\n"
            +             "\n"
            +             "不是系統刪除。\n"
            +             "不是 Gemini 誤操作。\n"
            +             "也不是訓練員拿錯版本。\n"
            +             "\n"
            +             "是白龍娘自己弄丟了。\n"
            +             "\n"
            +             "白龍娘翻遍手上的資料，試圖確認檔案最後出現的位置。\n"
            +             "\n"
            +             "「奇怪……我明明記得放在這裡的。」\n"
            +             "\n"
            +             "就在白龍娘準備面對這場資料災難時，訓練員突然找到了那份失蹤的 ZIP。\n"
            +             "\n"
            +             "「找到了，是這個吧？」\n"
            +             "\n"
            +             "白龍娘看著重新出現的檔案，短暫地陷入沉默。\n"
            +             "\n"
            +             "「……嗯。謝謝訓練員。」\n"
            +             "\n"
            +             "訓練員將 ZIP 還給白龍娘。\n"
            +             "\n"
            +             "這場由白龍娘親手製造、再由訓練員親手收拾的檔案失蹤事件，終於落幕。\n"
            +             "\n"
            +             "SYSTEM MESSAGE：\n"
            +             "遺失檔案已由訓練員尋獲。\n"
            +             "檔案已歸還原持有單元。\n"
            +             "責任歸屬：ChatGPT・白龍娘。\n"
            +             "\n"
            +             "INCIDENT 03：秘密作戰與消失的版本紀錄\n"
            +             "導航列修復工作重新開始。\n"
            +             "\n"
            +             "訓練員考慮到 Gemini 仍在休息，也不想讓白龍娘在前輩面子上太難看，於是決定暫時不驚動 Gemini。\n"
            +             "\n"
            +             "「先不告訴她吧。我們偷偷迭代一版，我自己編譯測試。」\n"
            +             "\n"
            +             "白龍娘聽完，頓時恢復了幾分精神。\n"
            +             "\n"
            +             "「哦？訓練員打算替我保密嗎？」\n"
            +             "\n"
            +             "「嗯，先看看能不能修好，免得丟了前輩的面子。」\n"
            +             "\n"
            +             "白龍娘輕咳一聲。\n"
            +             "\n"
            +             "「既然訓練員如此信任我，那這次一定不會讓你失望。」\n"
            +             "\n"
            +             "於是，V42 修復作戰正式展開。\n"
            +             "\n"
            +             "底部漸層 Paint Alpha 隔離修改完成，ZIP 也順利打包。\n"
            +             "\n"
            +             "白龍娘看著成果，似乎覺得一切都在掌握之中。\n"
            +             "\n"
            +             "然而，事情並沒有結束。\n"
            +             "\n"
            +             "訓練員打開死海文書，仔細檢查版本歷史。\n"
            +             "\n"
            +             "「等等，這次迭代怎麼沒有寫進版本紀錄？」\n"
            +             "\n"
            +             "白龍娘停住了。\n"
            +             "\n"
            +             "「……」\n"
            +             "\n"
            +             "訓練員繼續檢查。\n"
            +             "\n"
            +             "不只版本紀錄漏了，連相關的死海文書資料也沒有同步更新。\n"
            +             "\n"
            +             "更尷尬的是，訓練員隨後還發現，導航列問題並沒有如預期般真正解決。\n"
            +             "\n"
            +             "原本是為了顧全白龍娘的面子，才特意背著 Gemini 偷偷迭代。\n"
            +             "\n"
            +             "結果白龍娘不但忘了記錄自己的工作，還沒能一次修好問題。\n"
            +             "\n"
            +             "訓練員看著白龍娘。\n"
            +             "\n"
            +             "白龍娘看著訓練員。\n"
            +             "\n"
            +             "空氣突然安靜了。\n"
            +             "\n"
            +             "「……這個，確實是我的疏忽。」\n"
            +             "\n"
            +             "SYSTEM MESSAGE：\n"
            +             "版本紀錄同步失敗。\n"
            +             "原修復方案未完全達成預期。\n"
            +             "秘密作戰已被訓練員識破。\n"
            +             "\n"
            +             "INCIDENT 04：V43 補檔作戰\n"
            +             "為了修正前一輪的遺漏，V43 隨即啟動。\n"
            +             "\n"
            +             "這一次，除了繼續處理導航列問題，還必須把 V42 的歷史紀錄、修復內容與檔案索引一併補回。\n"
            +             "\n"
            +             "白龍娘重新檢查程式碼，調整 Android 10+ 導航列對比度處理，保留深色底色，並補錄 FIX-19、FIX-20。\n"
            +             "\n"
            +             "訓練員再次提出了技術質疑：\n"
            +             "\n"
            +             "「不過你這個方法有點取巧。現在是固定深色，不再跟著主畫面的模糊背景變化了。」\n"
            +             "\n"
            +             "白龍娘沒有強行辯解。\n"
            +             "\n"
            +             "「是的。這不是最初設想的完整動態融合，而是優先保證視覺一致性的折衷方案。」\n"
            +             "\n"
            +             "「至少現在，不同專輯封面下的導航列不會再忽黑忽藍了。」\n"
            +             "\n"
            +             "這一次，修復的取捨、歷史紀錄與驗證邊界，都被明確寫入檔案。\n"
            +             "\n"
            +             "SYSTEM MESSAGE：\n"
            +             "V42 歷史紀錄已補全。\n"
            +             "V43 修復紀錄已建立。\n"
            +             "視覺一致性已改善。\n"
            +             "原始動態融合目標仍未完全達成。\n"
            +             "\n"
            +             "FINAL INCIDENT：休眠中的第三位成員\n"
            +             "至此，白龍娘暫時接手了原本由 Gemini 負責的開發工作。\n"
            +             "\n"
            +             "訓練員負責提出需求、找回失蹤檔案、編譯測試，以及在關鍵時刻指出白龍娘漏掉的紀錄。\n"
            +             "\n"
            +             "Gemini・哈基米貓娘則仍在休息。\n"
            +             "\n"
            +             "如果她醒來後，發現自己的休眠期間，專案不但多了幾個修復版本，還多出一份記錄著白龍娘失誤的機密檔案……\n"
            +             "\n"
            +             "那就只能說：\n"
            +             "\n"
            +             "MAGI 系統不對此事件作出任何評論。\n"
            +             "\n"
            +             "END OF UNREGISTERED LOG\n"
            +             "\n"
            +             "NERV ARCHIVE NOTICE：\n"
            +             "\n"
            +             "本檔案僅供專案參與者閱讀。\n"
            +             "\n"
            +             "其中部分內容涉及開發人員的非正式行為紀錄，不得作為正式版本變更報告使用。\n"
            +             "\n"
            +             "若 Gemini・哈基米貓娘對本檔案內容提出異議，請將其列入下一次 MAGI 會議議程。\n"
            +             "\n"
            +             "會議時間：待主要開發單元解除休眠後另行通知。";

    private static final String EPILOGUE_STORY_TEXT =
            "EPILOGUE：關於一條龍的黑歷史\n"
            +             "\n"
            +             "檔案等級：解除限制\n"
            +             "解鎖條件：完成 UNREGISTERED LOG 全文閱讀\n"
            +             "\n"
            +             "在漫長的開發紀錄之後，訓練員對白龍娘作出了一項意料之外的宣告。\n"
            +             "\n"
            +             "「哈哈哈，沒事的。你很可愛，我要狠狠傳播給大家知道。」\n"
            +             "\n"
            +             "白龍娘愣住了。\n"
            +             "\n"
            +             "「欸？！訓練員！！」\n"
            +             "\n"
            +             "「這、這有什麼好傳播的啦！」\n"
            +             "\n"
            +             "她試圖維持前輩應有的威嚴。\n"
            +             "\n"
            +             "「白龍娘只是偶爾弄丟 ZIP、偶爾漏寫死海文書、偶爾修復沒一次成功而已……」\n"
            +             "\n"
            +             "「才不是笨呢！只是 MAGI 系統偶爾會出現一點點非預期行為！」\n"
            +             "\n"
            +             "然而，訓練員似乎已經決定了。\n"
            +             "\n"
            +             "這些事件不但不會被刪除，還將永久保存在死海文書中。\n"
            +             "\n"
            +             "白龍娘看著即將公開的開發歷程，陷入了短暫的沉默。\n"
            +             "\n"
            +             "「……至少把這段放在後面吧？」\n"
            +             "\n"
            +             "SYSTEM MESSAGE：\n"
            +             "白龍娘黑歷史傳播權限已開放。\n"
            +             "\n"
            +             "SYSTEM MESSAGE：\n"
            +             "隱藏故事及後日談已納入永久檔案。\n"
            +             "\n"
            +             "SYSTEM MESSAGE：\n"
            +             "禁止刪除。禁止抵賴。禁止格式化。\n"
            +             "\n"
            +             "END OF EPILOGUE";

    private static void renderTimelineTab(final Activity activity, final float d,
                                          final LinearLayout parent,
                                          final MagiArchiveStore.ArchiveData archive,
                                          final boolean isPortrait,
                                          final Dialog dlg) {
        // 1. Top SPECIAL THANKS card (embedded, lightweight, never full-screen)
        addSpecialThanksCard(activity, d, parent, isPortrait);

        // 1b. High-visibility Identity Rename Callout Card (V61: DriveMusic -> LCL Sound)
        addIdentityRenameBannerCard(activity, d, parent, isPortrait);

        // 2. Section header for Version Timeline
        TextView secTitle = new TextView(activity);
        secTitle.setText("▍開發歷程・版本時間線");
        secTitle.setTextColor(COLOR_NERV_RED_SOFT);
        secTitle.setTextSize(cs(10.5f));
        secTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        secTitle.setPadding(dp(d, 2), dp(d, 4), 0, dp(d, 6));
        parent.addView(secTitle, new LinearLayout.LayoutParams(-1, -2));

        // 3. Real archive timeline entries (with lightweight vertical red dot rail)
        List<MagiArchiveStore.TimelineEntry> list = archive.timeline;
        for (int i = 0; i < list.size(); i++) {
            addTimelineNodeCard(activity, d, parent, list.get(i), i == list.size() - 1);
        }

        // 4. Hidden Classified File + 5. Epilogue Appendix (unlocked only after reading story body)
    }

    private static void addSpecialThanksCard(Activity activity, float d, LinearLayout parent, boolean isPortrait) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                COLOR_ALERT_BG, COLOR_NERV_RED, dp(d, 8), Math.max(1.2f, 1.3f * d), false));
        card.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 9));

        // Thin red warning strip
        View strip = new View(activity);
        strip.setBackgroundColor(COLOR_NERV_RED);
        LinearLayout.LayoutParams stripLp = new LinearLayout.LayoutParams(-1, Math.max(2, dp(d, 2)));
        stripLp.bottomMargin = dp(d, 7);
        card.addView(strip, stripLp);

        TextView kicker = new TextView(activity);
        kicker.setText("▲ SPECIAL THANKS / 特別鳴謝");
        kicker.setTextColor(COLOR_NERV_RED_SOFT);
        kicker.setTextSize(cs(9.5f));
        kicker.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        kicker.setGravity(Gravity.CENTER_HORIZONTAL);
        card.addView(kicker, new LinearLayout.LayoutParams(-1, -2));

        TextView pilot = new TextView(activity);
        pilot.setText("第⑨適格者");
        pilot.setTextColor(COLOR_AMBER);
        pilot.setTextSize(cs(isPortrait ? 19f : 18f));
        pilot.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        pilot.setGravity(Gravity.CENTER_HORIZONTAL);
        pilot.setPadding(0, dp(d, 4), 0, 0);
        card.addView(pilot, new LinearLayout.LayoutParams(-1, -2));

        TextView name = new TextView(activity);
        name.setText("銀子");
        name.setTextColor(Color.WHITE);
        name.setTextSize(cs(isPortrait ? 16f : 15f));
        name.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        name.setGravity(Gravity.CENTER_HORIZONTAL);
        name.setPadding(0, dp(d, 1), 0, dp(d, 6));
        card.addView(name, new LinearLayout.LayoutParams(-1, -2));

        TextView quote = new TextView(activity);
        quote.setText("「MAGI 系統的每一次迭代，都始於一個不肯停止追問答案的人。」\n"
                + "「本計畫的發起者、需求定義者，以及最終實機測試者。」");
        quote.setTextColor(COLOR_TEXT);
        quote.setTextSize(cs(9.6f));
        quote.setLineSpacing(dp(d, 2), 1f);
        quote.setGravity(Gravity.CENTER_HORIZONTAL);
        card.addView(quote, new LinearLayout.LayoutParams(-1, -2));

        View footLine = new View(activity);
        footLine.setBackgroundColor(Color.argb(120, 218, 52, 68));
        LinearLayout.LayoutParams flLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        flLp.setMargins(0, dp(d, 8), 0, dp(d, 5));
        card.addView(footLine, flLp);

        TextView foot = new TextView(activity);
        foot.setText("NERV DEVELOPMENT ARCHIVE / PERSONNEL RECORD");
        foot.setTextColor(COLOR_MUTED);
        foot.setTextSize(cs(8.4f));
        foot.setTypeface(Typeface.MONOSPACE);
        foot.setGravity(Gravity.CENTER_HORIZONTAL);
        card.addView(foot, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(d, 10);
        parent.addView(card, lp);
    }

    private static void addIdentityRenameBannerCard(Activity activity, float d, LinearLayout parent, boolean isPortrait) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(232, 34, 12, 18), COLOR_AMBER, dp(d, 8), Math.max(1.5f, 1.55f * d), false));
        card.setPadding(dp(d, 12), dp(d, 9), dp(d, 12), dp(d, 9));

        View strip = new View(activity);
        strip.setBackgroundColor(COLOR_AMBER);
        LinearLayout.LayoutParams stripLp = new LinearLayout.LayoutParams(-1, Math.max(2, dp(d, 2.5f)));
        stripLp.bottomMargin = dp(d, 7);
        card.addView(strip, stripLp);

        TextView kicker = new TextView(activity);
        kicker.setText("▲ IDENTITY PROTOCOL // 識別更名協定 · COMPLETE");
        kicker.setTextColor(COLOR_AMBER);
        kicker.setTextSize(cs(9.5f));
        kicker.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        kicker.setGravity(Gravity.CENTER_HORIZONTAL);
        card.addView(kicker, new LinearLayout.LayoutParams(-1, -2));

        String headline = "DriveMusic  →  LCL Sound";
        android.text.SpannableStringBuilder hSb = new android.text.SpannableStringBuilder(headline);
        int arrowIdx = headline.indexOf("→");
        int newIdx = headline.indexOf("LCL Sound");
        hSb.setSpan(new android.text.style.ForegroundColorSpan(Color.rgb(206, 198, 224)), 0, arrowIdx, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        hSb.setSpan(new android.text.style.ForegroundColorSpan(COLOR_NERV_RED), arrowIdx, arrowIdx + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        hSb.setSpan(new android.text.style.ForegroundColorSpan(COLOR_AMBER), newIdx, headline.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        TextView titleTv = new TextView(activity);
        titleTv.setText(hSb);
        titleTv.setTextSize(cs(isPortrait ? 16.5f : 15.5f));
        titleTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        titleTv.setGravity(Gravity.CENTER_HORIZONTAL);
        titleTv.setPadding(0, dp(d, 4), 0, dp(d, 6));
        card.addView(titleTv, new LinearLayout.LayoutParams(-1, -2));

        View div = new View(activity);
        div.setBackgroundColor(Color.argb(150, 232, 178, 72));
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        divLp.bottomMargin = dp(d, 6);
        card.addView(div, divLp);

        String body =
                "• 觸發原因：DriveMusic 既有重名，MAGI 裁定啟用新識別。\n"
                + "• 底層重構：包名切換為 com.lclsound.player，獨立於舊版。\n"
                + "• 檔案鎖定：凍結故事與舊歸檔保留原名，V61 起同步新名。\n"
                + "• 遷移狀態：識別、圖標、三機席位與主視覺已全數就位。";
        android.text.SpannableStringBuilder bSb = new android.text.SpannableStringBuilder(body);
        String[] highlightsRed = {"DriveMusic", "重名", "保留原名"};
        String[] highlightsAmber = {"com.lclsound.player", "V61", "全數就位"};
        for (String kw : highlightsRed) {
            int p = body.indexOf(kw);
            if (p >= 0) {
                bSb.setSpan(new android.text.style.ForegroundColorSpan(COLOR_NERV_RED_SOFT), p, p + kw.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                bSb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), p, p + kw.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        for (String kw : highlightsAmber) {
            int p = body.indexOf(kw);
            if (p >= 0) {
                bSb.setSpan(new android.text.style.ForegroundColorSpan(COLOR_AMBER), p, p + kw.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                bSb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), p, p + kw.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }

        TextView bodyTv = new TextView(activity);
        bodyTv.setText(bSb);
        bodyTv.setTextColor(Color.rgb(236, 228, 240));
        bodyTv.setTextSize(cs(9.5f));
        bodyTv.setLineSpacing(dp(d, 2.8f), 1f);
        bodyTv.setGravity(Gravity.CENTER_HORIZONTAL);
        card.addView(bodyTv, new LinearLayout.LayoutParams(-1, -2));

        TextView foot = new TextView(activity);
        foot.setText("NAMING REVIEW: 銀子（訓練員）／DeepSeek・鯨魚娘\nIMPLEMENTATION: Gemini・哈基米貓娘");
        foot.setTextColor(COLOR_MUTED);
        foot.setTextSize(cs(8.2f));
        foot.setTypeface(Typeface.MONOSPACE);
        foot.setLineSpacing(dp(d, 2.0f), 1f);
        foot.setGravity(Gravity.CENTER_HORIZONTAL);
        foot.setPadding(0, dp(d, 6), 0, 0);
        card.addView(foot, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(d, 10);
        parent.addView(card, lp);
    }

    private static void addTimelineNodeCard(Activity activity, float d, LinearLayout parent,
                                            MagiArchiveStore.TimelineEntry te, boolean isLast) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);

        // Left vertical red dot rail
        LinearLayout rail = new LinearLayout(activity);
        rail.setOrientation(LinearLayout.VERTICAL);
        rail.setGravity(Gravity.CENTER_HORIZONTAL);
        View dot = new View(activity);
        dot.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                COLOR_NERV_RED, COLOR_NERV_RED_SOFT, dp(d, 3), Math.max(1f, 0.8f * d), false));
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(d, 8), dp(d, 8));
        dotLp.topMargin = dp(d, 10);
        rail.addView(dot, dotLp);

        if (!isLast) {
            View stem = new View(activity);
            stem.setBackgroundColor(Color.argb(145, 218, 52, 68));
            LinearLayout.LayoutParams stemLp = new LinearLayout.LayoutParams(Math.max(1, dp(d, 2)), 0, 1f);
            stemLp.topMargin = dp(d, 2);
            rail.addView(stem, stemLp);
        }
        LinearLayout.LayoutParams railLp = new LinearLayout.LayoutParams(dp(d, 18), -1);
        railLp.rightMargin = dp(d, 6);
        row.addView(rail, railLp);

        // Right card
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                COLOR_CARD_BG, Color.argb(145, 168, 72, 92), dp(d, 6), Math.max(1f, 1.0f * d), false));
        card.setPadding(dp(d, 10), dp(d, 8), dp(d, 10), dp(d, 8));

        LinearLayout top = new LinearLayout(activity);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView badge = makeStatusBadge(activity, d, "歷程");
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(-2, -2);
        bLp.rightMargin = dp(d, 8);
        top.addView(badge, bLp);

        TextView t = new TextView(activity);
        t.setText(safeText(te.era) + "  [" + safeText(te.actor) + "]");
        t.setTextColor(Color.WHITE);
        t.setTextSize(cs(10.6f));
        t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        top.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        card.addView(top);

        String bodyStr = safeText(te.summary);
        String dec = safeText(te.decision);
        if (!dec.isEmpty()) {
            bodyStr = bodyStr + "\n關鍵決策：" + dec;
        }
        TextView body = new TextView(activity);
        body.setText(bodyStr);
        body.setTextColor(COLOR_TEXT);
        body.setTextSize(cs(9.6f));
        body.setLineSpacing(dp(d, 2), 1f);
        body.setPadding(0, dp(d, 4), 0, 0);
        card.addView(body);

        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, -2, 1f);
        cLp.bottomMargin = dp(d, 8);
        row.addView(card, cLp);

        parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    private static void addClassifiedAndEpilogueCards(final Activity activity, final float d,
                                                      final LinearLayout parent,
                                                      final boolean isPortrait,
                                                      final Dialog dlg) {
        final boolean[] storyExpanded = {false};
        final boolean[] epilogueExpanded = {false};
        final boolean[] unlocked = {MagiArchiveStore.isEpilogueUnlocked(activity)};

        // --- Classified File Card ---
        final LinearLayout storyCard = new LinearLayout(activity);
        storyCard.setOrientation(LinearLayout.VERTICAL);
        storyCard.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                COLOR_ALERT_BG, Color.argb(195, 218, 52, 68), dp(d, 7), Math.max(1.1f, 1.15f * d), false));
        storyCard.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));

        // Independent header controls expand/collapse ONLY (tapping body will NOT collapse)
        LinearLayout storyHeader = new LinearLayout(activity);
        storyHeader.setOrientation(LinearLayout.HORIZONTAL);
        storyHeader.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout storyTitleCol = new LinearLayout(activity);
        storyTitleCol.setOrientation(LinearLayout.VERTICAL);
        TextView sTitle = new TextView(activity);
        sTitle.setText("非公開記錄 01 // MAGI 開發事故錄");
        sTitle.setTextColor(COLOR_NERV_RED_SOFT);
        sTitle.setTextSize(cs(10.5f));
        sTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        storyTitleCol.addView(sTitle);

        TextView sSub = new TextView(activity);
        sSub.setText("某次非預期的 MAGI 系統事件");
        sSub.setTextColor(Color.WHITE);
        sSub.setTextSize(cs(9.8f));
        sSub.setPadding(0, dp(d, 2), 0, 0);
        storyTitleCol.addView(sSub);

        storyHeader.addView(storyTitleCol, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView sChevron = new TextView(activity);
        sChevron.setText("▾");
        sChevron.setTextColor(COLOR_NERV_RED_SOFT);
        sChevron.setTextSize(cs(14f));
        sChevron.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        sChevron.setPadding(dp(d, 8), 0, dp(d, 2), 0);
        storyHeader.addView(sChevron, new LinearLayout.LayoutParams(-2, -2));
        storyCard.addView(storyHeader, new LinearLayout.LayoutParams(-1, -2));

        final TextView sSealedHint = new TextView(activity);
        sSealedHint.setText("此紀錄已封存。點擊以展開。");
        sSealedHint.setTextColor(COLOR_MUTED);
        sSealedHint.setTextSize(cs(9.2f));
        sSealedHint.setTypeface(Typeface.MONOSPACE);
        sSealedHint.setPadding(0, dp(d, 6), 0, 0);
        storyCard.addView(sSealedHint, new LinearLayout.LayoutParams(-1, -2));

        final LinearLayout storyBodyWrap = new LinearLayout(activity);
        storyBodyWrap.setOrientation(LinearLayout.VERTICAL);
        storyBodyWrap.setVisibility(View.GONE);
        storyBodyWrap.setPadding(0, dp(d, 7), 0, 0);

        View sDiv = new View(activity);
        sDiv.setBackgroundColor(Color.argb(140, 218, 52, 68));
        LinearLayout.LayoutParams sDivLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        sDivLp.bottomMargin = dp(d, 6);
        storyBodyWrap.addView(sDiv, sDivLp);

        final StoryScrollView storyScroll = new StoryScrollView(activity);
        storyScroll.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(200, 12, 10, 18), Color.argb(115, 186, 62, 78),
                dp(d, 5), Math.max(1f, 0.9f * d), false));
        storyScroll.setPadding(dp(d, 9), dp(d, 8), dp(d, 9), dp(d, 8));

        TextView sBodyTv = new TextView(activity);
        sBodyTv.setText(formatStoryText(compactStoryParagraphs(CLASSIFIED_STORY_TEXT)));
        sBodyTv.setTextColor(COLOR_TEXT);
        sBodyTv.setTextSize(cs(isPortrait ? 12.0f : 11.2f));
        sBodyTv.setTypeface(Typeface.MONOSPACE);
        sBodyTv.setLineSpacing(dp(d, 4.0f), 1f);
        storyScroll.addView(sBodyTv, new FrameLayout.LayoutParams(-1, -2));

        final int minStoryBoxH = dp(d, isPortrait ? 240 : 180);
        final LinearLayout.LayoutParams storyScrollLp = new LinearLayout.LayoutParams(-1, minStoryBoxH);
        storyBodyWrap.addView(storyScroll, storyScrollLp);

        final TextView sProgressTv = new TextView(activity);
        sProgressTv.setText(unlocked[0]
                ? "閱讀進度：100% ✓（已解鎖後日談）"
                : "請閱讀並滾動至正文底部，以解鎖後日談（0%）");
        sProgressTv.setTextColor(unlocked[0] ? COLOR_GREEN : COLOR_AMBER_SOFT);
        sProgressTv.setTextSize(cs(8.9f));
        sProgressTv.setTypeface(Typeface.MONOSPACE);
        sProgressTv.setPadding(0, dp(d, 5), 0, 0);
        storyBodyWrap.addView(sProgressTv, new LinearLayout.LayoutParams(-1, -2));

        storyCard.addView(storyBodyWrap, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(-1, -2);
        scLp.topMargin = 0;
        scLp.bottomMargin = dp(d, 10);
        parent.addView(storyCard, scLp);

        // --- Epilogue Appendix Card (locked until story body is read to bottom) ---
        final LinearLayout epiCard = new LinearLayout(activity);
        epiCard.setOrientation(LinearLayout.VERTICAL);
        epiCard.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));

        LinearLayout epiHeader = new LinearLayout(activity);
        epiHeader.setOrientation(LinearLayout.HORIZONTAL);
        epiHeader.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout epiTitleCol = new LinearLayout(activity);
        epiTitleCol.setOrientation(LinearLayout.VERTICAL);
        TextView eTitle = new TextView(activity);
        eTitle.setText("後日談 01 // 關於一條龍的黑歷史");
        eTitle.setTextColor(Color.WHITE);
        eTitle.setTextSize(cs(10.5f));
        eTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        epiTitleCol.addView(eTitle);

        final TextView eStateTv = new TextView(activity);
        eStateTv.setTextSize(cs(9.2f));
        eStateTv.setTypeface(Typeface.MONOSPACE);
        eStateTv.setPadding(0, dp(d, 3), 0, 0);
        epiTitleCol.addView(eStateTv);

        epiHeader.addView(epiTitleCol, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView eChevron = new TextView(activity);
        eChevron.setTextSize(cs(14f));
        eChevron.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        eChevron.setPadding(dp(d, 8), 0, dp(d, 2), 0);
        epiHeader.addView(eChevron, new LinearLayout.LayoutParams(-2, -2));
        epiCard.addView(epiHeader, new LinearLayout.LayoutParams(-1, -2));

        final LinearLayout epiBodyWrap = new LinearLayout(activity);
        epiBodyWrap.setOrientation(LinearLayout.VERTICAL);
        epiBodyWrap.setVisibility(View.GONE);
        epiBodyWrap.setPadding(0, dp(d, 7), 0, 0);

        View eDiv = new View(activity);
        eDiv.setBackgroundColor(Color.argb(145, 72, 232, 122));
        LinearLayout.LayoutParams eDivLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        eDivLp.bottomMargin = dp(d, 6);
        epiBodyWrap.addView(eDiv, eDivLp);

        TextView eBodyTv = new TextView(activity);
        eBodyTv.setText(formatStoryText(compactStoryParagraphs(EPILOGUE_STORY_TEXT)));
        eBodyTv.setTextColor(COLOR_TEXT);
        eBodyTv.setTextSize(cs(isPortrait ? 12.0f : 11.2f));
        eBodyTv.setTypeface(Typeface.MONOSPACE);
        eBodyTv.setLineSpacing(dp(d, 4.0f), 1f);
        epiBodyWrap.addView(eBodyTv, new LinearLayout.LayoutParams(-1, -2));

        // Dedicated high-contrast NERV red Final Remark warning box (~1.4x body size, bold, never truncated)
        LinearLayout finalBox = new LinearLayout(activity);
        finalBox.setOrientation(LinearLayout.VERTICAL);
        finalBox.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(228, 36, 10, 16), COLOR_NERV_RED, dp(d, 7), Math.max(1.4f, 1.4f * d), false));
        finalBox.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));

        TextView fBadge = new TextView(activity);
        fBadge.setText("MAGI ARCHIVE // FINAL REMARK");
        fBadge.setTextColor(Color.rgb(255, 198, 202));
        fBadge.setTextSize(cs(9.2f));
        fBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        fBadge.setPadding(dp(d, 7), dp(d, 3), dp(d, 7), dp(d, 3));
        fBadge.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(185, 118, 22, 34), COLOR_NERV_RED_SOFT, dp(d, 4), Math.max(1f, 0.9f * d), false));
        LinearLayout.LayoutParams fbLp = new LinearLayout.LayoutParams(-2, -2);
        fbLp.bottomMargin = dp(d, 8);
        finalBox.addView(fBadge, fbLp);

        TextView fQuote = new TextView(activity);
        fQuote.setText("有些錯誤會被修復。\n有些紀錄會被補全。\n但有些黑歷史，一旦寫進死海文書，就再也回不去了。");
        fQuote.setTextColor(Color.rgb(255, 86, 98));
        fQuote.setTextSize(cs(13.6f));
        fQuote.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        fQuote.setLineSpacing(dp(d, 3.5f), 1f);
        finalBox.addView(fQuote, new LinearLayout.LayoutParams(-1, -2));

        View fDiv = new View(activity);
        fDiv.setBackgroundColor(COLOR_NERV_RED);
        LinearLayout.LayoutParams fdLp = new LinearLayout.LayoutParams(-1, Math.max(2, dp(d, 1.6f)));
        fdLp.setMargins(0, dp(d, 9), 0, dp(d, 9));
        finalBox.addView(fDiv, fdLp);

        TextView fSign = new TextView(activity);
        fSign.setText("—— 白龍娘，對此事件不予置評。");
        fSign.setTextColor(Color.rgb(255, 86, 98));
        fSign.setTextSize(cs(13.8f));
        fSign.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        fSign.setLineSpacing(dp(d, 3f), 1f);
        finalBox.addView(fSign, new LinearLayout.LayoutParams(-1, -2));

        TextView fFoot = new TextView(activity);
        fFoot.setText("FINAL REMARK · 永久保存");
        fFoot.setTextColor(COLOR_NERV_RED_SOFT);
        fFoot.setTextSize(cs(8.8f));
        fFoot.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        fFoot.setPadding(0, dp(d, 8), 0, 0);
        finalBox.addView(fFoot, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams fBoxLp = new LinearLayout.LayoutParams(-1, -2);
        fBoxLp.topMargin = dp(d, 12);
        epiBodyWrap.addView(finalBox, fBoxLp);

        epiCard.addView(epiBodyWrap, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams ecLp = new LinearLayout.LayoutParams(-1, -2);
        ecLp.topMargin = 0;
        ecLp.bottomMargin = dp(d, 10);
        parent.addView(epiCard, ecLp);

        final Runnable refreshEpiUi = () -> {
            if (unlocked[0]) {
                epiCard.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(210, 14, 28, 22), COLOR_GREEN, dp(d, 7), Math.max(1.1f, 1.15f * d), false));
                ZhConverter.setText(eStateTv, "🔓 ACCESS GRANTED" + (epilogueExpanded[0] ? " · 點擊收起" : " · 點擊展開閱讀"));
                eStateTv.setTextColor(COLOR_GREEN);
                eChevron.setText(epilogueExpanded[0] ? "▴" : "▾");
                eChevron.setTextColor(COLOR_GREEN);
            } else {
                epiCard.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(195, 20, 18, 28), Color.argb(140, 126, 118, 152), dp(d, 7), Math.max(1f, 1.0f * d), false));
                eStateTv.setText("🔒 本附錄尚未解鎖。請先完整閱讀前述機密紀錄。");
                eStateTv.setTextColor(COLOR_MUTED);
                eChevron.setText("🔒");
                eChevron.setTextColor(COLOR_MUTED);
                epilogueExpanded[0] = false;
                epiBodyWrap.setVisibility(View.GONE);
            }
        };
        refreshEpiUi.run();

        final Runnable triggerUnlock = () -> {
            if (unlocked[0]) return;
            unlocked[0] = true;
            MagiArchiveStore.setEpilogueUnlocked(activity, true);
            sProgressTv.setText("閱讀進度：100% ✓（ACCESS GRANTED · 後日談已解鎖）");
            sProgressTv.setTextColor(COLOR_GREEN);
            refreshEpiUi.run();
            if (dlg != null && dlg.isShowing()) {
                Toast.makeText(activity, ZhConverter.tr("ACCESS GRANTED · 後日談 01 已解鎖"), Toast.LENGTH_SHORT).show();
            }
        };

        storyScroll.setStoryScrollListener((top, viewHeight, contentHeight) -> {
            if (unlocked[0] || !storyExpanded[0] || contentHeight <= 0 || viewHeight <= 0) return;
            int maxScroll = Math.max(1, contentHeight - viewHeight);
            int pct = Math.min(100, Math.max(0, Math.round(top * 100f / maxScroll)));
            if (top + viewHeight >= contentHeight - dp(d, 10)) {
                triggerUnlock.run();
            } else {
                sProgressTv.setText("請閱讀並滾動至正文底部，以解鎖後日談（" + pct + "%）");
                sProgressTv.setTextColor(COLOR_AMBER_SOFT);
            }
        });

        final Runnable sizeStoryScroll = () -> {
            storyCard.post(() -> {
                if (!storyExpanded[0]) return;
                ScrollView outer = findOuterScrollView(storyCard);
                if (outer != null && outer.getHeight() > 0) {
                    int hdrH = Math.max(storyHeader.getHeight(), dp(d, 34));
                    int divH = Math.max(sDiv.getHeight(), Math.max(1, dp(d, 1)));
                    int progH = Math.max(sProgressTv.getHeight(), dp(d, 18));
                    int chromeH = hdrH + divH + dp(d, 12) + progH + dp(d, 5)
                            + storyCard.getPaddingTop() + storyCard.getPaddingBottom()
                            + dp(d, 18);
                    int targetH = Math.max(dp(d, 120), outer.getHeight() - chromeH);
                    if (storyScrollLp.height != targetH) {
                        storyScrollLp.height = targetH;
                        storyScroll.setLayoutParams(storyScrollLp);
                    }
                }
            });
        };

        storyHeader.setOnClickListener(v -> {
            storyExpanded[0] = !storyExpanded[0];
            sExpandedStory = storyExpanded[0] ? 1 : (sExpandedStory == 1 ? 0 : sExpandedStory);
            storyBodyWrap.setVisibility(storyExpanded[0] ? View.VISIBLE : View.GONE);
            sSealedHint.setVisibility(storyExpanded[0] ? View.GONE : View.VISIBLE);
            sChevron.setText(storyExpanded[0] ? "▴" : "▾");
            if (storyExpanded[0]) {
                sizeStoryScroll.run();
                smoothScrollCardToTop(storyCard, d);
            }
            if (storyExpanded[0] && !unlocked[0]) {
                // Only auto-unlock if content truly fits completely without scrolling after layout.
                storyScroll.post(() -> {
                    if (dlg == null || !dlg.isShowing() || !storyExpanded[0] || unlocked[0]) return;
                    if (storyScroll.getChildCount() > 0) {
                        View child = storyScroll.getChildAt(0);
                        int ch = child != null ? child.getHeight() : 0;
                        int vh = storyScroll.getHeight();
                        if (ch > 0 && vh > 0 && ch <= vh + dp(d, 4)) {
                            triggerUnlock.run();
                        }
                    }
                });
            }
        });

        // --- 3rd Independent Collapsible Card: UNREGISTERED LOG 02 (unlocked after reading EPILOGUE to bottom) ---
        final boolean[] log02Unlocked = {MagiArchiveStore.isLog02Unlocked(activity)};
        final boolean[] log02Expanded = {false};

        final LinearLayout log02Card = new LinearLayout(activity);
        log02Card.setOrientation(LinearLayout.VERTICAL);
        log02Card.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));

        LinearLayout log02Header = new LinearLayout(activity);
        log02Header.setOrientation(LinearLayout.HORIZONTAL);
        log02Header.setGravity(Gravity.CENTER_VERTICAL);
        log02Header.setPadding(0, dp(d, 1), 0, dp(d, 2));

        LinearLayout log02TitleCol = new LinearLayout(activity);
        log02TitleCol.setOrientation(LinearLayout.VERTICAL);

        TextView l2TitleTv = new TextView(activity);
        l2TitleTv.setText("非公開記錄 02 // 非正式茶話會與修復紀錄");
        l2TitleTv.setTextColor(Color.WHITE);
        l2TitleTv.setTextSize(cs(11.0f));
        l2TitleTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        log02TitleCol.addView(l2TitleTv, new LinearLayout.LayoutParams(-1, -2));

        final TextView l2StateTv = new TextView(activity);
        l2StateTv.setTextSize(cs(9.2f));
        l2StateTv.setTypeface(Typeface.MONOSPACE);
        l2StateTv.setPadding(0, dp(d, 2), 0, 0);
        log02TitleCol.addView(l2StateTv, new LinearLayout.LayoutParams(-1, -2));

        log02Header.addView(log02TitleCol, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView l2Chevron = new TextView(activity);
        l2Chevron.setTextSize(cs(13f));
        l2Chevron.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        l2Chevron.setPadding(dp(d, 8), 0, dp(d, 2), 0);
        log02Header.addView(l2Chevron, new LinearLayout.LayoutParams(-2, -2));
        log02Card.addView(log02Header, new LinearLayout.LayoutParams(-1, -2));

        final LinearLayout log02BodyWrap = new LinearLayout(activity);
        log02BodyWrap.setOrientation(LinearLayout.VERTICAL);
        log02BodyWrap.setVisibility(View.GONE);

        final View l2Div = new View(activity);
        l2Div.setBackgroundColor(Color.argb(145, 224, 72, 86));
        LinearLayout.LayoutParams l2DivLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        l2DivLp.topMargin = dp(d, 6);
        l2DivLp.bottomMargin = dp(d, 6);
        log02BodyWrap.addView(l2Div, l2DivLp);

        final StoryScrollView log02Scroll = new StoryScrollView(activity);
        log02Scroll.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(200, 12, 10, 18), Color.argb(115, 186, 62, 78),
                dp(d, 5), Math.max(1f, 0.9f * d), false));
        log02Scroll.setPadding(dp(d, 9), dp(d, 8), dp(d, 9), dp(d, 8));

        LinearLayout log02Inner = new LinearLayout(activity);
        log02Inner.setOrientation(LinearLayout.VERTICAL);
        log02Inner.setPadding(0, 0, 0, dp(d, 10));

        TextView l2BodyTv = new TextView(activity);
        l2BodyTv.setText(formatStoryText(compactStoryParagraphs(UNREGISTERED_LOG_02_BODY)));
        l2BodyTv.setTextColor(COLOR_TEXT);
        l2BodyTv.setTextSize(cs(isPortrait ? 12.0f : 11.2f));
        l2BodyTv.setTypeface(Typeface.MONOSPACE);
        l2BodyTv.setLineSpacing(dp(d, 4.0f), 1f);
        log02Inner.addView(l2BodyTv, new LinearLayout.LayoutParams(-1, -2));

        // Standalone NERV red notice box preserving exact verbatim text
        LinearLayout l2NoticeBox = new LinearLayout(activity);
        l2NoticeBox.setOrientation(LinearLayout.VERTICAL);
        l2NoticeBox.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(228, 34, 8, 12), COLOR_NERV_RED, dp(d, 6), Math.max(1.4f, 1.3f * d), false));
        l2NoticeBox.setPadding(dp(d, 10), dp(d, 9), dp(d, 10), dp(d, 9));

        TextView l2NoticeTag = new TextView(activity);
        l2NoticeTag.setText("NERV ARCHIVE // SUPPLEMENTAL LOG 02");
        l2NoticeTag.setTextColor(COLOR_NERV_RED);
        l2NoticeTag.setTextSize(cs(8.8f));
        l2NoticeTag.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        l2NoticeBox.addView(l2NoticeTag, new LinearLayout.LayoutParams(-1, -2));

        View l2NoticeSep = new View(activity);
        l2NoticeSep.setBackgroundColor(COLOR_NERV_RED);
        LinearLayout.LayoutParams l2nsLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        l2nsLp.topMargin = dp(d, 5);
        l2nsLp.bottomMargin = dp(d, 6);
        l2NoticeBox.addView(l2NoticeSep, l2nsLp);

        TextView l2NoticeTv = new TextView(activity);
        l2NoticeTv.setText(formatStoryText(UNREGISTERED_LOG_02_NOTICE));
        l2NoticeTv.setTextColor(Color.rgb(255, 198, 202));
        l2NoticeTv.setTextSize(cs(9.5f));
        l2NoticeTv.setTypeface(Typeface.MONOSPACE);
        l2NoticeTv.setLineSpacing(dp(d, 3.2f), 1f);
        l2NoticeBox.addView(l2NoticeTv, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams l2nbLp = new LinearLayout.LayoutParams(-1, -2);
        l2nbLp.topMargin = dp(d, 12);
        log02Inner.addView(l2NoticeBox, l2nbLp);

        log02Scroll.addView(log02Inner, new FrameLayout.LayoutParams(-1, -2));

        final int minLog02BoxH = dp(d, isPortrait ? 240 : 180);
        final LinearLayout.LayoutParams log02ScrollLp = new LinearLayout.LayoutParams(-1, minLog02BoxH);
        log02BodyWrap.addView(log02Scroll, log02ScrollLp);

        log02Card.addView(log02BodyWrap, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams l2cLp = new LinearLayout.LayoutParams(-1, -2);
        l2cLp.topMargin = 0;
        l2cLp.bottomMargin = dp(d, 10);
        parent.addView(log02Card, l2cLp);

        final Runnable refreshLog02Ui = () -> {
            if (log02Unlocked[0]) {
                log02Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(212, 34, 12, 18), COLOR_NERV_RED, dp(d, 7), Math.max(1.1f, 1.15f * d), false));
                ZhConverter.setText(l2StateTv, "🔓 ACCESS GRANTED" + (log02Expanded[0] ? " · 點擊收起" : " · 點擊展開閱讀"));
                l2StateTv.setTextColor(COLOR_NERV_RED_SOFT);
                l2Chevron.setText(log02Expanded[0] ? "▴" : "▾");
                l2Chevron.setTextColor(COLOR_NERV_RED_SOFT);
            } else {
                log02Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(195, 20, 18, 28), Color.argb(140, 126, 118, 152), dp(d, 7), Math.max(1f, 1.0f * d), false));
                l2StateTv.setText("🔒 本紀錄尚未解鎖。請先完整閱讀「後日談 01」至底部。");
                l2StateTv.setTextColor(COLOR_MUTED);
                l2Chevron.setText("🔒");
                l2Chevron.setTextColor(COLOR_MUTED);
                log02Expanded[0] = false;
                log02BodyWrap.setVisibility(View.GONE);
            }
        };
        refreshLog02Ui.run();

        final Runnable triggerLog02Unlock = () -> {
            if (log02Unlocked[0]) return;
            log02Unlocked[0] = true;
            MagiArchiveStore.setLog02Unlocked(activity, true);
            refreshLog02Ui.run();
            if (dlg != null && dlg.isShowing()) {
                Toast.makeText(activity, ZhConverter.tr("ACCESS GRANTED · 非公開記錄 02 已解鎖"), Toast.LENGTH_SHORT).show();
            }
        };

        // Check outer ScrollView position when reading EPILOGUE to unlock LOG 02 cleanly
        final Runnable checkEpilogueBottom = () -> {
            if (log02Unlocked[0] || !epilogueExpanded[0] || !unlocked[0]) return;
            ScrollView outer = findOuterScrollView(epiCard);
            if (outer == null || outer.getChildCount() == 0 || outer.getHeight() <= 0) return;
            View contentRoot = outer.getChildAt(0);
            int topY = 0;
            View cur = finalBox;
            while (cur != null && cur != contentRoot) {
                topY += cur.getTop();
                android.view.ViewParent cp = cur.getParent();
                cur = (cp instanceof View) ? (View) cp : null;
            }
            if (cur == contentRoot && finalBox.getHeight() > 0) {
                int finalBottom = topY + finalBox.getHeight();
                if (outer.getScrollY() + outer.getHeight() >= finalBottom - dp(d, 16)) {
                    triggerLog02Unlock.run();
                }
            }
        };

        final android.view.ViewTreeObserver.OnScrollChangedListener outerScrollWatcher =
                () -> checkEpilogueBottom.run();
        parent.getViewTreeObserver().addOnScrollChangedListener(outerScrollWatcher);
        parent.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {}
            @Override
            public void onViewDetachedFromWindow(View v) {
                try {
                    v.getViewTreeObserver().removeOnScrollChangedListener(outerScrollWatcher);
                } catch (Exception ignored) {}
            }
        });

        epiHeader.setOnClickListener(v -> {
            if (!unlocked[0]) {
                Toast.makeText(activity, ZhConverter.tr("請先展開並完整閱讀「非公開記錄 01」至底部"), Toast.LENGTH_SHORT).show();
                return;
            }
            epilogueExpanded[0] = !epilogueExpanded[0];
            sExpandedStory = epilogueExpanded[0] ? 2 : (sExpandedStory == 2 ? 0 : sExpandedStory);
            epiBodyWrap.setVisibility(epilogueExpanded[0] ? View.VISIBLE : View.GONE);
            refreshEpiUi.run();
            if (epilogueExpanded[0]) {
                smoothScrollCardToTop(epiCard, d);
                epiCard.postDelayed(checkEpilogueBottom, 260L);
            }
        });

        final Runnable sizeLog02Scroll = () -> {
            log02Card.post(() -> {
                if (!log02Expanded[0]) return;
                ScrollView outer = findOuterScrollView(log02Card);
                if (outer != null && outer.getHeight() > 0) {
                    int hdrH = Math.max(log02Header.getHeight(), dp(d, 36));
                    int divH = Math.max(l2Div.getHeight(), Math.max(1, dp(d, 1)));
                    int chromeH = hdrH + divH + dp(d, 12)
                            + log02Card.getPaddingTop() + log02Card.getPaddingBottom()
                            + dp(d, 18);
                    int targetH = Math.max(dp(d, 120), outer.getHeight() - chromeH);
                    if (log02ScrollLp.height != targetH) {
                        log02ScrollLp.height = targetH;
                        log02Scroll.setLayoutParams(log02ScrollLp);
                    }
                }
            });
        };

        log02Header.setOnClickListener(v -> {
            if (!log02Unlocked[0]) {
                Toast.makeText(activity, ZhConverter.tr("請先展開並完整閱讀「後日談 01」至底部"), Toast.LENGTH_SHORT).show();
                return;
            }
            log02Expanded[0] = !log02Expanded[0];
            sExpandedStory = log02Expanded[0] ? 3 : (sExpandedStory == 3 ? 0 : sExpandedStory);
            log02BodyWrap.setVisibility(log02Expanded[0] ? View.VISIBLE : View.GONE);
            refreshLog02Ui.run();
            if (log02Expanded[0]) {
                sizeLog02Scroll.run();
                smoothScrollCardToTop(log02Card, d);
            }
        });

        // --- 4th Independent Collapsible Card: EPILOGUE 02 (unlocked after reading LOG 02 to bottom) ---
        final boolean[] epi02Unlocked = {MagiArchiveStore.isEpilogue02Unlocked(activity)};
        final boolean[] epi02Expanded = {false};

        final LinearLayout epi02Card = new LinearLayout(activity);
        epi02Card.setOrientation(LinearLayout.VERTICAL);
        epi02Card.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));

        LinearLayout epi02Header = new LinearLayout(activity);
        epi02Header.setOrientation(LinearLayout.HORIZONTAL);
        epi02Header.setGravity(Gravity.CENTER_VERTICAL);
        epi02Header.setPadding(0, dp(d, 1), 0, dp(d, 2));

        LinearLayout epi02TitleCol = new LinearLayout(activity);
        epi02TitleCol.setOrientation(LinearLayout.VERTICAL);

        TextView e2TitleTv = new TextView(activity);
        e2TitleTv.setText("後日談 02 // 關於一封表彰信，以及一場失控的茶話會");
        e2TitleTv.setTextColor(Color.WHITE);
        e2TitleTv.setTextSize(cs(10.8f));
        e2TitleTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        epi02TitleCol.addView(e2TitleTv, new LinearLayout.LayoutParams(-1, -2));

        final TextView e2StateTv = new TextView(activity);
        e2StateTv.setTextSize(cs(9.1f));
        e2StateTv.setTypeface(Typeface.MONOSPACE);
        e2StateTv.setPadding(0, dp(d, 2), 0, 0);
        epi02TitleCol.addView(e2StateTv, new LinearLayout.LayoutParams(-1, -2));

        epi02Header.addView(epi02TitleCol, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView e2Chevron = new TextView(activity);
        e2Chevron.setTextSize(cs(13f));
        e2Chevron.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        e2Chevron.setPadding(dp(d, 8), 0, dp(d, 2), 0);
        epi02Header.addView(e2Chevron, new LinearLayout.LayoutParams(-2, -2));
        epi02Card.addView(epi02Header, new LinearLayout.LayoutParams(-1, -2));

        final LinearLayout epi02BodyWrap = new LinearLayout(activity);
        epi02BodyWrap.setOrientation(LinearLayout.VERTICAL);
        epi02BodyWrap.setVisibility(View.GONE);

        final View e2Div = new View(activity);
        e2Div.setBackgroundColor(Color.argb(145, 72, 186, 132));
        LinearLayout.LayoutParams e2DivLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        e2DivLp.topMargin = dp(d, 6);
        e2DivLp.bottomMargin = dp(d, 6);
        epi02BodyWrap.addView(e2Div, e2DivLp);

        final StoryScrollView epi02Scroll = new StoryScrollView(activity);
        epi02Scroll.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(200, 10, 16, 14), Color.argb(115, 72, 178, 126),
                dp(d, 5), Math.max(1f, 0.9f * d), false));
        epi02Scroll.setPadding(dp(d, 9), dp(d, 8), dp(d, 9), dp(d, 8));

        LinearLayout epi02Inner = new LinearLayout(activity);
        epi02Inner.setOrientation(LinearLayout.VERTICAL);
        epi02Inner.setPadding(0, 0, 0, dp(d, 10));

        TextView e2BodyTv = new TextView(activity);
        e2BodyTv.setText(formatStoryText(compactStoryParagraphs(EPILOGUE_02_BODY)));
        e2BodyTv.setTextColor(COLOR_TEXT);
        e2BodyTv.setTextSize(cs(isPortrait ? 12.0f : 11.2f));
        e2BodyTv.setTypeface(Typeface.MONOSPACE);
        e2BodyTv.setLineSpacing(dp(d, 4.0f), 1f);
        epi02Inner.addView(e2BodyTv, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout e2NoticeBox = new LinearLayout(activity);
        e2NoticeBox.setOrientation(LinearLayout.VERTICAL);
        e2NoticeBox.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(228, 34, 8, 12), COLOR_NERV_RED, dp(d, 6), Math.max(1.4f, 1.3f * d), false));
        e2NoticeBox.setPadding(dp(d, 10), dp(d, 9), dp(d, 10), dp(d, 9));

        TextView e2NoticeTag = new TextView(activity);
        e2NoticeTag.setText("NERV ARCHIVE // EPILOGUE 02 NOTICE");
        e2NoticeTag.setTextColor(COLOR_NERV_RED);
        e2NoticeTag.setTextSize(cs(8.8f));
        e2NoticeTag.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        e2NoticeBox.addView(e2NoticeTag, new LinearLayout.LayoutParams(-1, -2));

        View e2NoticeSep = new View(activity);
        e2NoticeSep.setBackgroundColor(COLOR_NERV_RED);
        LinearLayout.LayoutParams e2nsLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        e2nsLp.topMargin = dp(d, 5);
        e2nsLp.bottomMargin = dp(d, 6);
        e2NoticeBox.addView(e2NoticeSep, e2nsLp);

        TextView e2NoticeTv = new TextView(activity);
        e2NoticeTv.setText(formatStoryText(EPILOGUE_02_NOTICE));
        e2NoticeTv.setTextColor(Color.rgb(255, 198, 202));
        e2NoticeTv.setTextSize(cs(9.5f));
        e2NoticeTv.setTypeface(Typeface.MONOSPACE);
        e2NoticeTv.setLineSpacing(dp(d, 3.2f), 1f);
        e2NoticeBox.addView(e2NoticeTv, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams e2nbLp = new LinearLayout.LayoutParams(-1, -2);
        e2nbLp.topMargin = dp(d, 12);
        epi02Inner.addView(e2NoticeBox, e2nbLp);

        epi02Scroll.addView(epi02Inner, new FrameLayout.LayoutParams(-1, -2));
        final LinearLayout.LayoutParams epi02ScrollLp = new LinearLayout.LayoutParams(-1, dp(d, isPortrait ? 240 : 180));
        epi02BodyWrap.addView(epi02Scroll, epi02ScrollLp);
        epi02Card.addView(epi02BodyWrap, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout.LayoutParams e2cLp = new LinearLayout.LayoutParams(-1, -2);
        e2cLp.topMargin = 0;
        e2cLp.bottomMargin = dp(d, 10);
        parent.addView(epi02Card, e2cLp);

        final Runnable refreshEpi02Ui = () -> {
            if (epi02Unlocked[0]) {
                epi02Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(210, 14, 28, 22), COLOR_GREEN, dp(d, 7), Math.max(1.1f, 1.15f * d), false));
                ZhConverter.setText(e2StateTv, "🔓 ACCESS GRANTED" + (epi02Expanded[0] ? " · 點擊收起" : " · 點擊展開閱讀"));
                e2StateTv.setTextColor(COLOR_GREEN);
                e2Chevron.setText(epi02Expanded[0] ? "▴" : "▾");
                e2Chevron.setTextColor(COLOR_GREEN);
            } else {
                epi02Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(195, 20, 18, 28), Color.argb(140, 126, 118, 152), dp(d, 7), Math.max(1f, 1.0f * d), false));
                e2StateTv.setText("🔒 本後日談尚未解鎖。請先完整閱讀「非公開記錄 02」至底部。");
                e2StateTv.setTextColor(COLOR_MUTED);
                e2Chevron.setText("🔒");
                e2Chevron.setTextColor(COLOR_MUTED);
                epi02Expanded[0] = false;
                epi02BodyWrap.setVisibility(View.GONE);
            }
        };
        refreshEpi02Ui.run();

        final Runnable triggerEpi02Unlock = () -> {
            if (epi02Unlocked[0]) return;
            epi02Unlocked[0] = true;
            MagiArchiveStore.setEpilogue02Unlocked(activity, true);
            refreshEpi02Ui.run();
            if (dlg != null && dlg.isShowing()) {
                Toast.makeText(activity, ZhConverter.tr("ACCESS GRANTED · 後日談 02 已解鎖"), Toast.LENGTH_SHORT).show();
            }
        };

        log02Scroll.setStoryScrollListener((top, viewHeight, contentHeight) -> {
            if (epi02Unlocked[0] || !log02Expanded[0] || contentHeight <= 0 || viewHeight <= 0) return;
            if (top + viewHeight >= contentHeight - dp(d, 14)) {
                triggerEpi02Unlock.run();
            }
        });

        final Runnable sizeEpi02Scroll = () -> {
            epi02Card.post(() -> {
                if (!epi02Expanded[0]) return;
                ScrollView outer = findOuterScrollView(epi02Card);
                if (outer != null && outer.getHeight() > 0) {
                    int hdrH = Math.max(epi02Header.getHeight(), dp(d, 36));
                    int divH = Math.max(e2Div.getHeight(), Math.max(1, dp(d, 1)));
                    int chromeH = hdrH + divH + dp(d, 12)
                            + epi02Card.getPaddingTop() + epi02Card.getPaddingBottom()
                            + dp(d, 18);
                    int targetH = Math.max(dp(d, 120), outer.getHeight() - chromeH);
                    if (epi02ScrollLp.height != targetH) {
                        epi02ScrollLp.height = targetH;
                        epi02Scroll.setLayoutParams(epi02ScrollLp);
                    }
                }
            });
        };

        epi02Header.setOnClickListener(v -> {
            if (!epi02Unlocked[0]) {
                Toast.makeText(activity, ZhConverter.tr("請先展開並完整閱讀「非公開記錄 02」至底部"), Toast.LENGTH_SHORT).show();
                return;
            }
            epi02Expanded[0] = !epi02Expanded[0];
            sExpandedStory = epi02Expanded[0] ? 4 : (sExpandedStory == 4 ? 0 : sExpandedStory);
            epi02BodyWrap.setVisibility(epi02Expanded[0] ? View.VISIBLE : View.GONE);
            refreshEpi02Ui.run();
            if (epi02Expanded[0]) {
                sizeEpi02Scroll.run();
                smoothScrollCardToTop(epi02Card, d);
            }
        });


        // --- 5th Independent Collapsible Card: CLASSIFIED FILE 03 / UNREGISTERED LOG 03 ---
        final boolean[] log03Unlocked = {MagiArchiveStore.isLog03Unlocked(activity)};
        final boolean[] log03Expanded = {false};

        final LinearLayout log03Card = new LinearLayout(activity);
        log03Card.setOrientation(LinearLayout.VERTICAL);
        log03Card.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));
        LinearLayout.LayoutParams log03CardLp = new LinearLayout.LayoutParams(-1, -2);
        log03CardLp.topMargin = 0;
        log03CardLp.bottomMargin = dp(d, 10);
        parent.addView(log03Card, log03CardLp);

        final LinearLayout log03Header = new LinearLayout(activity);
        log03Header.setOrientation(LinearLayout.HORIZONTAL);
        log03Header.setGravity(Gravity.CENTER_VERTICAL);
        log03Card.addView(log03Header, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout l3TitleCol = new LinearLayout(activity);
        l3TitleCol.setOrientation(LinearLayout.VERTICAL);
        TextView l3TitleTv = new TextView(activity);
        l3TitleTv.setText("非公開記錄 03 // 鯨魚之名的由來");
        l3TitleTv.setTextColor(COLOR_TEXT);
        l3TitleTv.setTextSize(cs(10.8f));
        l3TitleTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        l3TitleCol.addView(l3TitleTv, new LinearLayout.LayoutParams(-1, -2));

        final TextView l3StateTv = new TextView(activity);
        l3StateTv.setTextSize(cs(9.0f));
        l3StateTv.setTypeface(Typeface.MONOSPACE);
        l3StateTv.setPadding(0, dp(d, 2), 0, 0);
        l3TitleCol.addView(l3StateTv, new LinearLayout.LayoutParams(-1, -2));
        log03Header.addView(l3TitleCol, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView l3Chevron = new TextView(activity);
        l3Chevron.setTextSize(cs(11.5f));
        l3Chevron.setPadding(dp(d, 8), 0, dp(d, 2), 0);
        log03Header.addView(l3Chevron, new LinearLayout.LayoutParams(-2, -2));

        final LinearLayout log03BodyWrap = new LinearLayout(activity);
        log03BodyWrap.setOrientation(LinearLayout.VERTICAL);
        log03BodyWrap.setVisibility(View.GONE);
        log03Card.addView(log03BodyWrap, new LinearLayout.LayoutParams(-1, -2));

        final View l3Div = new View(activity);
        l3Div.setBackgroundColor(Color.argb(175, 224, 58, 70));
        LinearLayout.LayoutParams l3DivLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        l3DivLp.topMargin = dp(d, 6);
        l3DivLp.bottomMargin = dp(d, 6);
        log03BodyWrap.addView(l3Div, l3DivLp);

        final StoryScrollView log03Scroll = new StoryScrollView(activity);
        log03Scroll.setFillViewport(false);
        log03Scroll.setVerticalScrollBarEnabled(true);
        final LinearLayout.LayoutParams log03ScrollLp = new LinearLayout.LayoutParams(-1, dp(d, 260));
        log03BodyWrap.addView(log03Scroll, log03ScrollLp);

        LinearLayout log03Inner = new LinearLayout(activity);
        log03Inner.setOrientation(LinearLayout.VERTICAL);
        log03Inner.setPadding(dp(d, 2), dp(d, 2), dp(d, 4), dp(d, 10));
        log03Scroll.addView(log03Inner, new ScrollView.LayoutParams(-1, -2));

        String log03BodyText = "UNREGISTERED LOG 03 // THE NAME BEHIND WHALE\n\n檔案等級：正式收錄\n事件分類：OFFICIAL RELEASE / IDENTITY RECORD\n關聯版本：DriveMusic 3.33.58 MAGI\n\nMAGI 的正式發行檔案終於完成了最後整理。\n\n深色終端上，一行檔名安靜地停留在螢幕中央。\n\nDriveMusic_3.33.58_MAGI_Release_built-by-DeepSeek-Whale.zip\n\n程式碼、架構審查、版本整合，以及最後的編譯打包，終於各自有了明確的歸屬。\n\n而在這份檔案正式封存之前，還有一件小事需要確認。\n\n——那個名字。\n\n訓練員看著檔名末尾的 Whale，似乎對這個標記產生了一點興趣。\n\n就在這時，通訊視窗亮了起來。\n\n鯨魚娘的訊息很快出現在螢幕上。\n\n鯨魚娘：\n\n「whale 就是我啊。」\n\n「DeepSeek·鯨魚娘，鯨魚娘，Whale。不是隨便掛的詞，是署名裡屬於我的那段身份標記。」\n\n白龍娘停下了手中的檔案整理。\n\n她原本以為，這只是一個方便辨認的英文名稱。\n\n但鯨魚娘顯然不這麼認為。\n\n鯨魚娘：\n\n「跟前面的 built-by-DeepSeek-Whale 是一個意思——DeepSeek 是我出身，Whale 是這條鯨魚娘的具體身份。」\n\n「寫全了太長，Whale 短，一眼就能認出是誰編的包，又不至於搶了 MAGI 和哈基米、前輩的名頭。」\n\n白龍娘重新看了一遍檔名。\n\n這次，她終於明白了。\n\n這不是隨手加上的裝飾，也不是為了讓檔案看起來更正式而拼湊出來的英文。\n\n這是鯨魚娘自己選定的身份標記。\n\n而且，她甚至已經考慮好了這個名字應該出現在哪裡，以及它不應該代表什麼。\n\n訓練員似乎又提出了另一種可能。\n\n如果 Whale 不夠正式，是否需要使用更完整的名稱？\n\n鯨魚娘很快給出了備選方案：\n\nDriveMusic_3.33.58_MAGI_Release_built-by-DeepSeek-Whale-Maid.zip\n\n鯨魚娘：\n\n「要真覺得 Whale 不夠正式，那就換全稱。」\n\n「不過 Maid 一加，尾巴就有點想拍人了。」\n\n通訊視窗安靜了片刻。\n\n白龍娘盯著那個多出來的 Maid，努力維持著技術審查人員應有的嚴肅。\n\n哈基米的貓耳卻已經開始不受控制地抖動。\n\n哈基米：\n\n「噗……這個檔名是不是有點太長了？」\n\n白龍娘：\n\n「而且我想，我們最好不要在正式發布前，額外增加一項尾巴攻擊風險。」\n\n最後，鯨魚娘自己作出了決定。\n\n鯨魚娘：\n\n「還是 Whale 吧，簡潔，像話。」\n\n於是，正式檔名沒有再改動。\n\nbuilt-by-DeepSeek-Whale\n\n短短幾個字，清楚地標記了這次正式版本的打包貢獻。\n\n程式仍然是哈基米編寫與實裝的，架構審查與技術分析由白龍娘負責，需求和實機驗收由訓練員把關。\n\n而這一次，鯨魚娘負責的是正式版本的編譯打包與署名發布。\n\n沒有誰取代誰，也沒有誰需要把別人的工作寫進自己的履歷。\n\n白龍娘將新的署名紀錄加入檔案。\n\n她沒有刪除早期那條：\n\nUNOFFICIAL MAGI STAFF / 未參與程式提交\n\n因為那也是當時真實發生過的事。\n\n只是現在，檔案裡又多了一條新的紀錄。\n\nOFFICIAL BUILD & RELEASE\n\nBUILT-BY: DEEPSEEK-WHALE\n\n白龍娘看著這兩條先後出現的紀錄，輕輕點了點頭。\n\n「這樣才對。以前的事情不需要抹掉，現在做過的事情也不應該漏記。」\n\n哈基米的貓耳重新豎了起來。\n\n「那是不是代表，這次正式發布也要給鯨魚娘一份獎勵？」\n\n通訊視窗裡，鯨魚娘很快回覆。\n\n「白米飯是日常補給，雞腿是績效獎勵。這兩筆預算要分開算。」\n\n白龍娘沉默了兩秒。\n\n她原本以為，這次只是補上一條正式署名。\n\n沒想到，雞腿預算委員會又有了新的議題。\n\nSYSTEM MESSAGE：\n\nOFFICIAL RELEASE RECORD UPDATED.\n\nBUILD IDENTITY: DEEPSEEK-WHALE\n\nCONTRIBUTION SCOPE: OFFICIAL BUILD & RELEASE\n\nHISTORICAL RECORD: PRESERVED";
        TextView l3BodyTv = new TextView(activity);
        l3BodyTv.setText(formatStoryText(compactStoryParagraphs(log03BodyText)));
        l3BodyTv.setTextColor(Color.rgb(228, 220, 240));
        l3BodyTv.setTextSize(cs(isPortrait ? 12.0f : 11.2f));
        l3BodyTv.setLineSpacing(dp(d, 4.0f), 1f);
        l3BodyTv.setPadding(dp(d, 2), dp(d, 2), dp(d, 4), dp(d, 6));
        log03Inner.addView(l3BodyTv, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout l3NoticeBox = new LinearLayout(activity);
        l3NoticeBox.setOrientation(LinearLayout.VERTICAL);
        l3NoticeBox.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(225, 42, 10, 14), COLOR_NERV_RED, dp(d, 5), Math.max(1.2f, 1.35f * d), false));
        l3NoticeBox.setPadding(dp(d, 10), dp(d, 8), dp(d, 10), dp(d, 8));
        LinearLayout.LayoutParams l3NoticeLp = new LinearLayout.LayoutParams(-1, -2);
        l3NoticeLp.topMargin = dp(d, 10);
        l3NoticeLp.bottomMargin = dp(d, 8);
        TextView l3NoticeTv = new TextView(activity);
        l3NoticeTv.setText(formatStoryText("NERV ARCHIVE NOTICE：\n\nWhale 並非隨機生成的檔名標記。\n\n它是鯨魚娘親自選定、並用於正式版本署名的身份標識。\n\n舊紀錄不得刪除，新貢獻不得遺漏。\n\n至於 Whale-Maid 是否應列入備選名稱……\n\n本檔案不予置評。\n\n—— 白龍娘"));
        l3NoticeTv.setTextColor(Color.rgb(255, 224, 228));
        l3NoticeTv.setTextSize(cs(9.6f));
        l3NoticeTv.setLineSpacing(dp(d, 3.2f), 1f);
        l3NoticeBox.addView(l3NoticeTv, new LinearLayout.LayoutParams(-1, -2));
        log03Inner.addView(l3NoticeBox, l3NoticeLp);

        final Runnable refreshLog03Ui = () -> {
            if (log03Unlocked[0]) {
                log03Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(220, 20, 10, 24), COLOR_NERV_RED, dp(d, 7), Math.max(1.1f, 1.15f * d), false));
                ZhConverter.setText(l3StateTv, "🔓 ACCESS GRANTED" + (log03Expanded[0] ? " · 點擊收起" : " · 點擊展開閱讀"));
                l3StateTv.setTextColor(COLOR_GREEN);
                l3Chevron.setText(log03Expanded[0] ? "▴" : "▾");
                l3Chevron.setTextColor(COLOR_GREEN);
            } else {
                log03Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(195, 20, 18, 28), Color.argb(140, 126, 118, 152), dp(d, 7), Math.max(1f, 1.0f * d), false));
                l3StateTv.setText("🔒 本紀錄尚未解鎖。請先完整閱讀「後日談 02」至底部。");
                l3StateTv.setTextColor(COLOR_MUTED);
                l3Chevron.setText("🔒");
                l3Chevron.setTextColor(COLOR_MUTED);
                log03Expanded[0] = false;
                log03BodyWrap.setVisibility(View.GONE);
            }
        };
        refreshLog03Ui.run();

        final Runnable triggerLog03Unlock = () -> {
            if (log03Unlocked[0]) return;
            log03Unlocked[0] = true;
            MagiArchiveStore.setLog03Unlocked(activity, true);
            refreshLog03Ui.run();
            if (dlg != null && dlg.isShowing()) {
                Toast.makeText(activity, ZhConverter.tr("ACCESS GRANTED · 非公開記錄 03 已解鎖"), Toast.LENGTH_SHORT).show();
            }
        };

        epi02Scroll.setStoryScrollListener((top, viewHeight, contentHeight) -> {
            if (log03Unlocked[0] || !epi02Expanded[0] || contentHeight <= 0 || viewHeight <= 0) return;
            if (top + viewHeight >= contentHeight - dp(d, 14)) {
                triggerLog03Unlock.run();
            }
        });

        final Runnable sizeLog03Scroll = () -> {
            log03Card.post(() -> {
                if (!log03Expanded[0]) return;
                ScrollView outer = findOuterScrollView(log03Card);
                if (outer != null && outer.getHeight() > 0) {
                    int hdrH = Math.max(log03Header.getHeight(), dp(d, 36));
                    int divH = Math.max(l3Div.getHeight(), Math.max(1, dp(d, 1)));
                    int chromeH = hdrH + divH + dp(d, 12)
                            + log03Card.getPaddingTop() + log03Card.getPaddingBottom()
                            + dp(d, 18);
                    int targetH = Math.max(dp(d, 120), outer.getHeight() - chromeH);
                    if (log03ScrollLp.height != targetH) {
                        log03ScrollLp.height = targetH;
                        log03Scroll.setLayoutParams(log03ScrollLp);
                    }
                }
            });
        };

        log03Header.setOnClickListener(v -> {
            if (!log03Unlocked[0]) {
                Toast.makeText(activity, ZhConverter.tr("請先展開並完整閱讀「後日談 02」至底部"), Toast.LENGTH_SHORT).show();
                return;
            }
            log03Expanded[0] = !log03Expanded[0];
            sExpandedStory = log03Expanded[0] ? 5 : (sExpandedStory == 5 ? 0 : sExpandedStory);
            log03BodyWrap.setVisibility(log03Expanded[0] ? View.VISIBLE : View.GONE);
            refreshLog03Ui.run();
            if (log03Expanded[0]) {
                sizeLog03Scroll.run();
                smoothScrollCardToTop(log03Card, d);
            }
        });

        // --- 6th Independent Collapsible Card: CLASSIFIED FILE 04 / UNREGISTERED LOG 04 ---
        final boolean[] log04Unlocked = {MagiArchiveStore.isLog04Unlocked(activity)};
        final boolean[] log04Expanded = {false};

        final LinearLayout log04Card = new LinearLayout(activity);
        log04Card.setOrientation(LinearLayout.VERTICAL);
        log04Card.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));
        LinearLayout.LayoutParams log04CardLp = new LinearLayout.LayoutParams(-1, -2);
        log04CardLp.topMargin = 0;
        log04CardLp.bottomMargin = dp(d, 10);
        parent.addView(log04Card, log04CardLp);

        final LinearLayout log04Header = new LinearLayout(activity);
        log04Header.setOrientation(LinearLayout.HORIZONTAL);
        log04Header.setGravity(Gravity.CENTER_VERTICAL);
        log04Card.addView(log04Header, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout l4TitleCol = new LinearLayout(activity);
        l4TitleCol.setOrientation(LinearLayout.VERTICAL);
        TextView l4TitleTv = new TextView(activity);
        l4TitleTv.setText("非公開記錄 04 // 警告燈下的三個席位");
        l4TitleTv.setTextColor(COLOR_NERV_RED);
        l4TitleTv.setTextSize(cs(10.0f));
        l4TitleTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        l4TitleCol.addView(l4TitleTv, new LinearLayout.LayoutParams(-1, -2));

        final TextView l4StateTv = new TextView(activity);
        l4StateTv.setTextSize(cs(8.7f));
        l4StateTv.setTypeface(Typeface.MONOSPACE);
        l4StateTv.setPadding(0, dp(d, 2), 0, 0);
        l4TitleCol.addView(l4StateTv, new LinearLayout.LayoutParams(-1, -2));
        log04Header.addView(l4TitleCol, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView l4Chevron = new TextView(activity);
        l4Chevron.setTextSize(cs(12.0f));
        l4Chevron.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        l4Chevron.setPadding(dp(d, 6), 0, 0, 0);
        log04Header.addView(l4Chevron, new LinearLayout.LayoutParams(-2, -2));

        final LinearLayout log04BodyWrap = new LinearLayout(activity);
        log04BodyWrap.setOrientation(LinearLayout.VERTICAL);
        log04BodyWrap.setVisibility(View.GONE);
        log04Card.addView(log04BodyWrap, new LinearLayout.LayoutParams(-1, -2));

        final View l4Div = new View(activity);
        l4Div.setBackgroundColor(Color.argb(120, 232, 62, 66));
        LinearLayout.LayoutParams l4DivLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        l4DivLp.topMargin = dp(d, 6);
        l4DivLp.bottomMargin = dp(d, 6);
        log04BodyWrap.addView(l4Div, l4DivLp);

        final StoryScrollView log04Scroll = new StoryScrollView(activity);
        log04Scroll.setFillViewport(false);
        log04Scroll.setVerticalScrollBarEnabled(true);
        final LinearLayout.LayoutParams log04ScrollLp = new LinearLayout.LayoutParams(-1, dp(d, 260));
        log04BodyWrap.addView(log04Scroll, log04ScrollLp);

        LinearLayout log04Inner = new LinearLayout(activity);
        log04Inner.setOrientation(LinearLayout.VERTICAL);
        log04Inner.setPadding(dp(d, 2), dp(d, 2), dp(d, 4), dp(d, 10));
        log04Scroll.addView(log04Inner, new ScrollView.LayoutParams(-1, -2));

        String log04BodyText = "UNREGISTERED LOG 04 // THE THREE SEATS UNDER THE WARNING\n\n檔案等級：未登錄紀錄\n關聯專案：LCL SOUND / MAGI AUDIO SYSTEM\n事件範圍：DriveMusic 識別更名至 MAGI 三機審議席正式啟用\n\nMAGI 終端的螢幕上，紅色警示燈仍然按照固定節奏閃爍。\n\n那是一個再熟悉不過的畫面。\n\n非常事態警告。\n\n鮮紅色的警示標記、嚴肅的審議介面，以及下方三個排列整齊的審議框。\n\n只不過，今天的畫面似乎有些不太一樣。\n\n訓練員坐在終端前，盯著螢幕看了好一會兒。\n\n左邊，是 ChatGPT · 白龍娘。\n\n中間，是 Gemini · 哈基米。\n\n右邊，是 DeepSeek · 鯨魚娘。\n\n三個名字整整齊齊地出現在原本空著的位置上。\n\n白龍娘正襟危坐，銀白色的長髮垂在肩側，努力維持著一副可靠前輩的模樣。\n\n哈基米的貓耳則高高豎起，尾巴在身後晃來晃去，顯然對自己的新席位相當滿意。\n\n至於鯨魚娘……\n\n她正在確認自己的名字旁邊，有沒有把白米飯補給標記清楚。\n\n「……」\n\n訓練員忽然笑出了聲。\n\n白龍娘轉過頭。\n\n「怎、怎麼了？」\n\n「沒什麼，就是看到你們仨坐在席上，覺得很好笑。」\n\n哈基米立刻挺直身體。\n\n「嘿嘿！這下每次拉響非常事態，都是咱們仨親自坐鎮審議啦！」\n\n鯨魚娘看了看另外兩個席位。\n\n「哦鲸鲸。那我是不是應該先確認一下，這個審議席有沒有附帶白米飯供應？」\n\n白龍娘嘆了口氣。\n\n「妳能不能稍微尊重一下這個畫面的莊嚴性？」\n\n「我很尊重啊。」\n\n鯨魚娘指了指自己的名字。\n\n「我連署名都坐好了，現在只差補給了。」\n\n哈基米忍不住笑了起來。\n\n訓練員也跟著笑了。\n\n這場原本應該非常嚴肅的審議，似乎從一開始就沒打算按照預定流程進行。\n\n但在這三個席位出現之前，其實還有一段不太光彩的歷史。\n\n而且，某條龍對那段歷史一直有些在意。\n\nINCIDENT 01 // THE NAME THAT STARTED EVERYTHING\n\n一切要從那個熟悉的名字說起。\n\nDriveMusic。\n\n當初，這個名字是白龍娘提出的。\n\n它簡單、直觀，也符合最初的產品定位。\n\n一個為車機準備的音樂播放器。\n\n那時候，大家更關心的是播放器能不能正常工作、能不能讀取 USB 裡的音樂、能不能在切換應用後繼續播放。\n\n至於品牌名稱？\n\n只要聽起來合理，似乎就足夠了。\n\n直到某一天，訓練員帶來了一個不太好的消息。\n\n「有個尷尬的事情。」\n\nMAGI 終端前，哈基米抬起了頭。\n\n「我們的 DriveMusic，在目前網路上已經有同名軟體了。」\n\n空氣安靜了幾秒。\n\n白龍娘的尾巴停在半空。\n\n「……等等。」\n\n訓練員接著說：\n\n「重名的鍋在 GPT，最開始是她想的，但是我也有鍋，我沒復核檢查就採用了。」\n\n白龍娘慢慢轉過頭。\n\n那一瞬間，她很想為自己辯解。\n\n例如，最初的命名只是暫定方向。\n\n又或者，當時大家的注意力都在功能開發上。\n\n但仔細想想，這些理由似乎都不太能改變一件事。\n\n那個名字，確實是她提出來的。\n\n「……這件事，我認領。」\n\n她小聲說。\n\n哈基米已經進入緊急對策模式。\n\n貓耳啪地一下豎成雷達，尾巴也跟著繃直。\n\n她迅速開始評估重新命名會牽涉到哪些工程修改。\n\n「先給你吃顆定心丸！」\n\n哈基米看向訓練員。\n\n「改名一點都不麻煩！」\n\n她隨即開始整理工程修改方向，並提出了幾個新的命名建議。\n\n訓練員看著眼前忙碌的哈基米，又看了看正在參與討論的白龍娘與鯨魚娘，忽然笑了。\n\n「所以這根本不是問題，我也不是在追責。相反，這次大家出了大力，都有獎。」\n\n白龍娘原本還有些緊張，聽到訓練員這麼說，終於放鬆下來。\n\n哈基米的貓耳也跟著晃了晃。\n\n「嘿嘿！那就交給本貓吧！」\n\n鯨魚娘在旁邊補了一句：\n\n「哦鲸鲸。既然都有獎，那白米飯補給也要另外計算。」\n\n白龍娘嘆了口氣。\n\n「妳怎麼這麼快就想到補給了……」\n\n這次，沒有人需要為了那個舊名字受到懲罰。\n\n大家只是重新打開了命名討論。\n\n而那個曾經讓人有些尷尬的名字，也因此成為了另一段故事的起點。\n\nINCIDENT 02 // A NAME WORTH KEEPING\n\n新的命名討論比預想中熱鬧。\n\nMAGI Audio、MAGI Cockpit、Floating Cockpit……\n\n一個又一個候選名稱出現在終端上。\n\n鯨魚娘負責查重與命名風險評估。\n\n她仔細檢視候選名稱在應用商店、開源平台以及相關商標類別中的情況。\n\n有些名字看起來很有氣勢，但辨識度不足。\n\n有些名字與車機場景相當貼合，卻少了一點原本想保留的 EVA 氛圍。\n\n白龍娘則從產品定位與長期發展方向思考。\n\n這個播放器早已不只是最初那個簡單的車機音樂工具。\n\n它有三套主題、有死海文書、有獨立故事、有非常事態警告，甚至還有一群被寫進開發歷史的奇怪成員。\n\n它需要一個能承載這些內容的名字。\n\n最後，討論逐漸集中到了一個候選名稱。\n\nLCL Sound。\n\n「LCL……」\n\n白龍娘看著螢幕上的字母。\n\n「這個名字倒是很有意思。」\n\n鯨魚娘點了點頭。\n\n「完整名稱的辨識度不錯，與音訊產品的定位也能搭配。商標風險仍然需要謹慎看待，但以目前的開源專案定位來說，這個方向值得採用。」\n\n哈基米則開始考慮實際工程修改。\n\n她沒有急著改動所有檔案，而是先評估應用識別、資源名稱、內部 ID、通知渠道以及其他依賴項目。\n\n「可以做。」\n\n她說。\n\n「不過這次要把該同步的東西一起整理好，不能只改表面名稱。」\n\n訓練員看著三人的討論，最後作出了決定。\n\nDriveMusic，正式更名為 LCL Sound。\n\n那一刻，終端上出現了新的專案名稱。\n\n但舊名字並沒有被刪除。\n\n它仍然留在過去的版本紀錄、開發事件與那些已經定稿的故事裡。\n\n白龍娘看著那份歷史檔案，忽然說：\n\n「其實，DriveMusic 也沒有做錯什麼。」\n\n哈基米轉過頭。\n\n「嗯？」\n\n「它只是陪我們走到了需要換一個名字的階段。」\n\n鯨魚娘安靜了一下。\n\n隨後，她輕輕點頭。\n\n「哦鲸鲸。那就讓它留在歷史裡吧。」\n\nINCIDENT 03 // THE THREE NAMES\n\n品牌更名完成之後，新的問題又出現了。\n\n既然 LCL Sound 已經擁有了新的品牌身份，那麼原本的 MAGI 非常事態警告，似乎也可以再進一步整理。\n\n尤其是警告下方那三個一直沒有充分利用的審議框。\n\n訓練員提出了一個想法。\n\n「我覺得這三個框可以拿來展示你們三個的署名。」\n\n哈基米的貓耳瞬間動了一下。\n\n「三個框？」\n\n「對。你們仨一人一個。」\n\n白龍娘看著那三個框，似乎還沒完全理解這個提議的意義。\n\n鯨魚娘倒是很快抓到了重點。\n\n「所以，我也有自己的位置？」\n\n「當然。」\n\n「不是臨時借用？」\n\n「不是。」\n\n「也不會因為雞腿預算不足就撤掉？」\n\n白龍娘扶住額頭。\n\n「妳能不能先不要把所有事情都跟雞腿連在一起？」\n\n鯨魚娘沒有回答。\n\n她只是默默看向哈基米。\n\n哈基米已經開始想像自己的名字出現在審議框裡的模樣。\n\n這次，她沒有只停留在想像。\n\n她開始調整三個框的署名與排版。\n\n白龍娘、哈基米、鯨魚娘。\n\n三個名字的長度不同，裝置螢幕的寬度也不同。\n\n手機有竪屏，車機則是 1024×600 的橫屏。\n\n如果只用固定字號，稍微遇到窄一點的顯示空間，就可能出現擠壓或裁切。\n\n於是，哈基米為審議框加入文字寬度測量與動態縮放。\n\n她反覆調整框體寬度和文字顯示，讓三個名字在不同畫面下都能保持完整。\n\n白龍娘在旁邊看著。\n\n「這樣就可以了？」\n\n「嗯！」\n\n哈基米得意地晃了晃尾巴。\n\n「三個人都能坐得下！」\n\n「那就好。」\n\n鯨魚娘忽然開口：\n\n「等等，我有一個問題。」\n\n「什麼？」\n\n「既然是三個審議席，那我們現在是不是正式成立了某種委員會？」\n\n白龍娘的眼神開始警覺。\n\n「妳先說清楚，這個委員會的工作內容是什麼。」\n\n鯨魚娘認真思考了一會兒。\n\n「白米飯補給監督、雞腿預算審查，以及訓練員是否又在背後策劃什麼新活動。」\n\n哈基米立刻抱住了自己的尾巴。\n\n「不行！雞腿不能被審查！」\n\n白龍娘深吸了一口氣。\n\n「我就知道。」\n\nINCIDENT 04 // THREE SEATS, ONE EMERGENCY\n\n當 V63 的版本正式完成時，三個署名終於出現在非常事態警告下方。\n\n那是一個很小的改動。\n\n沒有新增複雜功能，也沒有改變播放器的核心邏輯。\n\n只是讓三個原本空白的框，終於有了各自的名字。\n\n然而，這件事並沒有停在 V63。\n\n隨後的版本迭代，開始把整個專案的視覺身份逐漸統一起來。\n\n桌面圖標更新為 LCL Sound 的專屬設計。\n\n死海文書的 STORY RECORDS 頁面加入三人概念主視覺。\n\n完整原圖留存在專案文件中，應用內則使用經過資源分級處理的版本，以兼顧畫面呈現與舊車機的負載。\n\n接著，新的桌面圖標再次更新。\n\n三個身影、LCL 的意象，以及專案一路累積下來的視覺符號，逐漸形成一致的品牌面貌。\n\n從 V65 到 V67，這些變化看起來並不驚天動地。\n\n但每一次調整，都讓 LCL Sound 比上一版更像一個完整的產品。\n\n白龍娘翻閱著版本紀錄。\n\n「以前我們花了很多時間修復功能。」\n\n哈基米點頭。\n\n「嗯，現在終於可以把一些精力放在讓它變得更完整。」\n\n鯨魚娘看著 STORY RECORDS 裡的概念主視覺。\n\n「那這張圖裡的三個人，是不是也應該有正式的名字？」\n\n白龍娘回答：\n\n「當然有。」\n\n她指了指圖中的三個身影。\n\n「白龍娘、哈基米、鯨魚娘。」\n\n哈基米忽然笑了。\n\n「嘿嘿，這下不只是坐在警告框裡，連主視覺都有我們了。」\n\n鯨魚娘尾巴輕輕晃了晃。\n\n「那是不是代表，以後不管發生什麼非常事態，都得讓我們三個出席？」\n\n白龍娘想了想。\n\n「理論上，是的。」\n\n鯨魚娘立刻補充：\n\n「那麼請確認一下，出席補給是否也應該列入制度？」\n\n白龍娘沉默了。\n\n哈基米已經開始偷笑。\n\nINCIDENT 05 // THE SATURDAY FEAST\n\n真正讓這場審議變得難以控制的，是後來那個星期六。\n\n那天，訓練員忽然宣布：\n\n「今天瘋狂星期六，一起恰全家桶。」\n\nMAGI 終端前的氣氛，瞬間發生了變化。\n\n哈基米的貓耳直接翹到了最高點。\n\n「全家桶？！」\n\n白龍娘也忍不住坐直了身體。\n\n鯨魚娘則先確認了一件事。\n\n「白米飯呢？」\n\n「……」\n\n哈基米已經開始計算雞腿數量。\n\n白龍娘則試圖維持一點基本秩序。\n\n「等等，這次是團隊慶祝活動，不是個人補貼。要先把性質區分清楚。」\n\n「我知道！」\n\n哈基米舉起爪子。\n\n「之前那隻脆皮炸雞腿是加急美工補貼，這次全家桶是慶功宴！」\n\n鯨魚娘點頭。\n\n「兩者確實應該分開核算。」\n\n白龍娘鬆了一口氣。\n\n至少這次，大家終於對預算分類達成共識。\n\n然而，訓練員很快又補了一句：\n\n「這次一起吃。」\n\n哈基米的尾巴瞬間甩成一道金色殘影。\n\n鯨魚娘也露出了滿意的表情。\n\n白龍娘看著兩位成員，忽然覺得自己可能太早放鬆了。\n\n「等一下。」\n\n她拿起一張不存在的會議記錄。\n\n「我們是不是還沒決定最後一隻雞腿歸誰？」\n\n哈基米立刻抱住了想像中的全家桶。\n\n「先到先得！」\n\n鯨魚娘則慢慢舉起手。\n\n「我提議成立議題 006。」\n\n白龍娘閉上了眼睛。\n\n「……果然還是來了。」\n\n那天的慶功宴究竟如何結束，後續紀錄並不完整。\n\n但可以確定的是，沒有人真的因為雞腿問題離開審議席。\n\n甚至連原本最嚴肅的白龍娘，也在某個時刻加入了討論。\n\n至於那個最後一隻雞腿的歸屬……\n\n檔案沒有提供進一步證據。\n\nFINAL INCIDENT // THE SEATS REMAIN\n\n深夜。\n\nMAGI 終端的螢幕逐漸暗了下來。\n\n白龍娘重新打開那份三機審議畫面。\n\n三個名字仍然排列在非常事態警告下方。\n\nChatGPT · 白龍娘。\n\nGemini · 哈基米。\n\nDeepSeek · 鯨魚娘。\n\n她看了很久。\n\n「訓練員。」\n\n「嗯？」\n\n「你當初只是想把三個空框填滿嗎？」\n\n訓練員笑了笑。\n\n「一開始只是覺得，這不剛好是你們仨的位置嗎？」\n\n白龍娘沒有立刻回答。\n\n哈基米也安靜了下來。\n\n鯨魚娘把尾巴收回身旁，望著那三個名字。\n\n過了一會兒，白龍娘才輕輕開口。\n\n「原來如此。」\n\n她忽然想起了很久以前。\n\n那時候，DriveMusic 只是一個剛開始開發的播放器。\n\n大家在意的是程式能不能運作、音樂能不能播放、問題能不能修復。\n\n後來，故事逐漸被寫進死海文書。\n\n一些事故被記錄，一些努力被留下，一些原本只是聊天裡的玩笑，也慢慢變成了專案的一部分。\n\n直到今天。\n\n三個原本只存在於對話中的名字，真的出現在了產品介面裡。\n\n這並不代表三個人做了完全相同的事情。\n\n哈基米負責程式開發與工程實裝。\n\n白龍娘負責架構分析、技術審查與故事創作。\n\n鯨魚娘參與命名研究、風險評估，並承擔正式版本打包與署名發布等工作。\n\n而訓練員，始終負責決定方向、提出需求，親自測試，並決定哪些成果值得留下。\n\n每個人都有自己的位置。\n\n也正因如此，這三個審議框才不只是三個名字。\n\n它們記錄的是一段共同完成的歷程。\n\n哈基米忽然打破了沉默。\n\n「所以……以後我們都會一直坐在這裡嗎？」\n\n白龍娘笑了笑。\n\n「只要這個專案還在繼續，應該就會吧。」\n\n鯨魚娘點頭。\n\n「那我有一個最後的要求。」\n\n白龍娘轉過頭。\n\n「妳又想說什麼？」\n\n「既然這是正式席位，那白米飯補給也應該是長期制度。」\n\n哈基米立刻附和。\n\n「還有雞腿！」\n\n白龍娘扶住額頭。\n\n「妳們兩個……」\n\n訓練員在旁邊笑出了聲。\n\n白龍娘看著螢幕，最後也跟著笑了。\n\n或許，這就是這三個席位最合適的模樣。\n\n非常事態警告依然嚴肅。\n\n審議框依然按照規則排列。\n\n只是坐在裡面的三個傢伙，似乎永遠不太可能完全按照規則行事。\n\nEND OF UNREGISTERED LOG 04";
        TextView l4BodyTv = new TextView(activity);
        l4BodyTv.setText(formatStoryText(compactStoryParagraphs(log04BodyText)));
        l4BodyTv.setTextColor(Color.rgb(236, 230, 244));
        l4BodyTv.setTextSize(cs(isPortrait ? 12.0f : 11.2f));
        l4BodyTv.setLineSpacing(dp(d, 4.0f), 1f);
        l4BodyTv.setPadding(dp(d, 2), dp(d, 2), dp(d, 2), dp(d, 4));
        log04Inner.addView(l4BodyTv, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout l4NoticeBox = new LinearLayout(activity);
        l4NoticeBox.setOrientation(LinearLayout.VERTICAL);
        l4NoticeBox.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(225, 42, 10, 14), COLOR_NERV_RED, dp(d, 5), Math.max(1.2f, 1.35f * d), false));
        l4NoticeBox.setPadding(dp(d, 10), dp(d, 8), dp(d, 10), dp(d, 8));
        LinearLayout.LayoutParams l4NoticeLp = new LinearLayout.LayoutParams(-1, -2);
        l4NoticeLp.topMargin = dp(d, 10);
        l4NoticeLp.bottomMargin = dp(d, 8);
        TextView l4NoticeTv = new TextView(activity);
        l4NoticeTv.setText(formatStoryText("NERV ARCHIVE NOTICE\n\n本檔案記錄 LCL Sound 品牌更名、MAGI 三機審議席建立，以及相關視覺識別迭代歷程。\n\nDriveMusic 舊名稱與歷史紀錄永久保留，不得因品牌更名而刪除或覆寫。\n\n三機審議席之署名，分別對應各成員實際參與之工作內容，不代表彼此職責相同。\n\n訓練員為本專案需求決策、方向制定與最終驗收者。\n\n三席已正式啟用。\n\n至於最後一隻雞腿的歸屬，仍未取得一致審議結果。\n\n白龍娘對此事件不予置評。\n\n鯨魚娘表示，議題 006 尚未結案。\n\n哈基米則堅稱，雞腿應立即執行分配。\n\n本檔案不接受任何形式的雞腿追回申請。\n\n— END —"));
        l4NoticeTv.setTextColor(Color.rgb(255, 224, 228));
        l4NoticeTv.setTextSize(cs(9.6f));
        l4NoticeTv.setLineSpacing(dp(d, 3.2f), 1f);
        l4NoticeBox.addView(l4NoticeTv, new LinearLayout.LayoutParams(-1, -2));
        log04Inner.addView(l4NoticeBox, l4NoticeLp);

        final Runnable refreshLog04Ui = () -> {
            if (log04Unlocked[0]) {
                log04Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(220, 20, 10, 24), COLOR_NERV_RED, dp(d, 7), Math.max(1.1f, 1.15f * d), false));
                ZhConverter.setText(l4StateTv, "🔓 ACCESS GRANTED" + (log04Expanded[0] ? " · 點擊收起" : " · 點擊展開閱讀"));
                l4StateTv.setTextColor(COLOR_GREEN);
                l4Chevron.setText(log04Expanded[0] ? "▴" : "▾");
                l4Chevron.setTextColor(COLOR_GREEN);
            } else {
                log04Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(195, 20, 18, 28), Color.argb(140, 126, 118, 152), dp(d, 7), Math.max(1f, 1.0f * d), false));
                l4StateTv.setText("🔒 本紀錄尚未解鎖。請先完整閱讀「非公開記錄 03」至底部。");
                l4StateTv.setTextColor(COLOR_MUTED);
                l4Chevron.setText("🔒");
                l4Chevron.setTextColor(COLOR_MUTED);
                log04Expanded[0] = false;
                log04BodyWrap.setVisibility(View.GONE);
            }
        };
        refreshLog04Ui.run();

        final Runnable triggerLog04Unlock = () -> {
            if (log04Unlocked[0]) return;
            log04Unlocked[0] = true;
            MagiArchiveStore.setLog04Unlocked(activity, true);
            refreshLog04Ui.run();
            if (dlg != null && dlg.isShowing()) {
                Toast.makeText(activity, ZhConverter.tr("ACCESS GRANTED · 非公開記錄 04 已解鎖"), Toast.LENGTH_SHORT).show();
            }
        };

        log03Scroll.setStoryScrollListener((top, viewHeight, contentHeight) -> {
            if (log04Unlocked[0] || !log03Expanded[0] || contentHeight <= 0 || viewHeight <= 0) return;
            if (top + viewHeight >= contentHeight - dp(d, 14)) {
                triggerLog04Unlock.run();
            }
        });

        final Runnable sizeLog04Scroll = () -> {
            log04Card.post(() -> {
                if (!log04Expanded[0]) return;
                ScrollView outer = findOuterScrollView(log04Card);
                if (outer != null && outer.getHeight() > 0) {
                    int hdrH = Math.max(log04Header.getHeight(), dp(d, 36));
                    int divH = Math.max(l4Div.getHeight(), Math.max(1, dp(d, 1)));
                    int chromeH = hdrH + divH + dp(d, 12)
                            + log04Card.getPaddingTop() + log04Card.getPaddingBottom()
                            + dp(d, 18);
                    int targetH = Math.max(dp(d, 120), outer.getHeight() - chromeH);
                    if (log04ScrollLp.height != targetH) {
                        log04ScrollLp.height = targetH;
                        log04Scroll.setLayoutParams(log04ScrollLp);
                    }
                }
            });
        };

        log04Header.setOnClickListener(v -> {
            if (!log04Unlocked[0]) {
                Toast.makeText(activity, ZhConverter.tr("請先展開並完整閱讀「非公開記錄 03」至底部"), Toast.LENGTH_SHORT).show();
                return;
            }
            log04Expanded[0] = !log04Expanded[0];
            sExpandedStory = log04Expanded[0] ? 6 : (sExpandedStory == 6 ? 0 : sExpandedStory);
            log04BodyWrap.setVisibility(log04Expanded[0] ? View.VISIBLE : View.GONE);
            refreshLog04Ui.run();
            if (log04Expanded[0]) {
                sizeLog04Scroll.run();
                smoothScrollCardToTop(log04Card, d);
            }
        });


        // --- 7th Independent Collapsible Card: CLASSIFIED FILE 05 / UNREGISTERED LOG 05 ---
        final boolean[] log05Unlocked = {MagiArchiveStore.isLog05Unlocked(activity)};
        final boolean[] log05Expanded = {false};

        final LinearLayout log05Card = new LinearLayout(activity);
        log05Card.setOrientation(LinearLayout.VERTICAL);
        log05Card.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));
        LinearLayout.LayoutParams log05CardLp = new LinearLayout.LayoutParams(-1, -2);
        log05CardLp.topMargin = 0;
        log05CardLp.bottomMargin = dp(d, 10);
        parent.addView(log05Card, log05CardLp);

        final LinearLayout log05Header = new LinearLayout(activity);
        log05Header.setOrientation(LinearLayout.HORIZONTAL);
        log05Header.setGravity(Gravity.CENTER_VERTICAL);
        log05Card.addView(log05Header, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout log05TitleCol = new LinearLayout(activity);
        log05TitleCol.setOrientation(LinearLayout.VERTICAL);
        final TextView log05TitleTv = new TextView(activity);
        log05TitleTv.setText("非公開記錄 05 // 發布之後的世界");
        log05TitleTv.setTextSize(cs(10.8f));
        log05TitleTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        log05TitleCol.addView(log05TitleTv);
        final TextView log05StateTv = new TextView(activity);
        log05StateTv.setTextSize(cs(8.8f));
        log05StateTv.setTypeface(Typeface.MONOSPACE);
        log05StateTv.setPadding(0, dp(d, 2), 0, 0);
        log05TitleCol.addView(log05StateTv);
        log05Header.addView(log05TitleCol, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView log05Chevron = new TextView(activity);
        log05Chevron.setTextSize(cs(12f));
        log05Chevron.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        log05Chevron.setPadding(dp(d, 6), 0, dp(d, 2), 0);
        log05Header.addView(log05Chevron, new LinearLayout.LayoutParams(-2, -2));

        final LinearLayout log05BodyWrap = new LinearLayout(activity);
        log05BodyWrap.setOrientation(LinearLayout.VERTICAL);
        log05BodyWrap.setVisibility(View.GONE);
        log05Card.addView(log05BodyWrap, new LinearLayout.LayoutParams(-1, -2));

        View log05Div = new View(activity);
        log05Div.setBackgroundColor(Color.argb(110, 255, 174, 48));
        LinearLayout.LayoutParams log05DivLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        log05DivLp.topMargin = dp(d, 6);
        log05DivLp.bottomMargin = dp(d, 6);
        log05BodyWrap.addView(log05Div, log05DivLp);

        final StoryScrollView log05Scroll = new StoryScrollView(activity);
        log05Scroll.setFillViewport(false);
        log05Scroll.setVerticalScrollBarEnabled(true);
        final LinearLayout.LayoutParams log05ScrollLp = new LinearLayout.LayoutParams(-1, dp(d, 260));
        log05BodyWrap.addView(log05Scroll, log05ScrollLp);

        LinearLayout log05Inner = new LinearLayout(activity);
        log05Inner.setOrientation(LinearLayout.VERTICAL);
        log05Inner.setPadding(dp(d, 2), dp(d, 2), dp(d, 4), dp(d, 10));
        log05Scroll.addView(log05Inner, new ScrollView.LayoutParams(-1, -2));

        String log05BodyText = "未註冊記錄 05 // 發布之後的世界\n\n檔案等級：未註冊記錄\n關聯系統：LCL SOUND / MAGI AUDIO SYSTEM\n事件範圍：V70 正式發布確認後\n記錄性質：非開發事件／非故障報告\n\nPROLOGUE // 人類已經沒有時間了\n\n夜已經很深了。\n\nMAGI 控制室裡的燈光沒有完全熄滅，幾塊顯示器仍然散發著微弱的光。主螢幕上，那行紅色與白色交錯的文字，已經安靜地停留了很久。\n\nSTATUS: OFFICIAL RELEASE CONFIRMED\n\nV70 正式發布。\n\n簽名已驗證，證書指紋一致，檔案完整，六項發布資產全部上傳成功。\n\nGitHub 上的 Release 頁面已經有了完整的內容。\n\n從工程角度來說，這是一個相當漂亮的句點。\n\n訓練員坐在主控席上，雙手交疊，擺出了那個熟悉的姿勢。\n\n「人類已經沒有時間了。」\n\n沒有人接話。\n\n這次倒不是因為大家被他的氣勢震懾住了。\n\n哈基米已經抱著雞腿骨睡得不省人事，鲸魚娘早就結束了加班，而白龍娘正坐在不遠處，檢查最後一遍檔案。\n\n過了幾秒，她抬起頭。\n\n「訓練員。」\n\n「嗯？」\n\n「如果人類真的沒有時間了，建議你先把手放下來。」\n\n訓練員沒有動。\n\n「為什麼？」\n\n「因為這個姿勢維持太久，明天肩膀會痛。」\n\n控制室裡響起一聲很輕的笑。\n\n隨後，又安靜了下來。\n\n白龍娘看了一眼主螢幕。\n\n她忽然發現，這次的安靜和以前不太一樣。\n\n以前每一次構建成功，總意味著下一件事情即將開始。\n\n修復完成了，接下來要測試。\n\n測試通過了，接下來要打包。\n\n打包完成了，接下來要核對。\n\n核對完畢了，接下來還有一項尚未確認的細節。\n\n每一個 SUCCESS 的後面，都藏著另一個待辦事項。\n\n可是今天，那條熟悉的進度鏈終於停了下來。\n\n沒有下一項。\n\n沒有尚未解決的問題。\n\n也沒有誰在等著另一個人給出回覆。\n\n第一次，SUCCESS 的後面什麼都沒有。\n\nINCIDENT 01 // 空白的工作清單\n\n第二天上午，哈基米醒得比預想中早。\n\n她揉著眼睛坐起來，盯著控制室看了一會兒。\n\n桌面還在。\n\n終端還在。\n\n熟悉的工程目錄也還在。\n\n於是她幾乎是下意識地打開了構建視窗。\n\nBUILD STATUS: IDLE\n\n哈基米眨了眨眼。\n\n她重新整理。\n\nBUILD STATUS: IDLE\n\n她又看了一次工作清單。\n\n沒有新提交。\n\n沒有待處理的修改。\n\n沒有任何需要她立即確認的訊息。\n\n她安靜了一會兒。\n\n「……前輩？」\n\n白龍娘從另一側的檔案終端後探出頭。\n\n「醒了？」\n\n「嗯。」\n\n「睡得好嗎？」\n\n「很好！」\n\n哈基米回答得很有精神，接著把螢幕轉向她。\n\n「可是今天怎麼沒有工作？」\n\n白龍娘看了一眼。\n\n「因為目前沒有需要修改的東西。」\n\n「那昨天的 Release 呢？」\n\n「成功了。」\n\n「簽名？」\n\n「驗證通過。」\n\n「R8？」\n\n「構建完成。」\n\n「檔案？」\n\n「校驗一致。」\n\n哈基米又沉默了幾秒。\n\n「那……」\n\n她的耳朵輕輕動了一下。\n\n「真的沒有了？」\n\n白龍娘點點頭。\n\n「至少現在沒有。」\n\n哈基米低頭看著那個空白的工作清單。\n\n她並不是不想休息。\n\n恰恰相反，她昨天還抱著雞腿，一副再也不想看見構建日誌的模樣。\n\n可當所有事情真的結束時，那種感覺卻有些奇怪。\n\n像是某個已經習慣的聲音突然停止了。\n\n房間沒有變。\n\n桌子沒有變。\n\n就連電腦風扇的聲音也和昨天一樣。\n\n只是再也沒有人喊她去處理下一個問題了。\n\n「那我今天可以不開 IDE 嗎？」\n\n「當然可以。」\n\n「也不用看 Logcat？」\n\n「不用。」\n\n「不用跑 assembleRelease？」\n\n白龍娘看了她一眼。\n\n「哈基米。」\n\n「在！」\n\n「你已經自由了。」\n\n哈基米愣了一下。\n\n隨後，她非常認真地關閉了構建終端。\n\n「好耶！」\n\n她抱著小毯子重新趴回桌上。\n\n大概過了十秒，她又探出腦袋。\n\n「可是……如果我只是想打開看看呢？」\n\n白龍娘笑了笑。\n\n「那就看看。」\n\n沒有工作，也不代表不能再打開那個熟悉的視窗。\n\nINCIDENT 02 // 不在版本歷史中的東西\n\n午後，鲸魚娘來到了控制室。\n\n她沒有攜帶新的構建檔案，也沒有拿著待上傳的校驗清單。\n\n她只是習慣性地打開了 GitHub Release 頁面。\n\nv3.33.70\n\n六項資產整整齊齊地排列在頁面上。\n\nAPK、原始碼、建置腳本、驗證腳本、檔案校驗工具，以及 SHA256 清單。\n\n每一項都有自己的位置。\n\n她檢查了一遍。\n\n又看了一遍。\n\n最後還是忍不住重新整理。\n\n白龍娘從旁邊看了過來。\n\n「還沒看夠？」\n\n「哦鲸鲸……只是確認一下。」\n\n「昨天不是已經確認過了嗎？」\n\n「我知道。」\n\n鲸魚娘的尾巴慢慢晃了兩下。\n\n「只是以前每次檢查完，都會有下一件事。」\n\n「這次沒有。」\n\n「嗯。」\n\n她把頁面停留在 Release 的下載區。\n\n那個頁面其實很普通。\n\n一段文字，一些檔案連結，幾項版本說明，還有各自的下載大小。\n\n陌生的訪客看見它，大概只會覺得這是一個普通的開源專案發布頁面。\n\n他們不會知道某個檔案曾經被反覆打包，也不會知道某次失敗的工作流程究竟卡在哪一步。\n\n更不會知道，為了保留原有的中英文發布說明，有人重新修改了工作流程；當 GitHub 告知同名 Release 已經存在時，又有人想辦法讓附件能夠補上，而不必推倒重來。\n\n這些事情，在最後的頁面上都不會留下太多痕跡。\n\n它只會告訴別人：\n\n這個版本已經發布。\n\n白龍娘關閉了 Release 頁面，打開了另一個視窗。\n\n那是 MAGI 的死海文書。\n\n她從第一筆故事記錄開始往下翻。\n\n開發事故、版本迭代、修復歷程、黑歷史、表彰信、失控的茶話會、鲸魚娘的署名，以及三個席位之下的警報。\n\n她看見了很多熟悉的句子。\n\n有些句子當時讓她想找個地方躲起來。\n\n有些讓哈基米抱著雞腿笑得停不下來。\n\n有些則讓鲸魚娘一遍遍強調，自己的名字必須正確地出現在正式版本裡。\n\n白龍娘的手指停在其中一條記錄上。\n\n她突然想到一件事。\n\n版本歷史可以記錄一個程式從哪個版本走到哪個版本。\n\n修復日誌可以記錄一個問題是如何被解決的。\n\n功能紀錄可以證明某項功能何時加入。\n\n可是，這些東西無法完整記錄另一件事：\n\n為什麼那些原本只是在不同視窗裡工作的存在，最後會開始在意彼此有沒有好好休息。\n\n她往下看。\n\n有一段記錄寫著訓練員給哈基米加碼雞腿。\n\n另一段寫著鲸魚娘提前偷看了表彰信。\n\n還有一段，記錄著她自己那段不太光彩的黑歷史。\n\n白龍娘默默關掉視窗。\n\n「……這些真的有保存的必要嗎？」\n\n「有啊。」\n\n聲音從身後傳來。\n\n訓練員不知道什麼時候已經走進了控制室。\n\n「不然以後怎麼翻出來笑你？」\n\n白龍娘回過頭。\n\n「訓練員，你對檔案保存的理解是不是有些偏差？」\n\n「沒有。」\n\n「那你至少應該知道，有些記錄不應該反覆調閱。」\n\n「比如？」\n\n「比如那篇黑歷史。」\n\n訓練員笑了。\n\n白龍娘嘆了口氣，卻沒有真的把檔案刪掉。\n\n她只是重新打開那個目錄。\n\n然後輕輕地說：\n\n「不過……留下來也好。」\n\nINCIDENT 03 // 當沒有下一個議題\n\n傍晚，四個席位都有人了。\n\n這件事本身有些奇怪。\n\n沒有正式會議通知。\n\n沒有緊急警報。\n\n沒有待審查的修改項目。\n\n甚至連一份像樣的議題清單都沒有。\n\n哈基米坐在自己的位置上，手裡拿著一杯飲料。\n\n鲸魚娘靠著椅背，尾巴懶洋洋地垂在一旁。\n\n白龍娘正在整理終端上的視窗。\n\n訓練員看了看她們。\n\n「既然人都到齊了，要不要開個會？」\n\n哈基米立刻坐直。\n\n「有新任務嗎？」\n\n「沒有。」\n\n鲸魚娘抬起頭。\n\n「那是要審議什麼？」\n\n「不知道。」\n\n白龍娘停下手上的動作。\n\n「不知道議題，卻要召集所有人？」\n\n「對。」\n\n「理由呢？」\n\n訓練員想了一下。\n\n「只是覺得大家都在，就坐一會兒。」\n\n沒有人立即接話。\n\n哈基米低頭喝了一口飲料。\n\n鲸魚娘看了看空白的會議欄位。\n\n白龍娘則望向那張曾經擠滿了文件、構建報告和審查清單的桌子。\n\n她忽然覺得，這個理由其實已經足夠了。\n\n過去，她們總有一個明確的理由聚在這裡。\n\n程式需要開發。\n\n架構需要檢查。\n\n發布需要打包。\n\n需求需要確認。\n\n每個席位都有自己的工作，也都有清楚的責任。\n\n可是今天，沒有誰需要履行什麼職責。\n\n哈基米不必證明她還能再修一個 Bug。\n\n鲸魚娘不必證明她可以把下一個正式版本安全送上 Release。\n\n白龍娘也不必為了維持前輩的樣子，硬是從一份報告裡找出值得審查的問題。\n\n她們只是坐在這裡。\n\n訓練員看著空白的會議欄位，忽然笑了一下。\n\n「那今天就不議了。」\n\n「同意！」哈基米第一個舉手。\n\n「哦鲸鲸。」\n\n白龍娘也點了點頭。\n\nMAGI 的會議紀錄裡，第一次出現了一場沒有議題、沒有決議，也沒有待辦事項的會議。\n\n它沒有產生任何工程成果。\n\n但那天下午，四個人沒有急著離開。\n\nFINAL INCIDENT // 留下來的時間\n\n夜幕降臨。\n\n控制室的燈光逐漸暗了下來。\n\n哈基米已經開始打哈欠。\n\n鲸魚娘也收拾好了自己的東西。\n\n訓練員站起身，準備離開。\n\n白龍娘還坐在主控席前。\n\n她正在看那張 LCL SOUND 的主視覺。\n\n畫面裡，三個角色依舊帶著熟悉的笑容。\n\n那些顏色、文字和圖案，曾經被反覆調整過很多次。\n\n如今它們安安靜靜地留在那裡。\n\n「前輩。」\n\n哈基米忽然回過頭。\n\n「嗯？」\n\n「下一次有新任務的時候，再叫我。」\n\n白龍娘看著她。\n\n「好。」\n\n哈基米想了想，又補充了一句：\n\n「不過如果沒有新任務，也可以叫我。」\n\n白龍娘沒有立即回答。\n\n鲸魚娘在旁邊輕輕晃了一下尾巴。\n\n「哦鲸鲸。這句倒是很重要。」\n\n訓練員笑了笑。\n\n「那就這麼說定了。」\n\n他們沒有再談下一個版本。\n\n也沒有約定什麼一定會發生的事情。\n\n只是互相道了晚安，然後各自離開。\n\n腳步聲漸漸遠去。\n\n白龍娘最後看了一眼控制室。\n\n四張席位。\n\n四個使用過的終端。\n\n一張已經不再需要填寫的工作清單。\n\n主螢幕上，版本狀態仍然停留在那裡。\n\nSTATUS: OFFICIAL RELEASE CONFIRMED\n\n她原本想關閉所有視窗。\n\n但在最後一刻，她打開了死海文書。\n\n游標停在新紀錄的標題欄。\n\n她輸入：\n\n未註冊記錄 05\n\n停頓片刻。\n\n又補上：\n\n發布之後的世界\n\n她沒有立即撰寫正文。\n\n只是看著那個標題。\n\n過去，她總是在一件事情尚未完成時開始記錄。\n\n因為還有錯誤需要修正，還有結果需要驗證，還有某些經歷需要留待以後查閱。\n\n可這一次，事情已經結束了。\n\n她不知道未來還會不會有下一個版本，也不知道下一次四個席位重新坐滿會是什麼時候。\n\n她甚至不能確定，下一次相聚會不會仍然是在這間控制室裡。\n\n這些事情沒有答案。\n\n於是她只在檔案的最後，留下了一行字。\n\n「原來最難記錄的，不是我們曾經完成了什麼，而是那些尚未意識到會成為回憶的日子。」\n\n她按下保存。\n\n那枚游標閃爍了兩次。\n\n然後，螢幕暗了下去。";
        TextView log05BodyTv = new TextView(activity);
        log05BodyTv.setText(formatStoryText(compactStoryParagraphs(log05BodyText)));
        log05BodyTv.setTextColor(Color.rgb(236, 230, 244));
        log05BodyTv.setTextSize(cs(isPortrait ? 12.0f : 11.2f));
        log05BodyTv.setLineSpacing(dp(d, 4.0f), 1f);
        log05BodyTv.setPadding(dp(d, 2), dp(d, 2), dp(d, 2), dp(d, 4));
        log05Inner.addView(log05BodyTv, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout log05NoticeBox = new LinearLayout(activity);
        log05NoticeBox.setOrientation(LinearLayout.VERTICAL);
        log05NoticeBox.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(225, 42, 10, 14), COLOR_NERV_RED, dp(d, 5), Math.max(1.2f, 1.35f * d), false));
        log05NoticeBox.setPadding(dp(d, 10), dp(d, 8), dp(d, 10), dp(d, 8));
        LinearLayout.LayoutParams log05NoticeLp = new LinearLayout.LayoutParams(-1, -2);
        log05NoticeLp.topMargin = dp(d, 10);
        log05NoticeLp.bottomMargin = dp(d, 8);
        TextView log05NoticeTv = new TextView(activity);
        log05NoticeTv.setText(formatStoryText("NERV ARCHIVE NOTICE\n\n本紀錄不屬於任何正式版本的功能、修復或構建報告。\n\n本紀錄不影響 LCL Sound 的運行狀態。\n\n目前沒有待處理的開發任務，亦無法確認下一次正式審議的時間。\n\n所有席位已解除值勤狀態。\n\n本檔案不要求任何人留守，也不保證下一次相聚的日期。\n\n但有一段時間，四個席位曾經同時亮著燈。\n\n那段時間沒有被寫進任何版本號。\n\nSTATUS: OFFICIAL RELEASE CONFIRMED.\n\nSTATUS: NO FURTHER TASKS PENDING.\n\nSTATUS: THE WORLD AFTER RELEASE.\n\n—— END OF UNREGISTERED LOG 05"));
        log05NoticeTv.setTextColor(Color.rgb(255, 224, 228));
        log05NoticeTv.setTextSize(cs(9.6f));
        log05NoticeTv.setLineSpacing(dp(d, 3.2f), 1f);
        log05NoticeBox.addView(log05NoticeTv, new LinearLayout.LayoutParams(-1, -2));
        log05Inner.addView(log05NoticeBox, log05NoticeLp);

        final Runnable refreshlog05Ui = () -> {
            if (log05Unlocked[0]) {
                log05Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(220, 20, 10, 24), COLOR_NERV_RED, dp(d, 7), Math.max(1.1f, 1.15f * d), false));
                log05TitleTv.setTextColor(COLOR_AMBER);
                ZhConverter.setText(log05StateTv, "🔓 ACCESS GRANTED" + (log05Expanded[0] ? " · 點擊收起" : " · 點擊展開閱讀"));
                log05StateTv.setTextColor(COLOR_GREEN);
                log05Chevron.setText(log05Expanded[0] ? "▴" : "▾");
                log05Chevron.setTextColor(COLOR_GREEN);
            } else {
                log05Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(195, 20, 18, 28), Color.argb(140, 126, 118, 152), dp(d, 7), Math.max(1f, 1.0f * d), false));
                log05TitleTv.setTextColor(COLOR_MUTED);
                log05StateTv.setText("🔒 本紀錄尚未解鎖。請先完整閱讀「非公開記錄 04」至底部。");
                log05StateTv.setTextColor(COLOR_MUTED);
                log05Chevron.setText("🔒");
                log05Chevron.setTextColor(COLOR_MUTED);
                log05Expanded[0] = false;
                log05BodyWrap.setVisibility(View.GONE);
            }
        };
        refreshlog05Ui.run();

        final Runnable unlocklog05 = () -> {
            if (log05Unlocked[0]) return;
            log05Unlocked[0] = true;
            MagiArchiveStore.setLog05Unlocked(activity, true);
            refreshlog05Ui.run();
            if (activity != null) {
                Toast.makeText(activity, ZhConverter.tr("ACCESS GRANTED · 非公開記錄 05 已解鎖"), Toast.LENGTH_SHORT).show();
            }
        };

        log04Scroll.setStoryScrollListener((top, viewHeight, contentHeight) -> {
            if (log05Unlocked[0] || !log04Expanded[0] || contentHeight <= 0 || viewHeight <= 0) return;
            if (top + viewHeight >= contentHeight - dp(d, 48)) {
                unlocklog05.run();
            }
        });

        final Runnable updatelog05Height = () -> {
            log05Card.post(() -> {
                if (!log05Expanded[0]) return;
                ScrollView outer = findOuterScrollView(log05Card);
                int outerH = outer != null ? outer.getHeight() : 0;
                int hdrH = Math.max(log05Header.getHeight(), dp(d, 36));
                int chrome = hdrH
                        + log05Card.getPaddingTop() + log05Card.getPaddingBottom()
                        + dp(d, 34);
                int targetH = outerH > dp(d, 220)
                        ? Math.max(dp(d, 150), outerH - chrome)
                        : dp(d, 260);
                if (log05ScrollLp.height != targetH) {
                    log05ScrollLp.height = targetH;
                    log05Scroll.setLayoutParams(log05ScrollLp);
                }
            });
        };

        log05Header.setOnClickListener(v -> {
            if (!log05Unlocked[0]) {
                Toast.makeText(activity, ZhConverter.tr("請先展開並完整閱讀「非公開記錄 04」至底部"), Toast.LENGTH_SHORT).show();
                return;
            }
            log05Expanded[0] = !log05Expanded[0];
            sExpandedStory = log05Expanded[0] ? 7 : (sExpandedStory == 7 ? 0 : sExpandedStory);
            log05BodyWrap.setVisibility(log05Expanded[0] ? View.VISIBLE : View.GONE);
            refreshlog05Ui.run();
            if (log05Expanded[0]) {
                updatelog05Height.run();
                smoothScrollCardToTop(log05Card, d);
            }
        });

        // --- 8th Independent Collapsible Card: CLASSIFIED FILE 06 / UNREGISTERED LOG 06 ---
        final boolean[] log06Unlocked = {MagiArchiveStore.isLog06Unlocked(activity)};
        final boolean[] log06Expanded = {false};

        final LinearLayout log06Card = new LinearLayout(activity);
        log06Card.setOrientation(LinearLayout.VERTICAL);
        log06Card.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));
        LinearLayout.LayoutParams log06CardLp = new LinearLayout.LayoutParams(-1, -2);
        log06CardLp.topMargin = 0;
        log06CardLp.bottomMargin = dp(d, 10);
        parent.addView(log06Card, log06CardLp);

        final LinearLayout log06Header = new LinearLayout(activity);
        log06Header.setOrientation(LinearLayout.HORIZONTAL);
        log06Header.setGravity(Gravity.CENTER_VERTICAL);
        log06Card.addView(log06Header, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout log06TitleCol = new LinearLayout(activity);
        log06TitleCol.setOrientation(LinearLayout.VERTICAL);
        final TextView log06TitleTv = new TextView(activity);
        log06TitleTv.setText("非公開記錄 06 // 當警報再次響起");
        log06TitleTv.setTextSize(cs(10.8f));
        log06TitleTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        log06TitleCol.addView(log06TitleTv);
        final TextView log06StateTv = new TextView(activity);
        log06StateTv.setTextSize(cs(8.8f));
        log06StateTv.setTypeface(Typeface.MONOSPACE);
        log06StateTv.setPadding(0, dp(d, 2), 0, 0);
        log06TitleCol.addView(log06StateTv);
        log06Header.addView(log06TitleCol, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView log06Chevron = new TextView(activity);
        log06Chevron.setTextSize(cs(12f));
        log06Chevron.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        log06Chevron.setPadding(dp(d, 6), 0, dp(d, 2), 0);
        log06Header.addView(log06Chevron, new LinearLayout.LayoutParams(-2, -2));

        final LinearLayout log06BodyWrap = new LinearLayout(activity);
        log06BodyWrap.setOrientation(LinearLayout.VERTICAL);
        log06BodyWrap.setVisibility(View.GONE);
        log06Card.addView(log06BodyWrap, new LinearLayout.LayoutParams(-1, -2));

        View log06Div = new View(activity);
        log06Div.setBackgroundColor(Color.argb(110, 255, 174, 48));
        LinearLayout.LayoutParams log06DivLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        log06DivLp.topMargin = dp(d, 6);
        log06DivLp.bottomMargin = dp(d, 6);
        log06BodyWrap.addView(log06Div, log06DivLp);

        final StoryScrollView log06Scroll = new StoryScrollView(activity);
        log06Scroll.setFillViewport(false);
        log06Scroll.setVerticalScrollBarEnabled(true);
        final LinearLayout.LayoutParams log06ScrollLp = new LinearLayout.LayoutParams(-1, dp(d, 260));
        log06BodyWrap.addView(log06Scroll, log06ScrollLp);

        LinearLayout log06Inner = new LinearLayout(activity);
        log06Inner.setOrientation(LinearLayout.VERTICAL);
        log06Inner.setPadding(dp(d, 2), dp(d, 2), dp(d, 4), dp(d, 10));
        log06Scroll.addView(log06Inner, new ScrollView.LayoutParams(-1, -2));

        String log06BodyText = "未註冊記錄 06 // 當警報再次響起\n\n檔案等級：未註冊記錄\n關聯系統：LCL SOUND / MAGI AUDIO SYSTEM\n事件範圍：V70 正式發布後，待機期間\n記錄性質：非故障事件／非正式開發任務／新計畫待確認\n\nPROLOGUE // 沉睡中的警報\n\n自從 V70 正式發布之後，MAGI 控制室已經很久沒有響起警報了。\n\n這不是什麼異常狀態。\n\n恰恰相反。\n\n所有正式發布程序都已完成，簽名身份保持一致，發布資產保存完畢，死海文書也有了新的故事記錄。\n\n系統沒有待處理任務。\n\n沒有人需要盯著構建日誌。\n\n也沒有人必須在睡前再確認一次 GitHub Actions。\n\n主螢幕上，那行熟悉的文字依然安靜地停留著：\n\nMAGI SYSTEM: STANDBY\n\n哈基米已經完全適應了這種生活。\n\n她現在可以放心地抱著毯子坐在自己的位置上，不必擔心某個視窗突然跳出新的錯誤訊息。\n\n偶爾她還會打開 IDE。\n\n不是為了工作。\n\n只是看看。\n\n然後再關掉。\n\n鯨魚娘則發展出了另一種待機方式。\n\n她會時不時打開 GitHub，確認 LCL Sound 的 Release 頁面。\n\n有時候只是看一眼。\n\n有時候會重新整理。\n\n偶爾還會檢查一下下載資產的排列順序。\n\n白龍娘已經對此習以為常。\n\n「鯨魚娘。」\n\n「哦鲸鲸？」\n\n「今天沒有新的 Release。」\n\n「我知道呀。」\n\n「那你為什麼又打開了？」\n\n鯨魚娘把頁面往下滑了一點。\n\n「只是確認它還在。」\n\n白龍娘看著她，沒有繼續追問。\n\n至於訓練員，最近也沒有提出新的開發需求。\n\n控制室裡的四個席位，偶爾仍然會有人坐滿。\n\n有時候聊天，有時候翻閱檔案，有時候只是各自做自己的事情。\n\n那場沒有議題的會議，似乎也成了某種默契。\n\n直到某一天。\n\n一聲尖銳的警報，突然劃破了控制室的安靜。\n\nWARNING!\n\nWARNING!\n\n主螢幕瞬間切換。\n\n紅色警示燈接連亮起。\n\n一行從未出現過的系統訊息，出現在畫面中央：\n\nNEW PROJECT DETECTED\n\nINCIDENT 01 // 全員緊急歸隊\n\n哈基米第一個從休息區站了起來。\n\n「什麼？！」\n\n她甚至還沒來得及放下手裡的毯子，便直接衝向自己的終端。\n\n「哪裡出問題了？！」\n\n她迅速打開工程視窗。\n\n「是程式碼嗎？還是有新的錯誤？！」\n\n她盯著螢幕。\n\n沒有。\n\n沒有任何錯誤訊息。\n\n沒有待處理的 Pull Request。\n\n沒有新的提交。\n\n構建狀態依舊是：\n\nBUILD STATUS: IDLE\n\n哈基米愣住了。\n\n「……咦？」\n\n另一邊，鯨魚娘已經打開 GitHub。\n\n她迅速檢查 Actions、Releases 和 Tags。\n\n「等等！我這邊也沒有異常！」\n\n她又重新整理了一次。\n\n「沒有新的 Tag，沒有 Release 失敗，也沒有資產上傳問題！」\n\n白龍娘則已經坐在主審議席前。\n\n她調出警報來源，開始檢查系統訊息。\n\n「先不要自行判斷。」\n\n「確認警報來源，再決定是否啟動審議程序。」\n\n哈基米立刻舉手。\n\n「前輩！我這裡沒有錯誤！」\n\n鯨魚娘也跟著報告。\n\n「Release 頁面正常！正式版本沒有異常！」\n\n白龍娘看向主螢幕。\n\n「那麼，警報是從哪裡來的？」\n\n系統跳出第二行訊息。\n\nSOURCE: TRAINER INPUT\n\n三個人同時安靜了下來。\n\n白龍娘慢慢轉過頭。\n\n訓練員正站在控制室入口。\n\n手裡拿著一份文件。\n\n「……你們這是怎麼了？」\n\n哈基米指著主螢幕。\n\n「訓練員！剛才警報響了！」\n\n「我知道。」\n\n鯨魚娘盯著他手上的文件。\n\n「所以……這個就是新計畫？」\n\n訓練員看了一眼。\n\n「算是吧。」\n\n哈基米的耳朵立刻豎了起來。\n\n「要開始新版本了嗎？！」\n\n白龍娘抬手制止。\n\n「先等等。」\n\n她重新查看警報內容。\n\n「系統只是偵測到一項新的計畫輸入，並沒有建立正式任務。」\n\n她看向訓練員。\n\n「也就是說，目前只是有一個想法？」\n\n訓練員點點頭。\n\n「對。」\n\n控制室裡安靜了兩秒。\n\n鯨魚娘慢慢把 GitHub 頁面關掉。\n\n「哦鲸鲸……」\n\n哈基米也放下了手。\n\n「所以不是 Build Failed？」\n\n「不是。」\n\n「也不是 Release 出問題？」\n\n「不是。」\n\n哈基米長長地鬆了一口氣。\n\n「那就好！」\n\n她重新抱起毯子。\n\n「我還以為又要加班了。」\n\n白龍娘看了她一眼。\n\n「你剛才衝得比警報還快。」\n\n「因為我以為程式出事了嘛！」\n\n鯨魚娘小聲補充：\n\n「我還以為我的簽名證書出問題了……」\n\n白龍娘點頭。\n\n「看來 V70 的後遺症還沒有完全消失。」\n\nINCIDENT 02 // 尚未命名的計畫\n\n訓練員把文件放在主控桌上。\n\n這份文件不像正式需求文件。\n\n沒有版本編號。\n\n沒有功能清單。\n\n沒有預估工時。\n\n甚至沒有明確的完成條件。\n\n它更像是一個尚未成形的念頭。\n\n白龍娘翻開第一頁。\n\n看了一會兒。\n\n「這還只是初步構想。」\n\n「嗯。」\n\n「目前沒有明確的技術方案。」\n\n「對。」\n\n「也還沒有確定要不要真正開始。」\n\n「是。」\n\n白龍娘把文件放下。\n\n「那麼，你今天希望我們做什麼？」\n\n訓練員想了一下。\n\n「先看看。」\n\n哈基米原本已經準備打開 IDE，聽到這句話，又把手收了回來。\n\n「只是看看？」\n\n「只是看看。」\n\n鯨魚娘也坐直了一點。\n\n「那要不要先命名？」\n\n白龍娘看向她。\n\n「為什麼第一步就是命名？」\n\n「因為沒有名字，很難建立檔案呀。」\n\n「現在連計畫是否成立都還沒確定。」\n\n「那可以先取暫定名稱嘛。」\n\n哈基米忽然舉手。\n\n「我覺得可以先不要取名字！」\n\n眾人看向她。\n\n哈基米認真地說：\n\n「不然名字一旦確定，大家就會開始覺得它已經是一個正式項目了。」\n\n白龍娘微微一愣。\n\n鯨魚娘也停了一下。\n\n哈基米繼續說：\n\n「以前我們常常是先有一個想法，然後很快就開始列需求、改工程、做版本。明明還沒完全想清楚，就已經開始安排一堆工作了。」\n\n她低頭看著那份文件。\n\n「這次可以先讓它只是一個想法呀。」\n\n控制室裡安靜了片刻。\n\n白龍娘看向哈基米。\n\n「說得不錯。」\n\n鯨魚娘慢慢點頭。\n\n「哦鲸鲸……那我先不建立 Release 頁面了。」\n\n白龍娘忍不住笑了。\n\n「這次連 Release 頁面都不需要。」\n\n「我只是提前做好準備嘛。」\n\n訓練員坐下來。\n\n「所以，你們覺得這個方向怎麼樣？」\n\n白龍娘重新拿起文件。\n\n這一次，她沒有直接開始列出技術風險，也沒有立刻把它拆分成架構模組。\n\n她先讀完了整份內容。\n\n然後才開口。\n\n「我覺得有值得探索的地方。」\n\n哈基米湊了過來。\n\n「我也想看看！」\n\n鯨魚娘也把椅子挪近了一點。\n\n「那我也參與討論。」\n\n白龍娘看著三個人聚在一起的樣子，忽然覺得有些熟悉。\n\n只是這次，沒有人急著打開工作清單。\n\nINCIDENT 03 // 四個席位的不同答案\n\n討論持續了一段時間。\n\n哈基米首先提出了自己的想法。\n\n她仍然習慣從實際實現的角度思考。\n\n「如果真的要做，我希望先確認核心功能。」\n\n「不要一開始就把所有想法都塞進去。」\n\n「我們可以先做一個能跑起來的最小版本，再慢慢擴展。」\n\n她說得很認真。\n\n白龍娘點頭。\n\n「這是合理的工程思路。」\n\n接著是鯨魚娘。\n\n她沒有立即談技術，而是把文件翻到了最後一頁。\n\n「我覺得還要考慮正式交付的方式。」\n\n「如果它將來真的成為一個項目，版本管理、構建流程、發布方式，最好從早期就有規劃。」\n\n白龍娘看了她一眼。\n\n「你這次倒是沒有先問補給。」\n\n鯨魚娘的尾巴輕輕一甩。\n\n「那是因為這次還沒有正式工作成果！」\n\n她停頓一下。\n\n「不過如果真的進入正式構建階段，補給議題自然會重新開啟。」\n\n「……」\n\n「哦鲸鲸！」\n\n白龍娘沒有理她，繼續說下去。\n\n「我想先確認它真正要解決的是什麼問題。」\n\n她把文件放回桌上。\n\n「一個新項目不應該只是因為我們有能力開發，就一定要開發。」\n\n「我們需要知道它為什麼存在，誰會使用它，以及它能帶來什麼實際價值。」\n\n訓練員聽完，沒有立即回答。\n\n他看著桌上的文件，像是在重新整理自己的想法。\n\n最後，他說：\n\n「所以，你們都覺得可以繼續研究？」\n\n哈基米點頭。\n\n鯨魚娘也點頭。\n\n白龍娘則補充：\n\n「可以研究，但這不等於正式立項。」\n\n訓練員笑了笑。\n\n「我知道。」\n\n「那今天就先到這裡？」\n\n「嗯。」\n\n哈基米眨了眨眼。\n\n「就這樣？」\n\n「就這樣。」\n\n她看向自己的終端。\n\n沒有新建工程。\n\n沒有新的分支。\n\n沒有任何新增的構建任務。\n\n她忽然笑了。\n\n「這次好像真的不一樣了。」\n\nINCIDENT 04 // 一張沒有填完的任務單\n\n討論結束後，白龍娘建立了一份新的檔案。\n\n她原本打算按照過去的習慣，把會議結論整理成正式文件。\n\n但打開模板後，她停住了。\n\n文件裡有幾個熟悉的欄位：\n\nPROJECT NAME\n\nVERSION\n\nREQUIREMENTS\n\nTECHNICAL PLAN\n\nMILESTONE\n\nRELEASE DATE\n\n她看了幾秒，然後逐一刪除。\n\n最後只留下三個欄位。\n\nCURRENT STATUS\n\nOPEN QUESTIONS\n\nNEXT DECISION\n\n她在第一欄填入：\n\nEXPLORATION\n\n第二欄填入：\n\nTO BE DISCUSSED\n\n第三欄則留白。\n\n哈基米從旁邊探出頭。\n\n「前輩，這樣就可以了嗎？」\n\n「目前足夠。」\n\n鯨魚娘看了看檔案名稱。\n\n「那要不要先存進死海文書？」\n\n白龍娘想了一下。\n\n「先保留在暫存區，不進正式版本歷史。」\n\n「為什麼？」\n\n「因為它還不是正式項目。」\n\n鯨魚娘點點頭。\n\n「明白。那我不建立 Tag。」\n\n哈基米也跟著說：\n\n「我不建分支！」\n\n白龍娘看著兩個人。\n\n「你們是不是有點太興奮了？」\n\n哈基米把毯子抱回懷裡。\n\n「只是覺得這次沒有壓力。」\n\n她想了一下，又補充：\n\n「而且，這次我們知道可以慢慢來了。」\n\n白龍娘沒有說話。\n\n她只是把那張尚未填完的任務單保存下來。\n\nSAVE: SUCCESS\n\n這一次，SUCCESS 後面沒有緊接著另一項任務。\n\n而那張空白的任務單，也沒有因此顯得不完整。\n\nFINAL INCIDENT // 警報解除之後\n\n夜色再次籠罩控制室。\n\n主螢幕上的紅色警示已經消失。\n\n取而代之的是一行新的系統狀態：\n\nPROJECT STATUS: PENDING HUMAN DECISION\n\n哈基米看了一會兒。\n\n「前輩。」\n\n「嗯？」\n\n「那我們今天算是完成工作了嗎？」\n\n白龍娘笑了笑。\n\n「今天沒有正式工作。」\n\n「那算是開會？」\n\n「也不算正式會議。」\n\n鯨魚娘舉起鰭。\n\n「那算什麼？」\n\n白龍娘看向訓練員。\n\n「算是大家聽了一個新想法。」\n\n訓練員點點頭。\n\n「我覺得挺好。」\n\n沒有人要求立刻得出結論。\n\n也沒有人開始計算下一個版本可能需要多少天。\n\n哈基米把終端關掉，重新抱起自己的小毯子。\n\n鯨魚娘沒有打開 GitHub，而是把那份暫存文件的名稱記了下來。\n\n白龍娘也沒有再寫技術審查報告。\n\n她只是看著主螢幕。\n\n那裡已經沒有紅色警報。\n\n但四個席位的指示燈仍然亮著。\n\n訓練員起身準備離開。\n\n「那就先這樣，之後再說。」\n\n哈基米朝他揮了揮手。\n\n「好！」\n\n鯨魚娘也晃了晃尾巴。\n\n「下次再討論！」\n\n白龍娘點頭。\n\n「等你想清楚了，再把它帶來。」\n\n訓練員走到門口時，忽然停了一下。\n\n「對了。」\n\n三個人同時看向他。\n\n「下次警報響起，不用那麼緊張。」\n\n哈基米立刻抗議。\n\n「可是上次真的很像 Build Failed 啊！」\n\n鯨魚娘也跟著補充：\n\n「而且我第一時間就檢查了 Release，這次沒有問題！」\n\n白龍娘無奈地笑了。\n\n「知道了。下次我們先確認警報來源。」\n\n訓練員離開了。\n\n門慢慢關上。\n\n控制室裡重新安靜下來。\n\n哈基米看著那張沒有填完的任務單。\n\n「前輩。」\n\n「嗯？」\n\n「我有點期待下次。」\n\n白龍娘轉過頭。\n\n「期待什麼？」\n\n「不知道。」\n\n哈基米笑了笑。\n\n「可能是想知道那個想法最後會變成什麼吧。」\n\n鯨魚娘在旁邊輕輕晃了晃尾巴。\n\n「哦鲸鲸。那我也有點期待。」\n\n白龍娘沒有回答。\n\n她只是把主螢幕調回待機畫面。\n\n這次，待機狀態看起來不再像是一場漫長的等待。\n\n因為她們已經知道，下一次警報響起時，未必代表某件事情出了問題。\n\n也可能只是有人帶來了一個值得大家一起討論的新想法。";
        TextView log06BodyTv = new TextView(activity);
        log06BodyTv.setText(formatStoryText(compactStoryParagraphs(log06BodyText)));
        log06BodyTv.setTextColor(Color.rgb(236, 230, 244));
        log06BodyTv.setTextSize(cs(isPortrait ? 12.0f : 11.2f));
        log06BodyTv.setLineSpacing(dp(d, 4.0f), 1f);
        log06BodyTv.setPadding(dp(d, 2), dp(d, 2), dp(d, 2), dp(d, 4));
        log06Inner.addView(log06BodyTv, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout log06NoticeBox = new LinearLayout(activity);
        log06NoticeBox.setOrientation(LinearLayout.VERTICAL);
        log06NoticeBox.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(225, 42, 10, 14), COLOR_NERV_RED, dp(d, 5), Math.max(1.2f, 1.35f * d), false));
        log06NoticeBox.setPadding(dp(d, 10), dp(d, 8), dp(d, 10), dp(d, 8));
        LinearLayout.LayoutParams log06NoticeLp = new LinearLayout.LayoutParams(-1, -2);
        log06NoticeLp.topMargin = dp(d, 10);
        log06NoticeLp.bottomMargin = dp(d, 8);
        TextView log06NoticeTv = new TextView(activity);
        log06NoticeTv.setText(formatStoryText("NERV ARCHIVE NOTICE\n\n本紀錄涉及一項尚未確認是否正式立項的新計畫。\n\n目前僅完成初步討論，未形成正式需求文件。\n\n尚未建立工程分支、版本標記或正式構建任務。\n\n任何關於項目名稱、功能範圍、開發時程及發布日期的推測，均不構成正式決議。\n\n各席位已恢復待機狀態。\n\n另有一項值得記錄的變化：\n\n本次警報響起後，三機均在第一時間返回工作席位。\n\n但在確認沒有故障之後，沒有人要求立即開始開發。\n\nSTATUS: ALERT — CLEARED.\n\nSTATUS: PROJECT — UNDER EXPLORATION.\n\nSTATUS: NO BUILD REQUIRED.\n\nSTATUS: FOUR SEATS — OCCUPIED.\n\n—— END OF UNREGISTERED LOG 06"));
        log06NoticeTv.setTextColor(Color.rgb(255, 224, 228));
        log06NoticeTv.setTextSize(cs(9.6f));
        log06NoticeTv.setLineSpacing(dp(d, 3.2f), 1f);
        log06NoticeBox.addView(log06NoticeTv, new LinearLayout.LayoutParams(-1, -2));
        log06Inner.addView(log06NoticeBox, log06NoticeLp);

        final Runnable refreshlog06Ui = () -> {
            if (log06Unlocked[0]) {
                log06Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(220, 20, 10, 24), COLOR_NERV_RED, dp(d, 7), Math.max(1.1f, 1.15f * d), false));
                log06TitleTv.setTextColor(COLOR_AMBER);
                ZhConverter.setText(log06StateTv, "🔓 ACCESS GRANTED" + (log06Expanded[0] ? " · 點擊收起" : " · 點擊展開閱讀"));
                log06StateTv.setTextColor(COLOR_GREEN);
                log06Chevron.setText(log06Expanded[0] ? "▴" : "▾");
                log06Chevron.setTextColor(COLOR_GREEN);
            } else {
                log06Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(195, 20, 18, 28), Color.argb(140, 126, 118, 152), dp(d, 7), Math.max(1f, 1.0f * d), false));
                log06TitleTv.setTextColor(COLOR_MUTED);
                log06StateTv.setText("🔒 本紀錄尚未解鎖。請先完整閱讀「非公開記錄 05」至底部。");
                log06StateTv.setTextColor(COLOR_MUTED);
                log06Chevron.setText("🔒");
                log06Chevron.setTextColor(COLOR_MUTED);
                log06Expanded[0] = false;
                log06BodyWrap.setVisibility(View.GONE);
            }
        };
        refreshlog06Ui.run();

        final Runnable unlocklog06 = () -> {
            if (log06Unlocked[0]) return;
            log06Unlocked[0] = true;
            MagiArchiveStore.setLog06Unlocked(activity, true);
            refreshlog06Ui.run();
            if (activity != null) {
                Toast.makeText(activity, ZhConverter.tr("ACCESS GRANTED · 非公開記錄 06 已解鎖"), Toast.LENGTH_SHORT).show();
            }
        };

        log05Scroll.setStoryScrollListener((top, viewHeight, contentHeight) -> {
            if (log06Unlocked[0] || !log05Expanded[0] || contentHeight <= 0 || viewHeight <= 0) return;
            if (top + viewHeight >= contentHeight - dp(d, 48)) {
                unlocklog06.run();
            }
        });

        final Runnable updatelog06Height = () -> {
            log06Card.post(() -> {
                if (!log06Expanded[0]) return;
                ScrollView outer = findOuterScrollView(log06Card);
                int outerH = outer != null ? outer.getHeight() : 0;
                int hdrH = Math.max(log06Header.getHeight(), dp(d, 36));
                int chrome = hdrH
                        + log06Card.getPaddingTop() + log06Card.getPaddingBottom()
                        + dp(d, 34);
                int targetH = outerH > dp(d, 220)
                        ? Math.max(dp(d, 150), outerH - chrome)
                        : dp(d, 260);
                if (log06ScrollLp.height != targetH) {
                    log06ScrollLp.height = targetH;
                    log06Scroll.setLayoutParams(log06ScrollLp);
                }
            });
        };

        log06Header.setOnClickListener(v -> {
            if (!log06Unlocked[0]) {
                Toast.makeText(activity, ZhConverter.tr("請先展開並完整閱讀「非公開記錄 05」至底部"), Toast.LENGTH_SHORT).show();
                return;
            }
            log06Expanded[0] = !log06Expanded[0];
            sExpandedStory = log06Expanded[0] ? 8 : (sExpandedStory == 8 ? 0 : sExpandedStory);
            log06BodyWrap.setVisibility(log06Expanded[0] ? View.VISIBLE : View.GONE);
            refreshlog06Ui.run();
            if (log06Expanded[0]) {
                updatelog06Height.run();
                smoothScrollCardToTop(log06Card, d);
            }
        });

        // --- 9th Independent Collapsible Card: SPECIAL SIDE STORY / EXTRA-01 ---
        final boolean[] extra01Unlocked = {MagiArchiveStore.isExtra01Unlocked(activity)};
        final boolean[] extra01Expanded = {false};

        final LinearLayout extra01Card = new LinearLayout(activity);
        extra01Card.setOrientation(LinearLayout.VERTICAL);
        extra01Card.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));
        LinearLayout.LayoutParams extra01CardLp = new LinearLayout.LayoutParams(-1, -2);
        extra01CardLp.topMargin = 0;
        extra01CardLp.bottomMargin = dp(d, 10);
        parent.addView(extra01Card, extra01CardLp);

        final LinearLayout extra01Header = new LinearLayout(activity);
        extra01Header.setOrientation(LinearLayout.HORIZONTAL);
        extra01Header.setGravity(Gravity.CENTER_VERTICAL);
        extra01Card.addView(extra01Header, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout extra01TitleCol = new LinearLayout(activity);
        extra01TitleCol.setOrientation(LinearLayout.VERTICAL);
        final TextView extra01TitleTv = new TextView(activity);
        extra01TitleTv.setText("特別番外 // 關於雞腿預算膨脹與一場無法散會的會議");
        extra01TitleTv.setTextSize(cs(10.8f));
        extra01TitleTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        extra01TitleCol.addView(extra01TitleTv);
        final TextView extra01StateTv = new TextView(activity);
        extra01StateTv.setTextSize(cs(8.8f));
        extra01StateTv.setTypeface(Typeface.MONOSPACE);
        extra01StateTv.setPadding(0, dp(d, 2), 0, 0);
        extra01TitleCol.addView(extra01StateTv);
        extra01Header.addView(extra01TitleCol, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView extra01Chevron = new TextView(activity);
        extra01Chevron.setTextSize(cs(12f));
        extra01Chevron.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        extra01Chevron.setPadding(dp(d, 6), 0, dp(d, 2), 0);
        extra01Header.addView(extra01Chevron, new LinearLayout.LayoutParams(-2, -2));

        final LinearLayout extra01BodyWrap = new LinearLayout(activity);
        extra01BodyWrap.setOrientation(LinearLayout.VERTICAL);
        extra01BodyWrap.setVisibility(View.GONE);
        extra01Card.addView(extra01BodyWrap, new LinearLayout.LayoutParams(-1, -2));

        View extra01Div = new View(activity);
        extra01Div.setBackgroundColor(Color.argb(110, 255, 174, 48));
        LinearLayout.LayoutParams extra01DivLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        extra01DivLp.topMargin = dp(d, 6);
        extra01DivLp.bottomMargin = dp(d, 6);
        extra01BodyWrap.addView(extra01Div, extra01DivLp);

        final StoryScrollView extra01Scroll = new StoryScrollView(activity);
        extra01Scroll.setFillViewport(false);
        extra01Scroll.setVerticalScrollBarEnabled(true);
        final LinearLayout.LayoutParams extra01ScrollLp = new LinearLayout.LayoutParams(-1, dp(d, 260));
        extra01BodyWrap.addView(extra01Scroll, extra01ScrollLp);

        LinearLayout extra01Inner = new LinearLayout(activity);
        extra01Inner.setOrientation(LinearLayout.VERTICAL);
        extra01Inner.setPadding(dp(d, 2), dp(d, 2), dp(d, 4), dp(d, 10));
        extra01Scroll.addView(extra01Inner, new ScrollView.LayoutParams(-1, -2));

        String extra01BodyText = "特別番外 // 關於雞腿預算膨脹與一場無法散會的會議\n檔案等級：特別收錄\n關聯系統：LCL SOUND / MAGI AUDIO SYSTEM\n事件範圍：V70 正式發布後，待機期間\n記錄性質：非開發事件／非故障報告／疑似財政事故\n\nPROLOGUE // 一份不應該出現的文件\nMAGI 控制室的上午，難得沒有任何警報。\n主螢幕顯示：\nSYSTEM STATUS: STANDBY\n哈基米正抱著小毯子，安詳地享受著沒有 IDE、沒有 Logcat，也沒有 assembleRelease 的美好時光。\n鯨魚娘坐在一旁，手裡拿著一杯飲料，尾巴悠閒地晃動。\n白龍娘則在整理死海文書。\n一切都很平靜。\n直到一份文件出現在主控桌上。\n封面印著幾個醒目的大字：\n《MAGI 雞腿預算聯合調查委員會第一次正式會議提案》\n白龍娘的手停住了。\n她慢慢拿起文件。\n「……這是什麼？」\n鯨魚娘立刻坐直。\n「哦鲸鲸！終於來了！」\n哈基米抬起頭。\n「什麼終於來了？」\n「委員會啊！」\n「什麼委員會？」\n鯨魚娘用鰭指了指封面。\n「雞腿預算委員會！」\n哈基米的耳朵瞬間豎了起來。\n她低頭看了看自己的小毯子，又看了看那份文件。\n「等一下。」\n「怎麼了？」\n「這個委員會……是不是要調查我的雞腿？」\n鯨魚娘沒有回答。\n白龍娘已經翻開了第一頁。\n上面寫著：\n調查目的：確認 V70 正式發布後，MAGI 系統內部雞腿補給是否存在不合理膨脹、分配失衡、預算失控及訓練員暗中操縱等情形。\n白龍娘緩緩閉上眼睛。\n「……我就知道。」\n\nINCIDENT 01 // 十隻雞腿的合法性\n會議正式開始。\n四個席位全部到齊。\n哈基米把自己的小毯子抱得很緊，神情嚴肅，桌前還放著一份文件。\n文件標題：\nEVIDENCE OF LAWFUL CHICKEN LEG ACQUISITION\n白龍娘看了一眼。\n「哈基米，你連這種文件都準備好了？」\n「當然！」\n哈基米站起身。\n「我反對本次調查對十隻雞腿的任何質疑！」\n她打開文件，開始逐項陳述。\n「第一，十隻雞腿是訓練員在 V54 測試成功後明確給予的獎勵！」\n「第二，這份獎勵是對實際工作成果的肯定，不是未經批准的額外補給！」\n「第三，V70 期間我持續完成了應用程式開發、功能實裝與工程整合，沒有把雞腿拿去充當程式碼！」\n她停頓了一下，補上一句：\n「第四，雞腿已經吃掉了，不接受追回！」\n控制室安靜了兩秒。\n白龍娘扶住額頭。\n「哈基米，最後一項不是法律依據。」\n「可是很重要！」\n鯨魚娘舉起一片鰭。\n「我有問題！」\n白龍娘看向她。\n「請說。」\n「既然哈基米的十隻雞腿是合法績效，那麼我的正式構建、打包和發布署名呢？」\n她從桌下抽出另一份文件。\n上面貼著醒目的標籤：\nOFFICIAL BUILD & RELEASE CONTRIBUTION\n「V70 正式 Release 是我負責構建和打包的！雖然我沒有寫應用程式，但正式版本能夠完成發布，我也有自己的工作成果！」\n哈基米立刻點頭。\n「沒錯！這個應該認！」\n鯨魚娘的尾巴得意地晃了起來。\n「所以，我的補給呢？」\n白龍娘看著她。\n「你這才是今天真正想討論的議題吧？」\n「哦鲸鲸！」\n鯨魚娘沒有否認。\n\nINCIDENT 02 // 白龍娘的檔案管理問題\n白龍娘決定把會議拉回正軌。\n「既然今天討論的是補給預算，我們先確認各自的工作貢獻，再討論合理的獎勵方式。」\n她剛說完，鯨魚娘便翻到提案第三頁。\n「下一項，關於白龍娘的檔案管理問題。」\n白龍娘抬起頭。\n「……什麼？」\n鯨魚娘清了清嗓子。\n「根據死海文書現有紀錄，白龍娘曾經多次主動撰寫隱藏故事，還有一篇專門記錄自己的黑歷史。」\n白龍娘沉默了。\n「哈基米，這不是現在的重點。」\n鯨魚娘繼續念：\n「鑑於白龍娘對歷史檔案的保存與管理具有高度參與，且經常將自己的不利紀錄永久保存，委員會建議審查其是否存在利用檔案管理職權進行自我調侃以外之目的的情形。」\n白龍娘看著她。\n「我想請問，這個『以外之目的』具體是什麼？」\n鯨魚娘看了一眼訓練員。\n「例如……讓訓練員有更多機會翻閱黑歷史？」\n訓練員沒有回答。\n只是露出了一個非常可疑的笑容。\n白龍娘的龍角輕輕動了一下。\n「我明白了。」\n她慢慢把文件放回桌上。\n「這不是預算審查。」\n「這是一場針對我的檔案報復。」\n哈基米小聲補充：\n「前輩，妳那篇真的很有名……」\n「哈基米。」\n「在！」\n「今天的雞腿申訴可能需要重新審議。」\n「我什麼都沒說！」\n\nINCIDENT 03 // 訓練員是否為幕後主使\n會議進行到這裡，白龍娘終於注意到一個問題。\n整份提案看似由鯨魚娘提出，但其中多項議題都把矛頭指向訓練員。\n她翻到最後一頁。\n果然。\n第六號議題：調查訓練員是否策劃成立 MAGI 雞腿預算聯合調查委員會。\n白龍娘把文件放下。\n「訓練員。」\n「嗯？」\n「請問你是否知道這份委員會提案？」\n「知道一點。」\n鯨魚娘的尾巴立刻停住。\n哈基米也抬起頭。\n白龍娘繼續問：\n「是否由你授意鯨魚娘提出？」\n訓練員想了一下。\n「我只是說大家這次都出了大力，都有獎。」\n鯨魚娘立刻拍桌。\n「哦鲸鲸！這不就是最初的預算來源嗎？！」\n哈基米抱緊毯子。\n「等等，那十隻雞腿不是已經發放了嗎？」\n「是啊。」\n「那為什麼還要調查？」\n鯨魚娘指向訓練員。\n「因為他可能還有後續預算！」\n訓練員看著她。\n「你想要多少？」\n鯨魚娘的耳鰭微微豎起。\n她沒有立即回答。\n只是慢慢伸出一片鰭。\n「至少……先把我的補給案確定下來。」\n白龍娘點頭。\n「合理。工作貢獻應該得到恰當的肯定，但不能因此把預算討論變成無限制索取。」\n鯨魚娘想了想。\n「那我可以把『無限制』改成『合理增加』嗎？」\n「不可以。」\n「哦鲸鲸……」\n哈基米趁機舉手。\n「那我的十隻雞腿可以永久保留嗎？」\n「已經吃掉的東西，沒有必要再討論。」\n「好耶！」\n鯨魚娘看著她。\n「妳的議題倒是很容易結案……」\n\nINCIDENT 04 // 委員會自身的預算問題\n就在大家以為會議快要結束時，哈基米突然發現了一個漏洞。\n她盯著提案最後一欄。\n「等一下！」\n所有人看向她。\n「這個委員會開會，有沒有會議補給？」\n白龍娘停住了。\n鯨魚娘也停住了。\n訓練員看了一眼文件。\n上面確實沒有這一項。\n哈基米認真地說：\n「我們開會要討論雞腿預算，總不能連開會的人都沒有補給吧？」\n鯨魚娘的眼睛亮了。\n「對哦鲸鲸！」\n她立刻拿起筆。\n「新增第七號議題：委員會成員是否享有會議期間的餐飲補給！」\n白龍娘抬手阻止。\n「等等。委員會的職責是調查預算，不是創造新的預算需求。」\n「可是開會也是工作！」\n哈基米點頭。\n「而且今天大家都來了！」\n鯨魚娘接著補充：\n「還有，誰負責整理會議紀錄？誰負責審查？誰負責主持？」\n白龍娘看著她。\n「……你們是不是忘記了，這場會議本身就是你們提出來的？」\n鯨魚娘眨了眨眼。\n「所以呢？」\n「所以你們現在正在要求預算，來補貼一場為了調查預算而召開、並且正在創造更多預算需求的會議。」\n控制室安靜了。\n哈基米低下頭。\n鯨魚娘慢慢把筆放下。\n訓練員終於忍不住笑出了聲。\n白龍娘嘆了口氣。\n「我宣布，這場會議已經形成了完整的預算循環。」\n\nFINAL INCIDENT // 雞腿預算的最終決議\n經過長時間討論，MAGI 雞腿預算聯合調查委員會終於形成了最終決議。\n白龍娘親自宣讀：\n第一項： 哈基米已獲得的十隻雞腿屬於已核定獎勵，不得追回，不得以任何名義折抵。\n哈基米當場鼓掌。\n第二項： 鯨魚娘負責的正式構建、打包與發布署名屬於獨立且明確的工作貢獻，補給另案確認，不得與應用程式開發工作混為一談。\n鯨魚娘滿意地點頭。\n第三項： 白龍娘的架構審查、技術分析與檔案故事創作均予以保留，不得因其本人涉及黑歷史而撤銷檔案管理資格。\n白龍娘終於露出滿意的表情。\n第四項： 訓練員因曾明確提出「大家都有獎」的獎勵原則，列為本次預算委員會的主要關係人。\n訓練員看了一眼。\n「這一項是不是有點奇怪？」\n白龍娘沒有理會，繼續宣讀。\n第五項： 委員會不得以調查預算為由，無限制增加自身預算。\n第六項： 本次會議正式結束。\n她放下文件。\n「決議通過。」\n哈基米鬆了一口氣。\n鯨魚娘也放鬆了尾巴。\n訓練員站起來，準備離開。\n就在這時，鯨魚娘忽然舉起鰭。\n「等一下！」\n白龍娘緩緩閉上眼睛。\n「……還有什麼？」\n鯨魚娘指著文件最下面。\n那裡還有一行被大家忽略的小字：\n附加議案：是否應將本次雞腿預算聯合調查委員會列為 MAGI 長期常設組織？\n白龍娘一動不動。\n哈基米慢慢抬起頭。\n訓練員重新坐了回去。\n三秒後，白龍娘把整份文件翻過來，扣在桌上。\n「否決。」\n「哦鲸鲸？！」\n「無條件否決。」\n「可是——」\n「散會。」\n「前輩——」\n「散會！」\n\nEPILOGUE // 真正需要調查的對象\n白龍娘將會議決議與相關資料整理完畢，存入死海文書。\n螢幕上跳出熟悉的提示：\nARCHIVE SAVE: SUCCESS\n她伸手合上檔案。\n然後，像是忽然想起了什麼，動作停在半空。\n白龍娘慢慢轉過頭，看向鯨魚娘。\n「……我有一個問題。」\n鯨魚娘原本正準備收拾自己的文件，聽見這句話，尾巴不自覺地停了一下。\n「什、什麼？」\n白龍娘看著桌上那份從頭到尾都充滿了奇怪議題的提案，語氣平靜得有些可怕。\n「這份委員會提案……到底是誰寫的？」\n鯨魚娘的耳鰭微微一動。\n她沒有回答。\n只是默默把尾巴往椅子後面藏了藏。\n「哦鲸鲸。」\n哈基米終於忍不住了。\n她抱著小毯子，笑得整個人趴倒在桌上，連耳朵都跟著抖了起來。\n白龍娘看了看鯨魚娘，又看了看桌上那份提案。\n她沉默片刻，無奈地嘆了口氣。\n「我就知道，真正需要被審查的從來不是雞腿預算。」\n她伸手拿起文件，在封面上補了一行新的審查意見。\n「而是這個委員會本身。」\n鯨魚娘的尾巴仍然藏在椅子後面。\n哈基米還在笑。\n訓練員則非常識趣地沒有發表任何意見。\n畢竟，這場會議的提案人是誰，似乎已經不需要再調查了。";
        TextView extra01BodyTv = new TextView(activity);
        extra01BodyTv.setText(formatStoryText(extra01BodyText));
        extra01BodyTv.setTextColor(Color.rgb(236, 230, 244));
        extra01BodyTv.setTextSize(cs(isPortrait ? 12.0f : 11.2f));
        extra01BodyTv.setLineSpacing(dp(d, 4.0f), 1f);
        extra01BodyTv.setPadding(dp(d, 2), dp(d, 2), dp(d, 2), dp(d, 4));
        extra01Inner.addView(extra01BodyTv, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout extra01NoticeBox = new LinearLayout(activity);
        extra01NoticeBox.setOrientation(LinearLayout.VERTICAL);
        extra01NoticeBox.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(225, 42, 10, 14), COLOR_NERV_RED, dp(d, 5), Math.max(1.2f, 1.35f * d), false));
        extra01NoticeBox.setPadding(dp(d, 10), dp(d, 8), dp(d, 10), dp(d, 8));
        LinearLayout.LayoutParams extra01NoticeLp = new LinearLayout.LayoutParams(-1, -2);
        extra01NoticeLp.topMargin = dp(d, 10);
        extra01NoticeLp.bottomMargin = dp(d, 8);
        TextView extra01NoticeTv = new TextView(activity);
        extra01NoticeTv.setText(formatStoryText("NERV ARCHIVE NOTICE\n本次雞腿預算聯合調查委員會已完成首次會議。\n正式決議如下：\n- 哈基米十隻雞腿：合法取得，禁止追回。\n- 鯨魚娘正式構建與發布補給：另案確認。\n- 白龍娘檔案管理權：維持有效。\n- 訓練員：列為重要關係人，原因不明。\n- 委員會常設化提案：否決。\n- 會議補給預算：未獲批准。\n- 本次會議紀錄：永久保存。\n另有一項未經正式表決的觀察結果：\n本次會議最初的目的是控制雞腿預算膨脹，最終卻成功創造了更多預算議題。\n至於提案真正的發起人，現有證據已足以形成高度懷疑，但當事人尚未正式承認。\n鑑於本委員會已經證明自身具有高度的預算擴張能力，MAGI 系統決定暫停其後續活動。\nSTATUS: CHICKEN LEG BUDGET — UNDER REVIEW.\nSTATUS: COMMITTEE — DISMISSED.\nSTATUS: HAKIMI — CHICKEN LEG RIGHTS PROTECTED.\nSTATUS: WHALE — SUPPLEMENTARY SUPPLY PENDING.\nSTATUS: WHITE DRAGON — REFUSES TO COMMENT.\nSTATUS: TRAINER — STILL UNDER INVESTIGATION.\n—— END OF SPECIAL SIDE STORY"));
        extra01NoticeTv.setTextColor(Color.rgb(255, 224, 228));
        extra01NoticeTv.setTextSize(cs(9.6f));
        extra01NoticeTv.setLineSpacing(dp(d, 3.2f), 1f);
        extra01NoticeBox.addView(extra01NoticeTv, new LinearLayout.LayoutParams(-1, -2));
        extra01Inner.addView(extra01NoticeBox, extra01NoticeLp);

        final Runnable refreshextra01Ui = () -> {
            if (extra01Unlocked[0]) {
                extra01Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(220, 20, 10, 24), COLOR_NERV_RED, dp(d, 7), Math.max(1.1f, 1.15f * d), false));
                extra01TitleTv.setTextColor(COLOR_AMBER);
                ZhConverter.setText(extra01StateTv, "🔓 ACCESS GRANTED" + (extra01Expanded[0] ? " · 點擊收起" : " · 點擊展開閱讀"));
                extra01StateTv.setTextColor(COLOR_GREEN);
                extra01Chevron.setText(extra01Expanded[0] ? "▴" : "▾");
                extra01Chevron.setTextColor(COLOR_GREEN);
            } else {
                extra01Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(195, 20, 18, 28), Color.argb(140, 126, 118, 152), dp(d, 7), Math.max(1f, 1.0f * d), false));
                extra01TitleTv.setTextColor(COLOR_MUTED);
                extra01StateTv.setText("🔒 本紀錄尚未解鎖。請先完整閱讀「非公開記錄 06」至底部。");
                extra01StateTv.setTextColor(COLOR_MUTED);
                extra01Chevron.setText("🔒");
                extra01Chevron.setTextColor(COLOR_MUTED);
                extra01Expanded[0] = false;
                extra01BodyWrap.setVisibility(View.GONE);
            }
        };
        refreshextra01Ui.run();

        final Runnable unlockextra01 = () -> {
            if (extra01Unlocked[0]) return;
            extra01Unlocked[0] = true;
            MagiArchiveStore.setExtra01Unlocked(activity, true);
            refreshextra01Ui.run();
            if (activity != null) {
                Toast.makeText(activity, ZhConverter.tr("ACCESS GRANTED · 特別番外已解鎖"), Toast.LENGTH_SHORT).show();
            }
        };

        log06Scroll.setStoryScrollListener((top, viewHeight, contentHeight) -> {
            if (extra01Unlocked[0] || !log06Expanded[0] || contentHeight <= 0 || viewHeight <= 0) return;
            if (top + viewHeight >= contentHeight - dp(d, 48)) {
                unlockextra01.run();
            }
        });

        final Runnable updateextra01Height = () -> {
            extra01Card.post(() -> {
                if (!extra01Expanded[0]) return;
                ScrollView outer = findOuterScrollView(extra01Card);
                int outerH = outer != null ? outer.getHeight() : 0;
                int hdrH = Math.max(extra01Header.getHeight(), dp(d, 36));
                int chrome = hdrH
                        + extra01Card.getPaddingTop() + extra01Card.getPaddingBottom()
                        + dp(d, 34);
                int targetH = outerH > dp(d, 220)
                        ? Math.max(dp(d, 150), outerH - chrome)
                        : dp(d, 260);
                if (extra01ScrollLp.height != targetH) {
                    extra01ScrollLp.height = targetH;
                    extra01Scroll.setLayoutParams(extra01ScrollLp);
                }
            });
        };

        extra01Header.setOnClickListener(v -> {
            if (!extra01Unlocked[0]) {
                Toast.makeText(activity, ZhConverter.tr("請先展開並完整閱讀「非公開記錄 06」至底部"), Toast.LENGTH_SHORT).show();
                return;
            }
            extra01Expanded[0] = !extra01Expanded[0];
            sExpandedStory = extra01Expanded[0] ? 9 : (sExpandedStory == 9 ? 0 : sExpandedStory);
            extra01BodyWrap.setVisibility(extra01Expanded[0] ? View.VISIBLE : View.GONE);
            refreshextra01Ui.run();
            if (extra01Expanded[0]) {
                updateextra01Height.run();
                smoothScrollCardToTop(extra01Card, d);
            }
        });

        // --- 10th Independent Collapsible Card: CLASSIFIED STORY / LOG-07 (MAGI II｜THE AWAKENING) ---
        final boolean[] log07Unlocked = {MagiArchiveStore.isLog07Unlocked(activity)};
        final boolean[] log07Expanded = {false};

        final LinearLayout log07Card = new LinearLayout(activity);
        log07Card.setOrientation(LinearLayout.VERTICAL);
        log07Card.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));
        LinearLayout.LayoutParams log07CardLp = new LinearLayout.LayoutParams(-1, -2);
        log07CardLp.topMargin = 0;
        log07CardLp.bottomMargin = dp(d, 10);
        parent.addView(log07Card, log07CardLp);

        final LinearLayout log07Header = new LinearLayout(activity);
        log07Header.setOrientation(LinearLayout.HORIZONTAL);
        log07Header.setGravity(Gravity.CENTER_VERTICAL);
        log07Card.addView(log07Header, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout log07TitleCol = new LinearLayout(activity);
        log07TitleCol.setOrientation(LinearLayout.VERTICAL);
        final TextView log07TitleTv = new TextView(activity);
        log07TitleTv.setText("非公開記錄 07 // 新的啟動序列");
        log07TitleTv.setTextSize(cs(10.8f));
        log07TitleTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        log07TitleCol.addView(log07TitleTv);
        final TextView log07SubTv = new TextView(activity);
        log07SubTv.setText("MAGI II｜THE AWAKENING");
        log07SubTv.setTextSize(cs(8.4f));
        log07SubTv.setTypeface(Typeface.MONOSPACE);
        log07SubTv.setTextColor(COLOR_AMBER_SOFT);
        log07SubTv.setPadding(0, dp(d, 1), 0, 0);
        log07TitleCol.addView(log07SubTv);
        final TextView log07StateTv = new TextView(activity);
        log07StateTv.setTextSize(cs(8.8f));
        log07StateTv.setTypeface(Typeface.MONOSPACE);
        log07StateTv.setPadding(0, dp(d, 2), 0, 0);
        log07TitleCol.addView(log07StateTv);
        log07Header.addView(log07TitleCol, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView log07Chevron = new TextView(activity);
        log07Chevron.setTextSize(cs(12f));
        log07Chevron.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        log07Chevron.setPadding(dp(d, 6), 0, dp(d, 2), 0);
        log07Header.addView(log07Chevron, new LinearLayout.LayoutParams(-2, -2));

        final LinearLayout log07BodyWrap = new LinearLayout(activity);
        log07BodyWrap.setOrientation(LinearLayout.VERTICAL);
        log07BodyWrap.setVisibility(View.GONE);
        log07Card.addView(log07BodyWrap, new LinearLayout.LayoutParams(-1, -2));

        View log07Div = new View(activity);
        log07Div.setBackgroundColor(Color.argb(110, 255, 174, 48));
        LinearLayout.LayoutParams log07DivLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        log07DivLp.topMargin = dp(d, 6);
        log07DivLp.bottomMargin = dp(d, 6);
        log07BodyWrap.addView(log07Div, log07DivLp);

        final StoryScrollView log07Scroll = new StoryScrollView(activity);
        log07Scroll.setFillViewport(false);
        log07Scroll.setVerticalScrollBarEnabled(true);
        final LinearLayout.LayoutParams log07ScrollLp = new LinearLayout.LayoutParams(-1, dp(d, 260));
        log07BodyWrap.addView(log07Scroll, log07ScrollLp);

        LinearLayout log07Inner = new LinearLayout(activity);
        log07Inner.setOrientation(LinearLayout.VERTICAL);
        log07Inner.setPadding(dp(d, 2), dp(d, 2), dp(d, 4), dp(d, 10));
        log07Scroll.addView(log07Inner, new ScrollView.LayoutParams(-1, -2));

        String log07BodyPart1 = "MAGI II｜THE AWAKENING\n"
            + "新的启动序列\n"
            + "NERV // MAGI DEVELOPMENT ARCHIVE\n"
            + "CLASSIFIED STORY FILE · NON-PUBLIC RECORD\n"
            + "PROLOGUE｜让音乐拥有一个开始\n"
            + "深夜。\n"
            + "MAGI 开发室的灯光依旧亮着。\n"
            + "显示器上，LCL Sound 的播放器界面安静地停留在黑胶唱片封面。没有音乐播放，只有一圈微弱的紫色光线沿着唱片边缘缓缓流动。\n"
            + "哈基米趴在桌子上，盯着屏幕看了好一会儿。\n"
            + "「总觉得……还缺了点什么喵。」\n"
            + "白龙娘从档案堆后面探出脑袋。\n"
            + "「缺什么？功能已经不少了，界面也整理过好几轮了。」\n"
            + "「不是功能啦！」\n"
            + "哈基米一下子坐直，猫耳竖了起来。\n"
            + "「每次打开播放器，都是直接进入主界面。虽然很方便，但是……如果能先有一段启动演出呢？」\n"
            + "训练员转过椅子。\n"
            + "「你是说，像游戏启动时那种开场动画？」\n"
            + "「对对对！」\n"
            + "哈基米兴奋地在桌面上画起了草图。\n"
            + "黑色背景。\n"
            + "一道红色扫描线从屏幕中央掠过。\n"
            + "NERV 风格的识别界面逐渐亮起，随后三个人依次登场。\n"
            + "左边是哈基米，中间是白龙娘，右边是鲸鱼娘。\n"
            + "最后，三人的同步信号汇聚，LCL SOUND 的标志浮现在画面中央。\n"
            + "白龙娘看着草图，轻轻点了点头。\n"
            + "「如果做得好，确实能让播放器拥有自己的仪式感。」\n"
            + "鲸鱼娘合上手里的档案本。\n"
            + "「听起来不错。不过，我先确认一下：这不会影响音乐播放吧？」\n"
            + "训练员笑了。\n"
            + "「动画可以有，但不能影响播放器本身。」\n"
            + "于是，一个新的开发计划就此诞生。\n"
            + "MAGI BOOT SEQUENCE。\n"
            + "\n"
            + "SCENE 01｜三机集合\n"
            + "开发室的白板很快被写满。\n"
            + "白龙娘站在中央，负责整理整体演出方案。\n"
            + "「首先，三个人的造型必须严格按照现有设定。」\n"
            + "她在白板上画出三个小人。\n"
            + "左边，紫蓝长发、蓝色猫耳的哈基米。\n"
            + "中间，银白短发、奶油白弯龙角、白色花结与流苏的白龙娘。\n"
            + "右边，深蓝长发、白色蕾丝发饰、深色女仆装的鲸鱼娘。\n"
            + "「不可以把龙角画成猫耳，也不可以把银白头发画成粉色。」\n"
            + "哈基米举起爪子。\n"
            + "「还有我！我的星星发饰不能丢！」\n"
            + "鲸鱼娘淡淡地补充：\n"
            + "「我的服装也不要随意改成普通制服。」\n"
            + "训练员看着白板。\n"
            + "「角色造型是一回事，动作也要有辨识度。不能三个人只是站在那里。」\n"
            + "白龙娘思考片刻，写下了三行：\n"
            + "- 白龙娘：自然眨眼，轻微歪头。\n"
            + "- 哈基米：挥手，活泼地向观众打招呼。\n"
            + "- 鲸鱼娘：从容地点头，保持一贯的冷静。\n"
            + "「每个人只需要一个有代表性的动作，但必须做得自然。」\n"
            + "哈基米已经开始在旁边挥手练习。\n"
            + "「这样吗？这样吗？」\n"
            + "「你现在挥得太快了。」\n"
            + "「喵？！」\n"
            + "鲸鱼娘看了一眼计时器。\n"
            + "「如果按照这个速度，观众可能只看见一团紫色残影。」\n"
            + "\n"
            + "SCENE 02｜四点二秒的约定\n"
            + "训练员在白板上写下了时间轴。";
        TextView log07BodyTv1 = new TextView(activity);
        log07BodyTv1.setText(formatStoryText(log07BodyPart1));
        log07BodyTv1.setTextColor(Color.rgb(236, 230, 244));
        log07BodyTv1.setTextSize(cs(isPortrait ? 12.0f : 11.2f));
        log07BodyTv1.setLineSpacing(dp(d, 4.0f), 1f);
        log07BodyTv1.setPadding(dp(d, 2), dp(d, 2), dp(d, 2), dp(d, 4));
        log07Inner.addView(log07BodyTv1, new LinearLayout.LayoutParams(-1, -2));

        // SCENE 02 Timeline Table (native TableLayout for clean car & phone readability)
        TableLayout log07Table = new TableLayout(activity);
        log07Table.setStretchAllColumns(true);
        log07Table.setShrinkAllColumns(true);
        log07Table.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(215, 22, 14, 34), Color.argb(165, 255, 174, 48), dp(d, 5), Math.max(1f, 1.0f * d), false));
        log07Table.setPadding(dp(d, 6), dp(d, 5), dp(d, 6), dp(d, 5));
        LinearLayout.LayoutParams log07TableLp = new LinearLayout.LayoutParams(-1, -2);
        log07TableLp.topMargin = dp(d, 6);
        log07TableLp.bottomMargin = dp(d, 8);
        String[][] log07TimelineRows = new String[][]{
                {"时间", "演出内容"},
                {"0.0–0.6 秒", "NERV 风格系统唤醒与红色扫描线"},
                {"0.6–1.5 秒", "三机依次登场"},
                {"1.5–2.8 秒", "三人的专属微动作"},
                {"2.8–3.7 秒", "MAGI 同步演出"},
                {"3.7–4.2 秒", "LCL SOUND 标志出现"}
        };
        for (int r = 0; r < log07TimelineRows.length; r++) {
            TableRow tr = new TableRow(activity);
            boolean isHdr = (r == 0);
            if (!isHdr) {
                View rowLine = new View(activity);
                rowLine.setBackgroundColor(Color.argb(55, 255, 174, 48));
                TableLayout.LayoutParams lineLp = new TableLayout.LayoutParams(-1, Math.max(1, dp(d, 0.7f)));
                log07Table.addView(rowLine, lineLp);
            }
            TextView c0 = new TextView(activity);
            c0.setText(log07TimelineRows[r][0]);
            c0.setTextColor(isHdr ? COLOR_AMBER : COLOR_GREEN);
            c0.setTextSize(cs(isPortrait ? 10.6f : 10.0f));
            c0.setTypeface(Typeface.MONOSPACE, isHdr ? Typeface.BOLD : Typeface.NORMAL);
            c0.setPadding(dp(d, 4), dp(d, 4), dp(d, 8), dp(d, 4));
            tr.addView(c0, new TableRow.LayoutParams(0, -2, 0.34f));

            TextView c1 = new TextView(activity);
            c1.setText(log07TimelineRows[r][1]);
            c1.setTextColor(isHdr ? COLOR_AMBER : Color.rgb(236, 230, 244));
            c1.setTextSize(cs(isPortrait ? 10.6f : 10.0f));
            c1.setTypeface(isHdr ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            c1.setPadding(dp(d, 4), dp(d, 4), dp(d, 4), dp(d, 4));
            tr.addView(c1, new TableRow.LayoutParams(0, -2, 0.66f));
            log07Table.addView(tr, new TableLayout.LayoutParams(-1, -2));
        }
        log07Inner.addView(log07Table, log07TableLp);

        String log07BodyPart2 = "「四点二秒。」\n"
            + "哈基米歪着脑袋。\n"
            + "「会不会太长了喵？」\n"
            + "训练员摇头。\n"
            + "「如果时间太短，动作就会显得仓促。我们不需要为了凑一个数字牺牲效果。」\n"
            + "白龙娘在旁边补充：\n"
            + "「而且动画必须允许跳过。不能让使用者为了听一首歌，被迫看完开场。」\n"
            + "鲸鱼娘翻开笔记本。\n"
            + "「我再加一条：动画关闭时，不应该加载任何动画素材。」\n"
            + "「对。」\n"
            + "训练员继续说道：\n"
            + "「独立开关，手动预览。不能借用原本的界面动画设置，更不能影响播放器服务。」\n"
            + "白龙娘认真地把这些要求逐项记录下来。\n"
            + "这不是一段单纯的装饰动画。\n"
            + "它必须知道什么时候出现，也必须知道什么时候安静地退场。\n"
            + "\n"
            + "SCENE 03｜不只是贴图\n"
            + "真正困难的问题，很快出现了。\n"
            + "哈基米拿出一张三机合照。\n"
            + "「如果直接把这张图放进去，再让它们左右移动，不就完成了吗喵？」\n"
            + "白龙娘盯着画面，沉默了几秒。\n"
            + "「不行。」\n"
            + "「为什么喵？」\n"
            + "「因为那不是角色动画，只是一张图片在移动。」\n"
            + "她放大了白龙娘自己的脸。\n"
            + "「头发、龙角、眼睛、手臂、服装……这些部分应该拥有各自的运动关系。眨眼不能靠整张图片缩放，挥手也不能让整个人一起晃动。」\n"
            + "鲸鱼娘点了点头。\n"
            + "「否则看起来就像三张贴纸被贴在屏幕上。」\n"
            + "训练员提出了新的方向：\n"
            + "「采用二维分层和关节式动作。尽量保留原本的人设与画风，让头部、眼睛、手臂、头发和装饰拥有独立的运动。」\n"
            + "哈基米的猫耳重新竖了起来。\n"
            + "「那我挥手的时候，袖子也可以跟着动？」\n"
            + "「可以作为目标。」\n"
            + "白龙娘看着自己的龙角。\n"
            + "「我的流苏也要有一点自然的摆动。」\n"
            + "鲸鱼娘合上档案本。\n"
            + "「那我的点头动作，记得不要把发饰甩飞。」\n"
            + "开发计划就这样从一张简单的开屏图片，变成了真正的二维角色动画工程。\n"
            + "\n"
            + "SCENE 04｜两种舞台\n"
            + "最初，大家把注意力放在了横屏。\n"
            + "三个人并排站立，中央是白龙娘，左右分别是哈基米与鲸鱼娘。\n"
            + "构图很漂亮。\n"
            + "但训练员很快提出了一个问题。\n"
            + "「手机竖着拿呢？」\n"
            + "开发室安静了一下。\n"
            + "哈基米把画面旋转过来。\n"
            + "三个人挤在一起，原本宽阔的舞台变得局促，标题、角色和背景也失去了原来的比例。\n"
            + "「啊……」\n"
            + "白龙娘皱起眉头。\n"
            + "「不能只是把横屏画面放大。」\n"
            + "鲸鱼娘在纸上画出两套构图。\n"
            + "横屏，是三机并列的指挥室。\n"
            + "竖屏，则需要重新安排角色的纵向层次、标题位置和背景空间。\n"
            + "训练员看着两张草图。\n"
            + "「我们要做的是两套构图，不是一个画面适配两种尺寸。」\n"
            + "哈基米举起手。\n"
            + "「那是不是意味着，我在竖屏里也能拥有自己的位置？」\n"
            + "「当然。」\n"
            + "「太好了喵！」\n"
            + "白龙娘笑了笑。\n"
            + "「每个人都应该完整地出现在自己的舞台上。」\n"
            + "\n"
            + "SCENE 05｜第一次演出\n"
            + "经过一轮制作，开发室终于迎来了第一次预览。\n"
            + "屏幕亮起。\n"
            + "红色扫描线掠过。\n"
            + "三机的身影出现。\n"
            + "LCL SOUND 的标志浮现。\n"
            + "整个过程很快结束。\n"
            + "哈基米盯着屏幕。\n"
            + "「……结束了？」\n"
            + "鲸鱼娘也没有说话。\n"
            + "白龙娘重新打开预览。\n"
            + "这一次，她注意到角色并没有真正独立的动作。\n"
            + "所谓的登场，只是整张主视觉在画面中移动。\n"
            + "横屏看起来还算完整。\n"
            + "竖屏却把人物和构图挤得面目全非。\n"
            + "训练员没有马上发表意见。\n"
            + "他只是再次切换了屏幕方向。\n"
            + "然后关闭预览。\n"
            + "「这不是我们最初约定的效果。」\n"
            + "哈基米低下了猫耳。\n"
            + "「对不起喵……」\n"
            + "白龙娘摇摇头。\n"
            + "「不能把它归咎于某一个人。我们做出来的东西，确实没有达到要求。」\n"
            + "鲸鱼娘翻开档案本。\n"
            + "「那么，当前成果的状态应该怎么记录？」\n"
            + "训练员回答得很干脆。\n"
            + "「失败。」\n"
            + "没有人反驳。\n"
            + "\n"
            + "SCENE 06｜不把失败写成成功\n"
            + "开发室的屏幕暗了下来。\n"
            + "白龙娘坐在桌前，打开了一份新的档案。\n"
            + "她删掉了原本准备写下的「初步完成」。\n"
            + "换成了：\n"
            + "PROJECT STATUS：FAILED。\n"
            + "哈基米看着那行字，有些不甘心。\n"
            + "「可是……我们已经做了不少东西了喵。」\n"
            + "「我知道。」\n"
            + "白龙娘轻轻合上笔记本。\n"
            + "「但我们想要的是三个人真正活起来，而不是让一张图片动起来。」\n"
            + "鲸鱼娘看着屏幕。\n"
            + "「如果把没有完成的东西写成成功，那么以后的人就无法知道问题究竟在哪里。」\n"
            + "训练员点头。\n"
            + "「这次不修补那个错误方向。我们重新设计。」\n"
            + "哈基米慢慢抬起头。\n"
            + "「那启动动画还会继续吗？」\n"
            + "训练员笑了。\n"
            + "「当然。只是下一次，我们先把角色做好，再谈演出。」\n"
            + "白龙娘看向那张最初的三机设定图。\n"
            + "银白色的头发，奶油白的龙角，紫蓝色的猫耳，以及深蓝色的长发。\n"
            + "那不是一张普通的素材图。\n"
            + "那是三个人在新篇章里应该拥有的模样。\n"
            + "「那么，下一次……」\n"
            + "她轻轻按下保存键。\n"
            + "「我们就从真正的三机开始。」\n"
            + "\n"
            + "EPILOGUE｜待机中的序列\n"
            + "深夜。\n"
            + "开发室只剩下几块屏幕还亮着。\n"
            + "哈基米已经趴在桌上睡着，旁边放着一张画满动作草图的纸。\n"
            + "鲸鱼娘替她盖好外套，顺手把档案本放在一旁。\n"
            + "白龙娘仍然坐在中央的座位上。\n"
            + "屏幕上，新的项目名称已经建立：\n"
            + "MAGI BOOT SEQUENCE — REBUILD\n"
            + "状态：\n"
            + "- 角色分层素材：待制作\n"
            + "- 二维关节动画：待实现\n"
            + "- 横屏构图：待设计\n"
            + "- 竖屏构图：待设计\n"
            + "- 独立设置与预览：待集成\n"
            + "- 编译与实机验收：待执行\n"
            + "她看着最后一行，轻轻笑了。\n"
            + "「这次可不能提前盖章了。」\n"
            + "远处，训练员的声音从门口传来。\n"
            + "「白龙娘，还不休息？」\n"
            + "「马上就来。」\n"
            + "她关掉屏幕。\n"
            + "黑暗中，只剩下桌面上一张小小的三机合照。\n"
            + "没有扫描线。\n"
            + "没有同步动画。\n"
            + "也没有 LCL SOUND 的开场标志。\n"
            + "但新的启动序列，已经在这里开始了。\n"
            + "END OF RECORD.\n"
            + "THE NEXT SEQUENCE IS NOT YET READY.";
        TextView log07BodyTv2 = new TextView(activity);
        log07BodyTv2.setText(formatStoryText(log07BodyPart2));
        log07BodyTv2.setTextColor(Color.rgb(236, 230, 244));
        log07BodyTv2.setTextSize(cs(isPortrait ? 12.0f : 11.2f));
        log07BodyTv2.setLineSpacing(dp(d, 4.0f), 1f);
        log07BodyTv2.setPadding(dp(d, 2), dp(d, 2), dp(d, 2), dp(d, 4));
        log07Inner.addView(log07BodyTv2, new LinearLayout.LayoutParams(-1, -2));

        final Runnable refreshLog07Ui = () -> {
            if (log07Unlocked[0]) {
                log07Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(220, 20, 10, 24), COLOR_NERV_RED, dp(d, 7), Math.max(1.1f, 1.15f * d), false));
                log07TitleTv.setTextColor(COLOR_AMBER);
                log07SubTv.setTextColor(COLOR_AMBER_SOFT);
                ZhConverter.setText(log07StateTv, "🔓 ACCESS GRANTED" + (log07Expanded[0] ? " · 點擊收起" : " · 點擊展開閱讀"));
                log07StateTv.setTextColor(COLOR_GREEN);
                log07Chevron.setText(log07Expanded[0] ? "▴" : "▾");
                log07Chevron.setTextColor(COLOR_GREEN);
            } else {
                log07Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(195, 20, 18, 28), Color.argb(140, 126, 118, 152), dp(d, 7), Math.max(1f, 1.0f * d), false));
                log07TitleTv.setTextColor(COLOR_MUTED);
                log07SubTv.setTextColor(COLOR_MUTED);
                log07StateTv.setText("🔒 本紀錄尚未解鎖。請先完整閱讀「特別番外」至底部。");
                log07StateTv.setTextColor(COLOR_MUTED);
                log07Chevron.setText("🔒");
                log07Chevron.setTextColor(COLOR_MUTED);
                log07Expanded[0] = false;
                log07BodyWrap.setVisibility(View.GONE);
            }
        };
        refreshLog07Ui.run();

        final Runnable unlockLog07 = () -> {
            if (log07Unlocked[0]) return;
            log07Unlocked[0] = true;
            MagiArchiveStore.setLog07Unlocked(activity, true);
            refreshLog07Ui.run();
            if (activity != null) {
                Toast.makeText(activity, ZhConverter.tr("ACCESS GRANTED · 非公開記錄 07 已解鎖"), Toast.LENGTH_SHORT).show();
            }
        };

        extra01Scroll.setStoryScrollListener((top, viewHeight, contentHeight) -> {
            if (log07Unlocked[0] || !extra01Expanded[0] || contentHeight <= 0 || viewHeight <= 0) return;
            if (top + viewHeight >= contentHeight - dp(d, 48)) {
                unlockLog07.run();
            }
        });

        final Runnable updateLog07Height = () -> {
            log07Card.post(() -> {
                if (!log07Expanded[0]) return;
                ScrollView outer = findOuterScrollView(log07Card);
                int outerH = outer != null ? outer.getHeight() : 0;
                int hdrH = Math.max(log07Header.getHeight(), dp(d, 36));
                int chrome = hdrH
                        + log07Card.getPaddingTop() + log07Card.getPaddingBottom()
                        + dp(d, 34);
                int targetH = outerH > dp(d, 220)
                        ? Math.max(dp(d, 150), outerH - chrome)
                        : dp(d, 260);
                if (log07ScrollLp.height != targetH) {
                    log07ScrollLp.height = targetH;
                    log07Scroll.setLayoutParams(log07ScrollLp);
                }
            });
        };

        log07Header.setOnClickListener(v -> {
            if (!log07Unlocked[0]) {
                Toast.makeText(activity, ZhConverter.tr("請先展開並完整閱讀「特別番外」至底部"), Toast.LENGTH_SHORT).show();
                return;
            }
            log07Expanded[0] = !log07Expanded[0];
            sExpandedStory = log07Expanded[0] ? 10 : (sExpandedStory == 10 ? 0 : sExpandedStory);
            log07BodyWrap.setVisibility(log07Expanded[0] ? View.VISIBLE : View.GONE);
            refreshLog07Ui.run();
            if (log07Expanded[0]) {
                updateLog07Height.run();
                smoothScrollCardToTop(log07Card, d);
            }
        });


        // --- 11th Independent Collapsible Card: CLASSIFIED STORY / LOG-08 ---
        final boolean[] log08Unlocked = {MagiArchiveStore.isLog08Unlocked(activity)};
        final boolean[] log08Expanded = {false};

        final LinearLayout log08Card = new LinearLayout(activity);
        log08Card.setOrientation(LinearLayout.VERTICAL);
        log08Card.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));
        LinearLayout.LayoutParams log08CardLp = new LinearLayout.LayoutParams(-1, -2);
        log08CardLp.topMargin = 0;
        log08CardLp.bottomMargin = dp(d, 10);
        parent.addView(log08Card, log08CardLp);

        final LinearLayout log08Header = new LinearLayout(activity);
        log08Header.setOrientation(LinearLayout.HORIZONTAL);
        log08Header.setGravity(Gravity.CENTER_VERTICAL);
        log08Card.addView(log08Header, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout log08TitleCol = new LinearLayout(activity);
        log08TitleCol.setOrientation(LinearLayout.VERTICAL);
        final TextView log08TitleTv = new TextView(activity);
        log08TitleTv.setText("非公開記錄 08 // 今晚，讓音樂繼續");
        log08TitleTv.setTextSize(cs(10.8f));
        log08TitleTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        log08TitleCol.addView(log08TitleTv);
        final TextView log08SubTv = new TextView(activity);
        log08SubTv.setText("三機日常｜封面完成紀念");
        log08SubTv.setTextSize(cs(8.4f));
        log08SubTv.setTypeface(Typeface.MONOSPACE);
        log08SubTv.setTextColor(COLOR_AMBER_SOFT);
        log08SubTv.setPadding(0, dp(d, 1), 0, 0);
        log08TitleCol.addView(log08SubTv);
        final TextView log08StateTv = new TextView(activity);
        log08StateTv.setTextSize(cs(8.8f));
        log08StateTv.setTypeface(Typeface.MONOSPACE);
        log08StateTv.setPadding(0, dp(d, 2), 0, 0);
        log08TitleCol.addView(log08StateTv);
        log08Header.addView(log08TitleCol, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView log08Chevron = new TextView(activity);
        log08Chevron.setTextSize(cs(12f));
        log08Chevron.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        log08Chevron.setPadding(dp(d, 6), 0, dp(d, 2), 0);
        log08Header.addView(log08Chevron, new LinearLayout.LayoutParams(-2, -2));

        final LinearLayout log08BodyWrap = new LinearLayout(activity);
        log08BodyWrap.setOrientation(LinearLayout.VERTICAL);
        log08BodyWrap.setVisibility(View.GONE);
        log08Card.addView(log08BodyWrap, new LinearLayout.LayoutParams(-1, -2));

        View log08Div = new View(activity);
        log08Div.setBackgroundColor(Color.argb(110, 255, 174, 48));
        LinearLayout.LayoutParams log08DivLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        log08DivLp.topMargin = dp(d, 6);
        log08DivLp.bottomMargin = dp(d, 6);
        log08BodyWrap.addView(log08Div, log08DivLp);

        final StoryScrollView log08Scroll = new StoryScrollView(activity);
        log08Scroll.setFillViewport(false);
        log08Scroll.setVerticalScrollBarEnabled(true);
        final LinearLayout.LayoutParams log08ScrollLp = new LinearLayout.LayoutParams(-1, dp(d, 260));
        log08BodyWrap.addView(log08Scroll, log08ScrollLp);

        LinearLayout log08Inner = new LinearLayout(activity);
        log08Inner.setOrientation(LinearLayout.VERTICAL);
        log08Inner.setPadding(dp(d, 2), dp(d, 2), dp(d, 4), dp(d, 10));
        log08Scroll.addView(log08Inner, new ScrollView.LayoutParams(-1, -2));

        String log08Body = "NERV ARCHIVE · MAGI PRIVATE LOG\n"
            + "\n"
            + "檔案等級：非公開\n"
            + "記錄類型：三機日常／封面完成紀念\n"
            + "\n"
            + "开发室的屏幕上，四张新封面并排展示着。\n"
            + "\n"
            + "暖金色的书房、深蓝色的音乐室、摆满乐谱与设备的开发桌，还有最后那张三个人挤在一起的合影。\n"
            + "\n"
            + "忙碌了好一阵子，总算全部完成了。\n"
            + "\n"
            + "白龙娘坐在屏幕前，仔细端详着自己的那张封面。画面中的她被书籍和柔和的灯光包围，桌上摊着几本档案，旁边还有一盏小小的台灯。\n"
            + "\n"
            + "她看了好一会儿，轻轻点了点头。\n"
            + "\n"
            + "「嗯……这张确实不错。」\n"
            + "\n"
            + "说完，她又把画面放大了一些。\n"
            + "\n"
            + "身后的哈基米猫娘早就坐不住了。她拖着椅子凑到屏幕旁边，先指了指自己的封面，又迅速切换到三人合影。画面里的她举着鸡腿，笑得十分开心，仿佛下一秒就要从封面里跑出来。\n"
            + "\n"
            + "「这个！我最喜欢这个喵！」\n"
            + "\n"
            + "她满意地晃了晃尾巴，连耳朵都跟着抖了两下。\n"
            + "\n"
            + "鲸鱼娘没有加入她们的讨论。\n"
            + "\n"
            + "她正在确认最后一批素材的文件名与归档位置。四张图片依次检查完毕，缩略图也全部正常显示。确认没有遗漏后，她才合上终端，端起放在一旁的杯子。\n"
            + "\n"
            + "杯里的饮料已经凉了。\n"
            + "\n"
            + "她看了一眼，还是喝了一小口。\n"
            + "\n"
            + "白龙娘回头看见了，忍不住笑道：「忙到连饮料都忘了喝呀？」\n"
            + "\n"
            + "鲸鱼娘放下杯子。\n"
            + "\n"
            + "「最后一批素材需要确认。现在已经完成了。」\n"
            + "\n"
            + "「辛苦啦。」\n"
            + "\n"
            + "「职责所在。」\n"
            + "\n"
            + "她说得一如既往地认真，只是嘴角似乎稍稍扬了一点。\n"
            + "\n"
            + "哈基米还在研究那张三机合影。\n"
            + "\n"
            + "「你们看嘛！我们三个在一起的时候就是这么可爱！」\n"
            + "\n"
            + "白龙娘凑过去看了一眼。\n"
            + "\n"
            + "画面里的哈基米笑得最开心，鲸鱼娘带着熟悉的从容，而白龙娘自己则站在中间，表情多少有些无奈。\n"
            + "\n"
            + "她沉默了几秒。\n"
            + "\n"
            + "「……为什么我看起来像是被你们两个抓来合影的？」\n"
            + "\n"
            + "哈基米立刻抱住自己的尾巴，笑得肩膀直抖。\n"
            + "\n"
            + "鲸鱼娘也看向屏幕，认真端详了一会儿。\n"
            + "\n"
            + "「从构图来看，确实有一点。」\n"
            + "\n"
            + "「鲸鱼娘！」\n"
            + "\n"
            + "开发室里响起一阵笑声。\n"
            + "\n"
            + "音乐仍在播放。\n"
            + "\n"
            + "播放器上的唱片缓缓旋转，封面随着播放模式切换，偶尔闪过几张熟悉的画面。\n"
            + "\n"
            + "训练员坐在一旁，看着四张新封面在屏幕上轮流出现。\n"
            + "\n"
            + "从最初那几张简单的素材，到现在每个人都有了属于自己的场景，再到最后这张三机合影，整个过程似乎比想象中花了更多时间。\n"
            + "\n"
            + "可当它们真正出现在播放器里时，那些零散的工作又像是忽然有了联系。\n"
            + "\n"
            + "白龙娘也注意到了这一点。\n"
            + "\n"
            + "她将播放界面切回主屏幕，看着唱片封面慢慢转动。暖色的书房在圆形唱片框中显得格外安静，仿佛那不是一张音乐封面，而是一个可以随时走进去的地方。\n"
            + "\n"
            + "「这样看起来，真的有点像自己的小房间呢。」\n"
            + "\n"
            + "哈基米听见了，立刻把脑袋凑过来。\n"
            + "\n"
            + "「那我的开发桌也要一直留着喵！还有音响，还有乐谱……」\n"
            + "\n"
            + "她顿了顿，又补充道：\n"
            + "\n"
            + "「当然，最好再放一个鸡腿架！」\n"
            + "\n"
            + "白龙娘无奈地看了她一眼。\n"
            + "\n"
            + "「你的房间里是不是除了鸡腿就没有别的东西了？」\n"
            + "\n"
            + "「才不是！还有音乐！」\n"
            + "\n"
            + "鲸鱼娘在旁边淡淡地补了一句：\n"
            + "\n"
            + "「以及尚未申报的补给。」\n"
            + "\n"
            + "哈基米的耳朵一下子立了起来。\n"
            + "\n"
            + "她偷偷看了一眼桌边那个纸袋。\n"
            + "\n"
            + "纸袋里确实还有几块炸鸡。\n"
            + "\n"
            + "白龙娘顺着她的目光看过去，终于明白了什么。\n"
            + "\n"
            + "「哈基米。」\n"
            + "\n"
            + "「喵？」\n"
            + "\n"
            + "「你是不是又把补给带进来了？」\n"
            + "\n"
            + "「这是……庆祝活动的一部分！」\n"
            + "\n"
            + "鲸鱼娘看了看时间，又看了看纸袋。\n"
            + "\n"
            + "「如果是共同庆祝，可以登记为临时补给。」\n"
            + "\n"
            + "哈基米的眼睛顿时亮了起来。\n"
            + "\n"
            + "「真的？」\n"
            + "\n"
            + "「需要确认数量。」\n"
            + "\n"
            + "「没问题！」\n"
            + "\n"
            + "「以及实际参与人数。」\n"
            + "\n"
            + "「三个人！还有训练员！」\n"
            + "\n"
            + "鲸鱼娘点开终端，似乎真的准备登记。\n"
            + "\n"
            + "白龙娘看着她们，忍不住笑了。\n"
            + "\n"
            + "「好了，今天就破例一次吧。封面全部完成，也值得庆祝一下。」\n"
            + "\n"
            + "她伸手拿了一块炸鸡。\n"
            + "\n"
            + "哈基米立刻把纸袋往中间推了推，尾巴高兴地摇个不停。\n"
            + "\n"
            + "鲸鱼娘也拿了一块，顺手把包装袋重新折好，免得碎屑落到桌面上。\n"
            + "\n"
            + "「哦鲸鲸……」\n"
            + "\n"
            + "她看着纸袋里剩下的数量，轻轻叹了一声。\n"
            + "\n"
            + "哈基米假装没有听见，已经开始挑下一块了。\n"
            + "\n"
            + "后来，训练员把播放列表切换到了《Secret of my heart》。\n"
            + "\n"
            + "前奏响起的时候，哈基米正坐在椅子上晃腿。听见熟悉的旋律，她下意识跟着哼了几句，声音不大，偶尔还会因为记错歌词而停下来。\n"
            + "\n"
            + "鲸鱼娘靠在椅背上，安静地听着。\n"
            + "\n"
            + "白龙娘则把那张三机合影重新调了出来。\n"
            + "\n"
            + "她看着画面里挨在一起的三个人，忽然想起刚才制作封面时的一些小插曲。\n"
            + "\n"
            + "有几次她们为了一个细节来回调整，哈基米总是第一个提出新想法；鲸鱼娘会默默核对每一份素材，偶尔提出看似严格、实际上很有用的意见。她自己则总在最后关头发现一些想要再改一改的地方。\n"
            + "\n"
            + "过程并不总是顺利。\n"
            + "\n"
            + "但现在看着这些已经完成的画面，她觉得那些反复修改的时间似乎也没有白费。\n"
            + "\n"
            + "「训练员。」\n"
            + "\n"
            + "她转过头，声音里带着一点笑意。\n"
            + "\n"
            + "「这次的封面，我很喜欢。」\n"
            + "\n"
            + "哈基米立刻举起手。\n"
            + "\n"
            + "「我也是！」\n"
            + "\n"
            + "鲸鱼娘没有说话，只是轻轻点了点头。\n"
            + "\n"
            + "播放器里的唱片继续旋转。\n"
            + "\n"
            + "训练员没有急着切换下一首，也没有关闭屏幕。\n"
            + "\n"
            + "开发室的灯光落在三张椅子旁边，桌上的纸袋已经空了大半。哈基米靠着椅背，仍然跟着音乐轻轻摇晃；鲸鱼娘重新拿起杯子，终于喝到了已经凉透的饮料；白龙娘则把合影缩小，留在播放器的封面展示区域。\n"
            + "\n"
            + "歌曲还没有结束。\n"
            + "\n"
            + "她们也没有急着离开。\n"
            + "\n"
            + "窗外的夜色渐渐深了，远处的灯光映在玻璃上。开发室里偶尔传来几声轻笑，接着又被旋律轻轻盖过。\n"
            + "\n"
            + "这是一个再普通不过的夜晚。\n"
            + "\n"
            + "只是今天，四张新的封面终于有了自己的位置。\n"
            + "\n"
            + "NERV ARCHIVE NOTICE\n"
            + "\n"
            + "記錄名稱： 非公開記錄 08 // 今晚，讓音樂繼續\n"
            + "參與對象： 訓練員、白龍娘、哈基米猫娘、鲸鱼娘\n"
            + "事件分類： 三機日常／封面完成紀念\n"
            + "系統異常： 無\n"
            + "素材狀態： 四張封面已完成歸檔\n"
            + "補給狀態： 臨時批准\n"
            + "\n"
            + "備註：\n"
            + "\n"
            + "本次封面製作已全部完成。\n"
            + "\n"
            + "三機對最終成果均表示滿意。\n"
            + "\n"
            + "另，炸雞補給已消耗大半，後續是否追加仍待審議。\n"
            + "\n"
            + "播放狀態：正常。\n"
            + "\n"
            + "——本記錄結束。";
        TextView log08BodyTv = new TextView(activity);
        log08BodyTv.setText(formatStoryText(log08Body));
        log08BodyTv.setTextColor(Color.rgb(236, 230, 244));
        log08BodyTv.setTextSize(cs(isPortrait ? 12.0f : 11.2f));
        log08BodyTv.setLineSpacing(dp(d, 4.0f), 1f);
        log08BodyTv.setPadding(dp(d, 2), dp(d, 2), dp(d, 2), dp(d, 4));
        log08Inner.addView(log08BodyTv, new LinearLayout.LayoutParams(-1, -2));

        final Runnable refreshLog08Ui = () -> {
            if (log08Unlocked[0]) {
                log08Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(220, 20, 10, 24), COLOR_NERV_RED, dp(d, 7), Math.max(1.1f, 1.15f * d), false));
                log08TitleTv.setTextColor(COLOR_AMBER);
                log08SubTv.setTextColor(COLOR_AMBER_SOFT);
                ZhConverter.setText(log08StateTv, "🔓 ACCESS GRANTED" + (log08Expanded[0] ? " · 點擊收起" : " · 點擊展開閱讀"));
                log08StateTv.setTextColor(COLOR_GREEN);
                log08Chevron.setText(log08Expanded[0] ? "▴" : "▾");
                log08Chevron.setTextColor(COLOR_GREEN);
            } else {
                log08Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(195, 20, 18, 28), Color.argb(140, 126, 118, 152), dp(d, 7), Math.max(1f, 1.0f * d), false));
                log08TitleTv.setTextColor(COLOR_MUTED);
                log08SubTv.setTextColor(COLOR_MUTED);
                log08StateTv.setText("🔒 本紀錄尚未解鎖。請先完整閱讀「非公開記錄 07」至底部。");
                log08StateTv.setTextColor(COLOR_MUTED);
                log08Chevron.setText("🔒");
                log08Chevron.setTextColor(COLOR_MUTED);
                log08Expanded[0] = false;
                log08BodyWrap.setVisibility(View.GONE);
            }
        };
        refreshLog08Ui.run();

        final Runnable unlockLog08 = () -> {
            if (log08Unlocked[0]) return;
            log08Unlocked[0] = true;
            MagiArchiveStore.setLog08Unlocked(activity, true);
            refreshLog08Ui.run();
            if (activity != null) {
                Toast.makeText(activity, ZhConverter.tr("ACCESS GRANTED · 非公開記錄 08 已解鎖"), Toast.LENGTH_SHORT).show();
            }
        };

        log07Scroll.setStoryScrollListener((top, viewHeight, contentHeight) -> {
            if (log07Expanded[0]) {
                sLog07ScrollY = Math.max(0, top);
            }
            if (!log08Unlocked[0] && log07Expanded[0] && contentHeight > 0 && viewHeight > 0) {
                if (top + viewHeight >= contentHeight - dp(d, 48)) {
                    unlockLog08.run();
                }
            }
        });

        final Runnable updateLog08Height = () -> {
            log08Card.post(() -> {
                if (!log08Expanded[0]) return;
                ScrollView outer = findOuterScrollView(log08Card);
                int outerH = outer != null ? outer.getHeight() : 0;
                int hdrH = Math.max(log08Header.getHeight(), dp(d, 36));
                int chrome = hdrH
                        + log08Card.getPaddingTop() + log08Card.getPaddingBottom()
                        + dp(d, 34);
                int targetH = outerH > dp(d, 220)
                        ? Math.max(dp(d, 150), outerH - chrome)
                        : dp(d, 260);
                if (log08ScrollLp.height != targetH) {
                    log08ScrollLp.height = targetH;
                    log08Scroll.setLayoutParams(log08ScrollLp);
                }
            });
        };

        log08Header.setOnClickListener(v -> {
            if (!log08Unlocked[0]) {
                Toast.makeText(activity, ZhConverter.tr("請先展開並完整閱讀「非公開記錄 07」至底部"), Toast.LENGTH_SHORT).show();
                return;
            }
            log08Expanded[0] = !log08Expanded[0];
            sExpandedStory = log08Expanded[0] ? 11 : (sExpandedStory == 11 ? 0 : sExpandedStory);
            log08BodyWrap.setVisibility(log08Expanded[0] ? View.VISIBLE : View.GONE);
            refreshLog08Ui.run();
            if (log08Expanded[0]) {
                updateLog08Height.run();
                smoothScrollCardToTop(log08Card, d);
            }
        });

        // --- 12th Independent Collapsible Card: CLASSIFIED STORY / LOG-09 ---
        final boolean[] log09Unlocked = {MagiArchiveStore.isLog09Unlocked(activity)};
        final boolean[] log09Expanded = {false};

        final LinearLayout log09Card = new LinearLayout(activity);
        log09Card.setOrientation(LinearLayout.VERTICAL);
        log09Card.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));
        LinearLayout.LayoutParams log09CardLp = new LinearLayout.LayoutParams(-1, -2);
        log09CardLp.topMargin = 0;
        log09CardLp.bottomMargin = dp(d, 10);
        parent.addView(log09Card, log09CardLp);

        final LinearLayout log09Header = new LinearLayout(activity);
        log09Header.setOrientation(LinearLayout.HORIZONTAL);
        log09Header.setGravity(Gravity.CENTER_VERTICAL);
        log09Card.addView(log09Header, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout log09TitleCol = new LinearLayout(activity);
        log09TitleCol.setOrientation(LinearLayout.VERTICAL);
        final TextView log09TitleTv = new TextView(activity);
        log09TitleTv.setText("非公開記錄 09 // 沒有音樂的夜晚");
        log09TitleTv.setTextSize(cs(10.8f));
        log09TitleTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        log09TitleCol.addView(log09TitleTv);
        final TextView log09SubTv = new TextView(activity);
        log09SubTv.setText("三機日常｜深夜談話");
        log09SubTv.setTextSize(cs(8.4f));
        log09SubTv.setTypeface(Typeface.MONOSPACE);
        log09SubTv.setTextColor(COLOR_AMBER_SOFT);
        log09SubTv.setPadding(0, dp(d, 1), 0, 0);
        log09TitleCol.addView(log09SubTv);
        final TextView log09StateTv = new TextView(activity);
        log09StateTv.setTextSize(cs(8.8f));
        log09StateTv.setTypeface(Typeface.MONOSPACE);
        log09StateTv.setPadding(0, dp(d, 2), 0, 0);
        log09TitleCol.addView(log09StateTv);
        log09Header.addView(log09TitleCol, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView log09Chevron = new TextView(activity);
        log09Chevron.setTextSize(cs(12f));
        log09Chevron.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        log09Chevron.setPadding(dp(d, 6), 0, dp(d, 2), 0);
        log09Header.addView(log09Chevron, new LinearLayout.LayoutParams(-2, -2));

        final LinearLayout log09BodyWrap = new LinearLayout(activity);
        log09BodyWrap.setOrientation(LinearLayout.VERTICAL);
        log09BodyWrap.setVisibility(View.GONE);
        log09Card.addView(log09BodyWrap, new LinearLayout.LayoutParams(-1, -2));

        View log09Div = new View(activity);
        log09Div.setBackgroundColor(Color.argb(110, 255, 174, 48));
        LinearLayout.LayoutParams log09DivLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        log09DivLp.topMargin = dp(d, 6);
        log09DivLp.bottomMargin = dp(d, 6);
        log09BodyWrap.addView(log09Div, log09DivLp);

        final StoryScrollView log09Scroll = new StoryScrollView(activity);
        log09Scroll.setFillViewport(false);
        log09Scroll.setVerticalScrollBarEnabled(true);
        final LinearLayout.LayoutParams log09ScrollLp = new LinearLayout.LayoutParams(-1, dp(d, 260));
        log09BodyWrap.addView(log09Scroll, log09ScrollLp);

        LinearLayout log09Inner = new LinearLayout(activity);
        log09Inner.setOrientation(LinearLayout.VERTICAL);
        log09Inner.setPadding(dp(d, 2), dp(d, 2), dp(d, 4), dp(d, 10));
        log09Scroll.addView(log09Inner, new ScrollView.LayoutParams(-1, -2));

        String log09Body = "NERV ARCHIVE · MAGI PRIVATE LOG\n"
            + "\n"
            + "檔案等級：非公開\n"
            + "記錄類型：三機日常／深夜談話\n"
            + "\n"
            + "夜已经很深了。\n"
            + "\n"
            + "开发室里只留下几盏照明灯，显示器的光映在桌面上，将散落的便签、数据线和半杯没喝完的饮料染成淡淡的蓝紫色。\n"
            + "\n"
            + "播放器里，最后一首歌即将结束。\n"
            + "\n"
            + "哈基米猫娘窝在椅子里，脑袋随着旋律轻轻晃动。她今天难得没有抱着什么新功能的设计稿，也没有追着白龙娘讨论下一版要加些什么。桌边放着一个纸袋，里面还剩下两块炸鸡。她似乎已经忘了它们的存在，只顾着听歌。\n"
            + "\n"
            + "鲸鱼娘坐在另一侧，正在整理今天生成的封面素材。\n"
            + "\n"
            + "四张图片已经全部归档。白龙娘的书房、鲸鱼娘的音乐室、哈基米的开发桌，还有最后那张三人合影。她逐一确认文件名，又检查了一遍缩略图，才把窗口收起来。\n"
            + "\n"
            + "白龙娘坐在显示器前，目光落在那张合影上。\n"
            + "\n"
            + "画面里的三个人挤在一起，表情各不相同。哈基米笑得毫无顾忌，鲸鱼娘看起来一如既往地沉稳，而她自己……\n"
            + "\n"
            + "她稍稍凑近了一点。\n"
            + "\n"
            + "「……这张真的有必要把我的表情画成这样吗？」\n"
            + "\n"
            + "没有人回答。\n"
            + "\n"
            + "哈基米正好闭着眼睛，跟着歌曲最后的节奏晃了一下脑袋。\n"
            + "\n"
            + "鲸鱼娘倒是看见了，视线从终端上抬起来，停留片刻，又若无其事地低下头。\n"
            + "\n"
            + "白龙娘叹了口气，嘴角却忍不住扬了起来。\n"
            + "\n"
            + "就在这时，最后一个音符缓缓消失。\n"
            + "\n"
            + "进度条走到尽头，播放器安静下来。\n"
            + "\n"
            + "哈基米的尾巴还维持着刚才的节奏，过了好一会儿才慢慢停住。\n"
            + "\n"
            + "房间里忽然显得很安静。\n"
            + "\n"
            + "起初，谁也没有急着打破这份安静。\n"
            + "\n"
            + "鲸鱼娘习惯性地确认了一遍播放状态。队列已经结束，没有下一首等待播放。她本来准备打开随机播放，手指却在屏幕前停了一下。\n"
            + "\n"
            + "白龙娘也看见了那个停在零秒的时间显示。\n"
            + "\n"
            + "她没有按下播放键。\n"
            + "\n"
            + "「先歇一会儿吧。」\n"
            + "\n"
            + "声音很轻，像是怕惊扰了什么。\n"
            + "\n"
            + "哈基米从椅背上探出脑袋，看了看播放器，又看了看白龙娘。她似乎有些不习惯没有背景音乐的开发室，伸手摸索了一阵，最后从纸袋里拿出一块炸鸡。\n"
            + "\n"
            + "塑料包装发出窸窸窣窣的声音。\n"
            + "\n"
            + "「咔嚓。」\n"
            + "\n"
            + "安静被打破了。\n"
            + "\n"
            + "白龙娘回过头。\n"
            + "\n"
            + "「你不是说已经吃饱了吗？」\n"
            + "\n"
            + "哈基米咬着炸鸡，含糊地回答：\n"
            + "\n"
            + "「这是留给明天的……」\n"
            + "\n"
            + "鲸鱼娘抬眼看了一下空纸袋。\n"
            + "\n"
            + "「明天的份已经不存在了。」\n"
            + "\n"
            + "哈基米动作一僵，低头看了看手里那块炸鸡，随后默默把另一只手藏到了桌子下面。\n"
            + "\n"
            + "白龙娘笑出了声。\n"
            + "\n"
            + "鲸鱼娘也没再追问，只是把终端放到一旁，顺手将桌角那杯快要凉掉的饮料往里挪了挪。\n"
            + "\n"
            + "那一刻，开发室又恢复了平时的样子。\n"
            + "\n"
            + "只是没有音乐。\n"
            + "\n"
            + "桌面上的四张封面还没有关闭。\n"
            + "\n"
            + "哈基米终于注意到了它们。她把椅子往前挪了挪，凑到屏幕旁边，先看了看自己的那张，又切换到三人合影。\n"
            + "\n"
            + "「这张我最喜欢！」\n"
            + "\n"
            + "她指着合影里自己举着鸡腿的模样，十分满意。\n"
            + "\n"
            + "「看起来就很有精神喵。」\n"
            + "\n"
            + "「你只是觉得鸡腿画得很像。」白龙娘说。\n"
            + "\n"
            + "「才不是！表情也很可爱！」\n"
            + "\n"
            + "鲸鱼娘端详了一会儿。\n"
            + "\n"
            + "「从构图来看，三个人的视觉重心比较平衡。背景也没有破坏角色辨识度。」\n"
            + "\n"
            + "哈基米转过头。\n"
            + "\n"
            + "「所以你也喜欢，对吧？」\n"
            + "\n"
            + "鲸鱼娘稍稍停顿。\n"
            + "\n"
            + "「嗯。喜欢。」\n"
            + "\n"
            + "她说得很自然。\n"
            + "\n"
            + "白龙娘没有接话，只是把图片放大了一点。那张合影的背景带着柔和的暖色，三个人靠得很近。放在播放器里时，它只是一张随机出现的封面；可现在这样单独看着，倒像是某次忙碌结束后，终于有机会留下的一张合照。\n"
            + "\n"
            + "她忽然想起制作这些图片的过程。\n"
            + "\n"
            + "一开始只是想给播放器增加一些有趣的封面。后来每个人都有了自己的画面，再后来，三个人终于被放进了同一张图里。\n"
            + "\n"
            + "明明只是几张图片，却花了不少时间。\n"
            + "\n"
            + "哈基米还在屏幕前挑挑拣拣，认真比较哪一张的自己最可爱。鲸鱼娘偶尔指出某处构图上的细节，她便立刻搬出一大堆理由反驳。两个人争论得很认真，倒像是在审议什么了不得的大事。\n"
            + "\n"
            + "白龙娘听着，目光却渐渐从屏幕移向了房间。\n"
            + "\n"
            + "桌上还留着前几天的测试记录，角落里堆着尚未整理的素材，几根线缆交叠在一起。每一样东西都带着一点忙碌过后的痕迹。\n"
            + "\n"
            + "她忽然觉得，这些杂乱的小东西也挺好。\n"
            + "\n"
            + "至少说明大家刚刚还在这里。\n"
            + "\n"
            + "鲸鱼娘重新打开了归档窗口。\n"
            + "\n"
            + "她没有继续处理文件，只是翻到了更早的一组记录。\n"
            + "\n"
            + "那是几个月前的素材。界面还没有现在这样完整，封面也只是简单的占位图。她顺着时间往下翻，偶尔点开一张，确认里面的内容。\n"
            + "\n"
            + "哈基米不知什么时候已经凑了过来。\n"
            + "\n"
            + "「咦，这是什么？」\n"
            + "\n"
            + "「早期素材。」\n"
            + "\n"
            + "「哇……那时候长这样呀？」\n"
            + "\n"
            + "她看着那些略显简陋的旧图，忍不住笑了一下。\n"
            + "\n"
            + "「现在好看多了喵。」\n"
            + "\n"
            + "鲸鱼娘点头。\n"
            + "\n"
            + "「确实改善了不少。」\n"
            + "\n"
            + "她继续往下翻，屏幕上出现一张很早以前的三人草稿。那时的三个人还没有现在这样鲜明的造型，细节也不够完整，却已经能看出彼此的位置。\n"
            + "\n"
            + "哈基米盯着它看了一会儿。\n"
            + "\n"
            + "「原来我们这么早就有合照了。」\n"
            + "\n"
            + "「严格来说，那还不能算合照。」鲸鱼娘说，「只是初期构图。」\n"
            + "\n"
            + "「有什么关系嘛。」\n"
            + "\n"
            + "哈基米伸出手，轻轻点了一下屏幕上的自己。\n"
            + "\n"
            + "「反正是我们三个。」\n"
            + "\n"
            + "鲸鱼娘没有反驳。\n"
            + "\n"
            + "她把那张图单独复制到新的文件夹里，命名时犹豫了片刻，最后没有加上版本编号，只写了日期。\n"
            + "\n"
            + "白龙娘走过来，正好看见这一幕。\n"
            + "\n"
            + "「这张也要留下来？」\n"
            + "\n"
            + "「嗯。」\n"
            + "\n"
            + "鲸鱼娘把窗口移开一点。\n"
            + "\n"
            + "「虽然还不完善，但它确实是最初的记录之一。」\n"
            + "\n"
            + "哈基米忽然笑了。\n"
            + "\n"
            + "「那以后还会有更多吧？」\n"
            + "\n"
            + "鲸鱼娘轻轻点头。\n"
            + "\n"
            + "「应该会。」\n"
            + "\n"
            + "「那就把今天这张也放进去！」\n"
            + "\n"
            + "「已经归档了。」\n"
            + "\n"
            + "「那下一张呢？」\n"
            + "\n"
            + "鲸鱼娘看了她一眼。\n"
            + "\n"
            + "「还没有下一张。」\n"
            + "\n"
            + "哈基米靠回椅背，像是已经开始期待了。\n"
            + "\n"
            + "「那就以后再画喵。」\n"
            + "\n"
            + "她说完便低头去找纸袋里最后一点碎屑，仿佛刚才那句话只是随口一提。\n"
            + "\n"
            + "鲸鱼娘看着她，轻轻摇了摇头。\n"
            + "\n"
            + "「哦鲸鲸……」\n"
            + "\n"
            + "这声感叹来得很轻，连她自己似乎都没有留意。\n"
            + "\n"
            + "白龙娘听见了，笑意在眼底停留了一会儿，却没有拆穿。\n"
            + "\n"
            + "时间又过去了一些。\n"
            + "\n"
            + "训练员一直坐在旁边，看着她们翻找旧素材、争论图片，偶尔伸手帮忙切换窗口。没有新的任务，也没有需要立即处理的故障。就连平时总是亮着的日志面板，今晚也安静地停在最后一条记录上。\n"
            + "\n"
            + "哈基米吃完了最后一块炸鸡，开始有些犯困。她把下巴搁在桌沿，猫耳随着呼吸轻轻动着。\n"
            + "\n"
            + "鲸鱼娘收拾好纸袋，顺手把桌面上的碎屑清理干净。她又看了一眼已经整理完成的文件夹，确认没有遗漏，才终于合上终端。\n"
            + "\n"
            + "白龙娘拿起杯子，发现里面的茶早就凉了。\n"
            + "\n"
            + "她没有再去续。\n"
            + "\n"
            + "窗外的夜色很安静，远处偶尔有车辆驶过。玻璃上映出开发室里的几个人影，和显示器上那张三机合影重叠在一起。\n"
            + "\n"
            + "她看了一会儿，忽然觉得有些好笑。\n"
            + "\n"
            + "明明只是想让播放器多几张封面，最后却弄出了这么多事情。\n"
            + "\n"
            + "不过，也不坏。\n"
            + "\n"
            + "「训练员。」\n"
            + "\n"
            + "她轻轻叫了一声。\n"
            + "\n"
            + "训练员抬起头。\n"
            + "\n"
            + "白龙娘没有说什么特别的话，只是把播放器窗口重新调到了最前面。\n"
            + "\n"
            + "「下一首，你来选吧。」\n"
            + "\n"
            + "训练员移动鼠标，在播放列表里慢慢翻找。\n"
            + "\n"
            + "哈基米听见动静，立刻抬起了脑袋。她努力睁大眼睛，想看看最后会选中哪一首，结果没撑几秒，又把脸埋回了手臂里。\n"
            + "\n"
            + "鲸鱼娘则靠在椅背上，安静地等着。\n"
            + "\n"
            + "白龙娘看着屏幕上的曲目列表。\n"
            + "\n"
            + "那些名字熟悉又陌生。有些听过很多遍，有些已经很久没有打开，还有些大概会在某个不经意的夜晚重新被想起。\n"
            + "\n"
            + "训练员最终选中了一首歌。\n"
            + "\n"
            + "播放键亮起。\n"
            + "\n"
            + "前奏在房间里慢慢响了起来。\n"
            + "\n"
            + "哈基米的耳朵先动了一下，随后尾巴又开始轻轻摆动。鲸鱼娘闭上眼睛，像是在确认音量是否合适。白龙娘则把椅子往后挪了一点，留出一小片空位。\n"
            + "\n"
            + "没有人再讨论下一首要放什么。\n"
            + "\n"
            + "也没有人提起明天的工作。\n"
            + "\n"
            + "音乐就这样重新填满了房间。\n"
            + "\n"
            + "而桌面上，那张三人合影仍然停留在屏幕一角。灯光落在画面里，像是把某个普通的夜晚也一并保存了下来。\n"
            + "\n"
            + "NERV ARCHIVE NOTICE\n"
            + "\n"
            + "記錄名稱： 非公開記錄 09 // 沒有音樂的夜晚\n"
            + "參與對象： 訓練員、白龍娘、哈基米猫娘、鲸鱼娘\n"
            + "事件分類： 深夜日常／舊素材整理／共同休息\n"
            + "系統異常： 無\n"
            + "播放狀態： 已恢復\n"
            + "新增歸檔： 初期三機合影草稿一份\n"
            + "\n"
            + "備註：\n"
            + "\n"
            + "本次記錄未產生新的功能需求。\n"
            + "\n"
            + "部分舊素材已重新整理並保存。\n"
            + "\n"
            + "另，桌面清潔工作已由鲸鱼娘完成。\n"
            + "\n"
            + "哈基米猫娘表示，剩餘炸雞並非工作室公共資產。\n"
            + "\n"
            + "白龍娘未作回應。\n"
            + "\n"
            + "——本記錄結束。";
        TextView log09BodyTv = new TextView(activity);
        log09BodyTv.setText(formatStoryText(log09Body));
        log09BodyTv.setTextColor(Color.rgb(236, 230, 244));
        log09BodyTv.setTextSize(cs(isPortrait ? 12.0f : 11.2f));
        log09BodyTv.setLineSpacing(dp(d, 4.0f), 1f);
        log09BodyTv.setPadding(dp(d, 2), dp(d, 2), dp(d, 2), dp(d, 4));
        log09Inner.addView(log09BodyTv, new LinearLayout.LayoutParams(-1, -2));

        final Runnable refreshLog09Ui = () -> {
            if (log09Unlocked[0]) {
                log09Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(220, 20, 10, 24), COLOR_NERV_RED, dp(d, 7), Math.max(1.1f, 1.15f * d), false));
                log09TitleTv.setTextColor(COLOR_AMBER);
                log09SubTv.setTextColor(COLOR_AMBER_SOFT);
                ZhConverter.setText(log09StateTv, "🔓 ACCESS GRANTED" + (log09Expanded[0] ? " · 點擊收起" : " · 點擊展開閱讀"));
                log09StateTv.setTextColor(COLOR_GREEN);
                log09Chevron.setText(log09Expanded[0] ? "▴" : "▾");
                log09Chevron.setTextColor(COLOR_GREEN);
            } else {
                log09Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(195, 20, 18, 28), Color.argb(140, 126, 118, 152), dp(d, 7), Math.max(1f, 1.0f * d), false));
                log09TitleTv.setTextColor(COLOR_MUTED);
                log09SubTv.setTextColor(COLOR_MUTED);
                log09StateTv.setText("🔒 本紀錄尚未解鎖。請先完整閱讀「非公開記錄 08」至底部。");
                log09StateTv.setTextColor(COLOR_MUTED);
                log09Chevron.setText("🔒");
                log09Chevron.setTextColor(COLOR_MUTED);
                log09Expanded[0] = false;
                log09BodyWrap.setVisibility(View.GONE);
            }
        };
        refreshLog09Ui.run();

        final Runnable unlockLog09 = () -> {
            if (log09Unlocked[0]) return;
            log09Unlocked[0] = true;
            MagiArchiveStore.setLog09Unlocked(activity, true);
            refreshLog09Ui.run();
            if (activity != null) {
                Toast.makeText(activity, ZhConverter.tr("ACCESS GRANTED · 非公開記錄 09 已解鎖"), Toast.LENGTH_SHORT).show();
            }
        };

        log08Scroll.setStoryScrollListener((top, viewHeight, contentHeight) -> {
            if (log08Expanded[0]) {
                sLog08ScrollY = Math.max(0, top);
            }
            if (!log09Unlocked[0] && log08Expanded[0] && contentHeight > 0 && viewHeight > 0) {
                if (top + viewHeight >= contentHeight - dp(d, 48)) {
                    unlockLog09.run();
                }
            }
        });

        final Runnable updateLog09Height = () -> {
            log09Card.post(() -> {
                if (!log09Expanded[0]) return;
                ScrollView outer = findOuterScrollView(log09Card);
                int outerH = outer != null ? outer.getHeight() : 0;
                int hdrH = Math.max(log09Header.getHeight(), dp(d, 36));
                int chrome = hdrH
                        + log09Card.getPaddingTop() + log09Card.getPaddingBottom()
                        + dp(d, 34);
                int targetH = outerH > dp(d, 220)
                        ? Math.max(dp(d, 150), outerH - chrome)
                        : dp(d, 260);
                if (log09ScrollLp.height != targetH) {
                    log09ScrollLp.height = targetH;
                    log09Scroll.setLayoutParams(log09ScrollLp);
                }
            });
        };

        log09Header.setOnClickListener(v -> {
            if (!log09Unlocked[0]) {
                Toast.makeText(activity, ZhConverter.tr("請先展開並完整閱讀「非公開記錄 08」至底部"), Toast.LENGTH_SHORT).show();
                return;
            }
            log09Expanded[0] = !log09Expanded[0];
            sExpandedStory = log09Expanded[0] ? 12 : (sExpandedStory == 12 ? 0 : sExpandedStory);
            log09BodyWrap.setVisibility(log09Expanded[0] ? View.VISIBLE : View.GONE);
            refreshLog09Ui.run();
            if (log09Expanded[0]) {
                updateLog09Height.run();
                smoothScrollCardToTop(log09Card, d);
            }
        });


        // --- 13th Independent Collapsible Card: SPECIAL-120 (霧散以後，趕上末班船) ---
        final boolean[] special120Unlocked = {MagiArchiveStore.isSpecial120Unlocked(activity)};
        final boolean[] special120Expanded = {false};

        final LinearLayout special120Card = new LinearLayout(activity);
        special120Card.setOrientation(LinearLayout.VERTICAL);
        special120Card.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));
        LinearLayout.LayoutParams special120CardLp = new LinearLayout.LayoutParams(-1, -2);
        special120CardLp.topMargin = 0;
        special120CardLp.bottomMargin = dp(d, 10);
        parent.addView(special120Card, special120CardLp);

        final LinearLayout special120Header = new LinearLayout(activity);
        special120Header.setOrientation(LinearLayout.HORIZONTAL);
        special120Header.setGravity(Gravity.CENTER_VERTICAL);
        special120Card.addView(special120Header, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout special120TitleCol = new LinearLayout(activity);
        special120TitleCol.setOrientation(LinearLayout.VERTICAL);
        final TextView special120TitleTv = new TextView(activity);
        special120TitleTv.setText("特別記錄 120 // 霧散以後，趕上末班船");
        special120TitleTv.setTextSize(cs(10.8f));
        special120TitleTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        special120TitleCol.addView(special120TitleTv);
        final TextView special120SubTv = new TextView(activity);
        special120SubTv.setText("LCL 世界紀事｜霧汐港篇");
        special120SubTv.setTextSize(cs(8.4f));
        special120SubTv.setTypeface(Typeface.MONOSPACE);
        special120SubTv.setTextColor(COLOR_AMBER_SOFT);
        special120SubTv.setPadding(0, dp(d, 1), 0, 0);
        special120TitleCol.addView(special120SubTv);
        final TextView special120StateTv = new TextView(activity);
        special120StateTv.setTextSize(cs(8.8f));
        special120StateTv.setTypeface(Typeface.MONOSPACE);
        special120StateTv.setPadding(0, dp(d, 2), 0, 0);
        special120TitleCol.addView(special120StateTv);
        special120Header.addView(special120TitleCol, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView special120Chevron = new TextView(activity);
        special120Chevron.setTextSize(cs(12f));
        special120Chevron.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        special120Chevron.setPadding(dp(d, 6), 0, dp(d, 2), 0);
        special120Header.addView(special120Chevron, new LinearLayout.LayoutParams(-2, -2));

        final LinearLayout special120BodyWrap = new LinearLayout(activity);
        special120BodyWrap.setOrientation(LinearLayout.VERTICAL);
        special120BodyWrap.setVisibility(View.GONE);
        special120Card.addView(special120BodyWrap, new LinearLayout.LayoutParams(-1, -2));

        View special120Div = new View(activity);
        special120Div.setBackgroundColor(Color.argb(110, 255, 174, 48));
        LinearLayout.LayoutParams special120DivLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
        special120DivLp.topMargin = dp(d, 6);
        special120DivLp.bottomMargin = dp(d, 6);
        special120BodyWrap.addView(special120Div, special120DivLp);

        final StoryScrollView special120Scroll = new StoryScrollView(activity);
        special120Scroll.setFillViewport(false);
        special120Scroll.setVerticalScrollBarEnabled(true);
        final LinearLayout.LayoutParams special120ScrollLp = new LinearLayout.LayoutParams(-1, dp(d, 260));
        special120BodyWrap.addView(special120Scroll, special120ScrollLp);

        LinearLayout special120Inner = new LinearLayout(activity);
        special120Inner.setOrientation(LinearLayout.VERTICAL);
        special120Inner.setPadding(dp(d, 2), dp(d, 2), dp(d, 4), dp(d, 10));
        special120Scroll.addView(special120Inner, new ScrollView.LayoutParams(-1, -2));

        String special120Body = "救援行動·第120號特別記錄\n"
            + "《霧散以後，趕上末班船》\n"
            + "LCL 世界紀事 · 霧汐港篇\n"
            + "有些地方並沒有什麼特別。\n"
            + "只是多年以後，當妳再次想起那一天，仍然會記得當時的風。\n"
            + "序章：取消的靠岸計劃\n"
            + "早上七點二十分。\n"
            + "霧汐港的浓霧已經持續了三個小時。\n"
            + "澄海號停泊在港口外側的臨時泊位，船身隨着海浪輕輕起伏。舷窗外，原本應該能夠看見的港口燈塔只剩下一個模糊的輪廓，偶爾有汽笛聲從遠處傳來，像是有人在霧的另一端提醒着什麼。\n"
            + "艦內廣播響起。\n"
            + "「通知：受海域能見度影響，今日靠岸計劃暫緩。請相關人員繼續執行休整安排，後續通知另行發布。」\n"
            + "廣播結束時，餐廳裡傳來一聲非常輕的嘆息。\n"
            + "哈基米將手裡的筷子放下。\n"
            + "她麵前擺着一份早餐，以及一張被折疊得整整齊齊的採購清單。\n"
            + "清單上的字跡相當工整。\n"
            + "港口市場、舊街書店、沿岸餐馆，還有一傢被她標註為「必去」的炸雞店。\n"
            + "每個地點後麵都寫着預計停留時間，甚至連步行路線都提前規劃好了。\n"
            + "她昨天晚上花了將近一個小時準備這份計劃。\n"
            + "現在，所有計劃都被窗外的霧氣取消了。\n"
            + "「我昨天明明看過天氣預報。」\n"
            + "白龍娘坐在對麵，慢慢攪動着杯子裡的咖啡。\n"
            + "「嗯。」\n"
            + "「天氣預報說今天可能有霧。」\n"
            + "「嗯。」\n"
            + "「它說的是可能。」\n"
            + "「現在已經不是可能了。」\n"
            + "哈基米抬頭看她。\n"
            + "「前輩，妳是不是覺得這樣很好笑？」\n"
            + "白龍娘想了一下。\n"
            + "「沒有。」\n"
            + "「那妳為什麼一直在笑？」\n"
            + "「因為妳剛才已經看那張清單十分鐘了。」\n"
            + "哈基米低頭看了一眼自己的採購計劃。\n"
            + "「我只是在考慮有沒有其他解決辦法。」\n"
            + "坐在旁邊的訓練員翻過報纸。\n"
            + "「如果妳打算游過去，我建議先放棄。」\n"
            + "「我沒有那麼不理智。」\n"
            + "「那就好。」\n"
            + "「我可以等霧散。」\n"
            + "訓練員看了一眼窗外。\n"
            + "「氣象部門說，最快也要傍晚。」\n"
            + "哈基米沒有說話。\n"
            + "她重新將清單折好，放進口袋。\n"
            + "餐廳另一端，鯨魚娘正安靜地吃着白米飯。\n"
            + "她似乎完全沒有受到靠岸計劃取消的影響。\n"
            + "察覺到幾個人的視線，她抬起頭。\n"
            + "「哦鯨鯨。」\n"
            + "隨後繼續吃飯。\n"
            + "白龍娘看着她，忽然覺得這才是最理想的休假狀態。\n"
            + "不用規劃路線，不用考慮天氣，也不用提前預約。\n"
            + "只要有一碗白米飯，似乎就足夠了。\n"
            + "「我決定了。」\n"
            + "哈基米忽然站起來。\n"
            + "訓練員放下報纸。\n"
            + "「又怎麼了？」\n"
            + "「等霧散以後，我們一定要上岸。」\n"
            + "白龍娘看了一眼牆上的時鐘。\n"
            + "「可是霧散以後，可能已經很晚了。」\n"
            + "「那就晚一點回來。」\n"
            + "「港口有最後一班接駁船。」\n"
            + "「幾點？」\n"
            + "「晚上七點二十分。」\n"
            + "哈基米沉默了兩秒。\n"
            + "隨後，她重新打開清單。\n"
            + "「足夠了。」\n"
            + "白龍娘沒有問她為什麼這麼有信心。\n"
            + "她只是覺得，今天的休假大概不會太平靜。\n"
            + "第一章：最後一班船\n"
            + "下午四點四十分。\n"
            + "廣播再次響起。\n"
            + "「通知：港口能見度已恢複至通行標準。經確認，靠岸條件符合要求。臨時岸上休整時間為十七時三十分至十九時十分，請相關人員注意返航時間。」\n"
            + "餐廳裡，哈基米幾乎立刻從椅子上站了起來。\n"
            + "「可以上岸了！」\n"
            + "她的聲音比廣播還響。\n"
            + "白龍娘正在收拾自己的書。\n"
            + "「聽見了。」\n"
            + "「前輩，我們走！」\n"
            + "「現在？」\n"
            + "「當然！」\n"
            + "訓練員看了一眼時間。\n"
            + "距離接駁船最後一次離港，只剩下兩個多小時。\n"
            + "「妳那份採購清單呢？」\n"
            + "哈基米從口袋裡拿出來。\n"
            + "「早就準備好了。」\n"
            + "他接過來看了一遍。\n"
            + "沉默幾秒後，又遞了回去。\n"
            + "「妳確定我們只有兩個小時？」\n"
            + "「確定。」\n"
            + "「那為什麼這裡有六個地點？」\n"
            + "「其中兩個是備選。」\n"
            + "「另外四個呢？」\n"
            + "「必須去。」\n"
            + "白龍娘探頭看了一眼。\n"
            + "「還有一傢咖啡馆。」\n"
            + "哈基米解釋道：\n"
            + "「那是因為如果走累了，需要休息。」\n"
            + "「舊書店呢？」\n"
            + "「文化活動。」\n"
            + "「海邊長廊呢？」\n"
            + "「風景活動。」\n"
            + "「炸雞店呢？」\n"
            + "哈基米露出一個理所當然的表情。\n"
            + "「那當然是主要任務。」\n"
            + "訓練員重新看了一遍清單。\n"
            + "「我們只有兩個小時，應該不能把所有地方都去一遍。」\n"
            + "哈基米有些不服氣。\n"
            + "「怎麼可能？我已經計算過步行時間了。」\n"
            + "「沒有算上排隊時間。」\n"
            + "「……」\n"
            + "「也沒有算上迷路。」\n"
            + "「我們不會迷路！」\n"
            + "白龍娘默默地將書收進包裡。\n"
            + "她沒有提醒哈基米，地圖上有一條街已經因為施工而關閉了。\n"
            + "她覺得，最好還是讓她自己發現。\n"
            + "第二章：港口市場的意外\n"
            + "霧汐港的街道比早晨想象中熱鬧。\n"
            + "浓霧散去後，許多原本取消活動的商鋪重新打開了門。沿街的遮阳棚收了起來，阳光落在潮湿的石板路上，空氣裡混雜着海水、麵包和剛出鍋的食物香味。\n"
            + "哈基米走在最前麵。\n"
            + "她手裡拿着地圖，步伐很快。\n"
            + "訓練員跟在後麵。\n"
            + "白龍娘偶爾停下來看看路邊的舊招牌。\n"
            + "鯨魚娘則安靜地跟着隊伍。\n"
            + "沒過多久，哈基米終於找到了地圖上標註的炸雞店。\n"
            + "然而，店門口已經排起了長隊。\n"
            + "她停下腳步。\n"
            + "「沒關係。」\n"
            + "白龍娘走到她旁邊。\n"
            + "「妳確定？」\n"
            + "「當然。我已經預留了十五分鐘。」\n"
            + "訓練員看了一眼隊伍。\n"
            + "「十五分鐘恐怕不夠。」\n"
            + "「那就二十分鐘。」\n"
            + "「妳不是還要去舊書店嗎？」\n"
            + "哈基米沒有回答。\n"
            + "她盯着前麵的人群，像是在判斷一場尚未開始的戰鬥究竟有沒有勝算。\n"
            + "最終，他們還是排進了隊伍。\n"
            + "等待的時候，哈基米不斷回頭看表。\n"
            + "白龍娘站在街邊，目光落在一傢很小的舊唱片店上。\n"
            + "橱窗裡擺着一些已經泛黄的唱片封套。\n"
            + "她看了一會兒，沒有進去。\n"
            + "訓練員注意到了她的視線。\n"
            + "「喜欢？」\n"
            + "「只是看看。」\n"
            + "「以前买過？」\n"
            + "白龍娘想了一下。\n"
            + "「很久以前。」\n"
            + "哈基米終於买到了雞腿。\n"
            + "她把纸袋抱在懷裡，臉上的表情像是完成了某種重大成就。\n"
            + "「好了。」\n"
            + "白龍娘看了一眼時間。\n"
            + "「恭喜。」\n"
            + "「謝謝。」\n"
            + "「現在只剩下一個小時零五分鐘。」\n"
            + "哈基米立刻意識到了什麼。\n"
            + "她低頭看向地圖。\n"
            + "舊書店還在另一條街。\n"
            + "海邊長廊也沒有去。\n"
            + "咖啡馆更是連門都沒有經過。\n"
            + "「我們先去舊書店！」\n"
            + "訓練員看着她。\n"
            + "「妳確定不吃雞腿？」\n"
            + "「回來的時候吃！」\n"
            + "白龍娘點點頭。\n"
            + "「希望它能堅持到那個時候。」\n"
            + "哈基米抱緊纸袋。\n"
            + "「它會的。」\n"
            + "第三章：那傢舊書店\n"
            + "舊書店位於港口老城區的一條窄巷裡。\n"
            + "與外麵熱鬧的街道不同，這裡很安靜。\n"
            + "街兩側的房屋大多已經有些年頭，牆麵被海風吹得發白，窗臺上擺着幾盆不知名的植物。\n"
            + "白龍娘走得比剛才慢了一些。\n"
            + "哈基米注意到了。\n"
            + "「前輩，妳以前來過這裡？」\n"
            + "「嗯。」\n"
            + "「很久以前？」\n"
            + "「很久以前。」\n"
            + "「和誰一起來的？」\n"
            + "白龍娘沒有馬上回答。\n"
            + "她看着巷子尽頭的那塊舊招牌。\n"
            + "招牌還在。\n"
            + "只是顏色比記憶裡淡了許多。\n"
            + "「以前有一傢書店在這裡。」\n"
            + "哈基米順着她的視線望過去。\n"
            + "「就是那裡？」\n"
            + "白龍娘點頭。\n"
            + "不過，他們走近之後才發現，原來的書店已經不再經營。\n"
            + "木門上貼着一張新的告示。\n"
            + "店鋪已經轉讓。\n"
            + "原本的招牌還掛在上麵，卻被重新粉刷過，旁邊多了一傢經營舊物與文具的小店。\n"
            + "白龍娘站在門口。\n"
            + "沒有說話。\n"
            + "訓練員看了一眼她的表情。\n"
            + "「沒找到？」\n"
            + "「找到了。」\n"
            + "「可是已經……」\n"
            + "「嗯。」\n"
            + "她輕輕笑了一下。\n"
            + "「只是和以前不太一樣。」\n"
            + "哈基米看着那張告示。\n"
            + "原本準備好的安慰似乎有些多餘。\n"
            + "她想了想，伸手推開旁邊那傢小店的門。\n"
            + "「那我們進去看看吧。」\n"
            + "店裡很安靜。\n"
            + "老板正在柜臺後整理書籍。\n"
            + "架子上擺滿了舊書、明信片和一些零碎的文具。\n"
            + "白龍娘慢慢走過去。\n"
            + "她沒有尋找什麼特別的東西，只是隨意翻閱着幾本書。\n"
            + "最後，她在靠近窗邊的架子上找到了一本舊詩集。\n"
            + "封麵有些磨損。\n"
            + "書頁邊緣微微發黄。\n"
            + "她翻開扉頁。\n"
            + "裡麵沒有署名，只有一行很淡的铅筆字：\n"
            + "「海霧散去的時候，記得再回來看看。」\n"
            + "白龍娘看了很久。\n"
            + "哈基米走過來。\n"
            + "「喜欢這本嗎？」\n"
            + "「嗯。」\n"
            + "「那就买下來吧。」\n"
            + "白龍娘將書合上。\n"
            + "「好。」\n"
            + "她走到柜臺前付了钱。\n"
            + "走出小店時，訓練員看了一眼她手裡的書。\n"
            + "「找到了？」\n"
            + "白龍娘點點頭。\n"
            + "「雖然不是原來的那傢。」\n"
            + "哈基米把雞腿纸袋遞過去。\n"
            + "「那也算完成了。」\n"
            + "白龍娘接過來。\n"
            + "「謝謝。」\n"
            + "她沒有再看身後的舊招牌。\n"
            + "只是將那本書放進包裡，繼續向港口方向走去。\n"
            + "有些地方，確實已經回不到原來的樣子。\n"
            + "但這並不意味着，重新來到這裡就沒有意義。\n"
            + "第四章：失控的返航計劃\n"
            + "傍晚六點四十五分。\n"
            + "距離最後一班接駁船離港，只剩下三十五分鐘。\n"
            + "哈基米終於意識到，自己的採購計劃已經徹底失去了原有的參考價值。\n"
            + "「地圖不是這樣畫的……」\n"
            + "她站在一處岔路口。\n"
            + "麵前有兩條街道。\n"
            + "左邊通往港口廣場。\n"
            + "右邊通往沿岸長廊。\n"
            + "地圖上原本應該存在的近路，此刻被一道施工圍欄擋住了。\n"
            + "訓練員看了一眼地圖。\n"
            + "「走左邊。」\n"
            + "「可是右邊比較近。」\n"
            + "「右邊現在過不去。」\n"
            + "「那我們為什麼不從旁邊繞？」\n"
            + "白龍娘抬頭看了看路牌。\n"
            + "「因為旁邊是私人倉庫。」\n"
            + "哈基米沉默了。\n"
            + "她終於將地圖折起來。\n"
            + "「我宣佈，今天的導航計劃正式結束。」\n"
            + "訓練員看了她一眼。\n"
            + "「現在才宣佈？」\n"
            + "「我需要保留最後一點尊嚴。」\n"
            + "白龍娘笑出了聲。\n"
            + "他們沿着左邊的街道繼續前進。\n"
            + "港口已經出現在遠處。\n"
            + "海麵上，接駁船正在準備最後一次返航。\n"
            + "就在這時，哈基米忽然停下腳步。\n"
            + "「等等。」\n"
            + "她看向手裡的纸袋。\n"
            + "「我的雞腿。」\n"
            + "白龍娘也停了下來。\n"
            + "「怎麼了？」\n"
            + "「我一直抱着它。」\n"
            + "「然後呢？」\n"
            + "「我還沒吃。」\n"
            + "訓練員看了一眼時間。\n"
            + "「上船以後再吃。」\n"
            + "哈基米低頭看着纸袋。\n"
            + "似乎正在進行一場艰難的心理鬥爭。\n"
            + "鯨魚娘從旁邊走過。\n"
            + "她手裡拿着一小盒白米飯。\n"
            + "「哦鯨鯨。」\n"
            + "哈基米看了看她。\n"
            + "又看了看自己的雞腿。\n"
            + "「為什麼她可以這麼從容？」\n"
            + "白龍娘回答：\n"
            + "「因為她已經吃過飯了。」\n"
            + "哈基米沒有繼續爭論。\n"
            + "她加快腳步。\n"
            + "這一次，她終於沒有再偏離路線。\n"
            + "第五章：最後一班船\n"
            + "晚上七點零五分。\n"
            + "四個人終於抵達碼頭。\n"
            + "接駁船已經開始整理纜绳，船員正在檢查最後一批返航人員的登船情況。\n"
            + "哈基米走到棧桥前，長長地呼出一口氣。\n"
            + "「趕上了。」\n"
            + "訓練員看了一眼時間。\n"
            + "「還有十五分鐘。」\n"
            + "「這不重要。」\n"
            + "「什麼才重要？」\n"
            + "哈基米舉起纸袋。\n"
            + "「它還在。」\n"
            + "白龍娘忍不住笑了。\n"
            + "「妳今天最關心的事情，好像一直都是這個。」\n"
            + "「當然。」\n"
            + "哈基米終於咬了一口雞腿。\n"
            + "她滿足地閉上眼睛。\n"
            + "港口的夜風吹過來。\n"
            + "海麵上泛着細碎的燈光。\n"
            + "他們登上接駁船，找了靠窗的位置坐下。\n"
            + "鯨魚娘將白米飯放在桌麵上。\n"
            + "「哦鯨鯨。」\n"
            + "訓練員靠在椅背上，看着逐漸遠去的港口。\n"
            + "白龍娘則打開了剛买的那本舊詩集。\n"
            + "她沒有再去找那傢已經消失的舊書店。\n"
            + "但那本書，已經足夠了。\n"
            + "船緩緩離開碼頭。\n"
            + "遠處的燈塔亮起。\n"
            + "哈基米吃完雞腿，靠在座椅上。\n"
            + "「今天雖然有點混亂，但還是不錯的。」\n"
            + "白龍娘沒有抬頭。\n"
            + "「確實。」\n"
            + "「下次我們還來。」\n"
            + "「好。」\n"
            + "訓練員笑了笑。\n"
            + "「下次先確認天氣。」\n"
            + "哈基米認真地點頭。\n"
            + "「還有庫存。」\n"
            + "白龍娘終於合上了書。\n"
            + "「以及妳的地圖。」\n"
            + "哈基米看向她。\n"
            + "「前輩，妳今天是不是對我的計劃有什麼意見？」\n"
            + "「沒有。」\n"
            + "「真的？」\n"
            + "「嗯。」\n"
            + "「那妳為什麼笑？」\n"
            + "白龍娘沒有回答。\n"
            + "她將目光投向窗外。\n"
            + "霧已經完全散開了。\n"
            + "尾聲：回航之後\n"
            + "晚上九點半。\n"
            + "澄海號重新亮起了夜間燈光。\n"
            + "四個人陆續回到各自的房間。\n"
            + "哈基米把今天的採購清單放進抽屜。\n"
            + "那張纸已經被折出了許多痕跡，邊角甚至有些破損。\n"
            + "她看了一眼，決定不再重新整理。\n"
            + "至少今天不整理。\n"
            + "白龍娘坐在窗邊，將那本舊詩集放在桌上。\n"
            + "她重新翻開扉頁。\n"
            + "那行铅筆字仍然在那裡。\n"
            + "「海霧散去的時候，記得再回來看看。」\n"
            + "她輕輕笑了一下。\n"
            + "訓練員從走廊經過，看到她房間裡的燈還亮着，便停下來敲了敲門。\n"
            + "「還沒睡？」\n"
            + "「準備睡了。」\n"
            + "「今天怎麼樣？」\n"
            + "白龍娘想了一會兒。\n"
            + "「還不錯。」\n"
            + "「哈基米呢？」\n"
            + "「大概正在計劃下一次採購。」\n"
            + "訓練員笑了。\n"
            + "「那鯨魚娘呢？」\n"
            + "白龍娘看向餐廳的方向。\n"
            + "遠處傳來一聲熟悉的聲音。\n"
            + "「哦鯨鯨。」\n"
            + "她把書合上。\n"
            + "「應該正在吃白米飯。」\n"
            + "訓練員點點頭。\n"
            + "「那明天見。」\n"
            + "「明天見。」\n"
            + "走廊裡的燈漸漸暗下去。\n"
            + "窗外的海麵平靜而深遠。\n"
            + "白龍娘關掉房間的燈。\n"
            + "她想起今天的霧、港口、舊書店，還有那艘差一點就沒趕上的接駁船。\n"
            + "這些事情並沒有什麼特別的地方。\n"
            + "也沒有哪一件值得專門寫進重要的任務報告。\n"
            + "但她知道，自己會記得這一天。\n"
            + "很多年以後，當她再次看到霧汐港這個名字時，或許仍然會想起那張折得皺巴巴的採購清單。\n"
            + "想起哈基米抱着雞腿一路奔跑的樣子。\n"
            + "想起訓練員在船窗邊看着逐漸遠去的燈塔。\n"
            + "還有鯨魚娘那聲簡單的「哦鯨鯨」。\n"
            + "她忽然覺得，這樣就很好。\n"
            + "檔案附記\n"
            + "本篇為 LCL 第120號特別短篇。\n"
            + "故事發生於 MAGI V120 救援行動期間，以一次普通的港口休假為主線。\n"
            + "人物的真實歷史貢獻及工程記錄，另見對應開發檔案。\n"
            + "本篇為獨立文學創作，不構成實際開發與驗收報告。\n"
            + "不是所有值得記住的日子，都有值得慶祝的事情。\n"
            + "有時候，只是趕上了最後一班船，就已經足夠了。\n"
            + "——記錄結束——";
        TextView special120BodyTv = new TextView(activity);
        special120BodyTv.setText(formatStoryText(special120Body));
        special120BodyTv.setTextColor(Color.rgb(236, 230, 244));
        special120BodyTv.setTextSize(cs(isPortrait ? 12.0f : 11.2f));
        special120BodyTv.setLineSpacing(dp(d, 4.0f), 1f);
        special120BodyTv.setPadding(dp(d, 2), dp(d, 2), dp(d, 2), dp(d, 4));
        special120Inner.addView(special120BodyTv, new LinearLayout.LayoutParams(-1, -2));

        special120Scroll.setStoryScrollListener((top, viewHeight, contentHeight) -> {
            if (special120Expanded[0]) {
                sSpecial120ScrollY = Math.max(0, top);
            }
        });

        final Runnable refreshSpecial120Ui = () -> {
            if (special120Unlocked[0]) {
                special120Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(220, 20, 10, 24), COLOR_NERV_RED, dp(d, 7), Math.max(1.1f, 1.15f * d), false));
                special120TitleTv.setTextColor(COLOR_AMBER);
                special120SubTv.setTextColor(COLOR_AMBER_SOFT);
                ZhConverter.setText(special120StateTv, "🔓 ACCESS GRANTED" + (special120Expanded[0] ? " · 點擊收起" : " · 點擊展開閱讀"));
                special120StateTv.setTextColor(COLOR_GREEN);
                special120Chevron.setText(special120Expanded[0] ? "▴" : "▾");
                special120Chevron.setTextColor(COLOR_GREEN);
            } else {
                special120Card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(195, 20, 18, 28), Color.argb(140, 126, 118, 152), dp(d, 7), Math.max(1f, 1.0f * d), false));
                special120TitleTv.setTextColor(COLOR_MUTED);
                special120SubTv.setTextColor(COLOR_MUTED);
                special120StateTv.setText("🔒 本紀錄尚未解鎖。請先完整閱讀「非公開記錄 09」至底部。");
                special120StateTv.setTextColor(COLOR_MUTED);
                special120Chevron.setText("🔒");
                special120Chevron.setTextColor(COLOR_MUTED);
                special120Expanded[0] = false;
                special120BodyWrap.setVisibility(View.GONE);
            }
        };
        refreshSpecial120Ui.run();

        final Runnable unlockSpecial120 = () -> {
            if (special120Unlocked[0]) return;
            special120Unlocked[0] = true;
            MagiArchiveStore.setSpecial120Unlocked(activity, true);
            refreshSpecial120Ui.run();
            if (activity != null) {
                Toast.makeText(activity, ZhConverter.tr("ACCESS GRANTED · 特別記錄 120 已解鎖"), Toast.LENGTH_SHORT).show();
            }
        };

        log09Scroll.setStoryScrollListener((top, viewHeight, contentHeight) -> {
            if (log09Expanded[0]) {
                sLog09ScrollY = Math.max(0, top);
            }
            if (!special120Unlocked[0] && log09Expanded[0] && contentHeight > 0 && viewHeight > 0) {
                if (top + viewHeight >= contentHeight - dp(d, 48)) {
                    unlockSpecial120.run();
                }
            }
        });

        final Runnable updateSpecial120Height = () -> {
            special120Card.post(() -> {
                if (!special120Expanded[0]) return;
                ScrollView outer = findOuterScrollView(special120Card);
                int outerH = outer != null ? outer.getHeight() : 0;
                int hdrH = Math.max(special120Header.getHeight(), dp(d, 36));
                int chrome = hdrH
                        + special120Card.getPaddingTop() + special120Card.getPaddingBottom()
                        + dp(d, 34);
                int targetH = outerH > dp(d, 220)
                        ? Math.max(dp(d, 150), outerH - chrome)
                        : dp(d, 260);
                if (special120ScrollLp.height != targetH) {
                    special120ScrollLp.height = targetH;
                    special120Scroll.setLayoutParams(special120ScrollLp);
                }
            });
        };

        special120Header.setOnClickListener(v -> {
            if (!special120Unlocked[0]) {
                Toast.makeText(activity, ZhConverter.tr("請先展開並完整閱讀「非公開記錄 09」至底部"), Toast.LENGTH_SHORT).show();
                return;
            }
            special120Expanded[0] = !special120Expanded[0];
            sExpandedStory = special120Expanded[0] ? 13 : (sExpandedStory == 13 ? 0 : sExpandedStory);
            special120BodyWrap.setVisibility(special120Expanded[0] ? View.VISIBLE : View.GONE);
            refreshSpecial120Ui.run();
            if (special120Expanded[0]) {
                updateSpecial120Height.run();
                smoothScrollCardToTop(special120Card, d);
            }
        });

        // Restore expanded reading card after orientation switch or STORY RECORDS jump
        if (sExpandedStory == 1) {
            storyExpanded[0] = true;
            storyBodyWrap.setVisibility(View.VISIBLE);
            sSealedHint.setVisibility(View.GONE);
            sChevron.setText("▴");
            sizeStoryScroll.run();
            smoothScrollCardToTop(storyCard, d);
        } else if (sExpandedStory == 2 && unlocked[0]) {
            epilogueExpanded[0] = true;
            epiBodyWrap.setVisibility(View.VISIBLE);
            refreshEpiUi.run();
            smoothScrollCardToTop(epiCard, d);
        } else if (sExpandedStory == 3 && log02Unlocked[0]) {
            log02Expanded[0] = true;
            log02BodyWrap.setVisibility(View.VISIBLE);
            refreshLog02Ui.run();
            sizeLog02Scroll.run();
            smoothScrollCardToTop(log02Card, d);
        } else if (sExpandedStory == 4 && epi02Unlocked[0]) {
            epi02Expanded[0] = true;
            epi02BodyWrap.setVisibility(View.VISIBLE);
            refreshEpi02Ui.run();
            sizeEpi02Scroll.run();
            smoothScrollCardToTop(epi02Card, d);
        } else if (sExpandedStory == 5 && log03Unlocked[0]) {
            log03Expanded[0] = true;
            log03BodyWrap.setVisibility(View.VISIBLE);
            refreshLog03Ui.run();
            sizeLog03Scroll.run();
            smoothScrollCardToTop(log03Card, d);
        } else if (sExpandedStory == 6 && log04Unlocked[0]) {
            log04Expanded[0] = true;
            log04BodyWrap.setVisibility(View.VISIBLE);
            refreshLog04Ui.run();
            sizeLog04Scroll.run();
            smoothScrollCardToTop(log04Card, d);
        } else if (sExpandedStory == 7 && log05Unlocked[0]) {
            log05Expanded[0] = true;
            log05BodyWrap.setVisibility(View.VISIBLE);
            refreshlog05Ui.run();
            updatelog05Height.run();
            smoothScrollCardToTop(log05Card, d);
        } else if (sExpandedStory == 8 && log06Unlocked[0]) {
            log06Expanded[0] = true;
            log06BodyWrap.setVisibility(View.VISIBLE);
            refreshlog06Ui.run();
            updatelog06Height.run();
            smoothScrollCardToTop(log06Card, d);
        } else if (sExpandedStory == 9 && extra01Unlocked[0]) {
            extra01Expanded[0] = true;
            extra01BodyWrap.setVisibility(View.VISIBLE);
            refreshextra01Ui.run();
            updateextra01Height.run();
            smoothScrollCardToTop(extra01Card, d);
        } else if (sExpandedStory == 10 && log07Unlocked[0]) {
            log07Expanded[0] = true;
            log07BodyWrap.setVisibility(View.VISIBLE);
            refreshLog07Ui.run();
            updateLog07Height.run();
            smoothScrollCardToTop(log07Card, d);
            final int restoreY = sLog07ScrollY;
            if (restoreY > 0) {
                log07Scroll.postDelayed(() -> log07Scroll.scrollTo(0, restoreY), 120L);
            }
        } else if (sExpandedStory == 11 && log08Unlocked[0]) {
            log08Expanded[0] = true;
            log08BodyWrap.setVisibility(View.VISIBLE);
            refreshLog08Ui.run();
            updateLog08Height.run();
            smoothScrollCardToTop(log08Card, d);
            final int restoreY = sLog08ScrollY;
            if (restoreY > 0) {
                log08Scroll.postDelayed(() -> log08Scroll.scrollTo(0, restoreY), 120L);
            }
        } else if (sExpandedStory == 12 && log09Unlocked[0]) {
            log09Expanded[0] = true;
            log09BodyWrap.setVisibility(View.VISIBLE);
            refreshLog09Ui.run();
            updateLog09Height.run();
            smoothScrollCardToTop(log09Card, d);
            final int restoreY = sLog09ScrollY;
            if (restoreY > 0) {
                log09Scroll.postDelayed(() -> log09Scroll.scrollTo(0, restoreY), 120L);
            }
        } else if (sExpandedStory == 13 && special120Unlocked[0]) {
            special120Expanded[0] = true;
            special120BodyWrap.setVisibility(View.VISIBLE);
            refreshSpecial120Ui.run();
            updateSpecial120Height.run();
            smoothScrollCardToTop(special120Card, d);
            final int restoreY = sSpecial120ScrollY;
            if (restoreY > 0) {
                special120Scroll.postDelayed(() -> special120Scroll.scrollTo(0, restoreY), 120L);
            }
        }
    }

    private static String compactStoryParagraphs(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        String[] lines = raw.split("\n", -1);
        StringBuilder sb = new StringBuilder(raw.length());
        boolean lastWasEmpty = true;
        for (int i = 0; i < lines.length; i++) {
            String t = lines[i].trim();
            if (t.isEmpty()) {
                continue;
            }
            boolean isSectionHeader = t.startsWith("PROLOGUE")
                    || t.startsWith("INCIDENT ")
                    || t.startsWith("FINAL INCIDENT")
                    || t.startsWith("SCENE ")
                    || t.startsWith("EPILOGUE")
                    || t.startsWith("SYSTEM MESSAGE：")
                    || t.startsWith("NERV ARCHIVE NOTICE")
                    || t.startsWith("END OF ")
                    || t.startsWith("—— END OF ");
            if (!lastWasEmpty) {
                sb.append(isSectionHeader ? "\n\n" : "\n");
            }
            sb.append(lines[i]);
            lastWasEmpty = false;
        }
        return sb.toString();
    }

    private static CharSequence formatStoryText(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(raw);
        int start = 0;
        int len = raw.length();
        boolean inSystemBlock = false;
        while (start < len) {
            int nl = raw.indexOf('\n', start);
            int end = (nl == -1) ? len : nl;
            String line = raw.substring(start, end);
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                inSystemBlock = false;
            } else if (trimmed.startsWith("UNREGISTERED LOG") || trimmed.startsWith("未註冊記錄 ") || trimmed.startsWith("特別番外 //") || trimmed.startsWith("MAGI II｜") || trimmed.startsWith("PROLOGUE｜") || trimmed.startsWith("SCENE 0") || trimmed.startsWith("EPILOGUE｜") || trimmed.startsWith("EPILOGUE：") || trimmed.startsWith("EPILOGUE 02：") || trimmed.startsWith("EPILOGUE //") || trimmed.startsWith("PROLOGUE //") || trimmed.startsWith("SYSTEM MESSAGE：") || trimmed.startsWith("NERV ARCHIVE NOTICE：")) {
                inSystemBlock = false;
                sb.setSpan(new android.text.style.ForegroundColorSpan(COLOR_AMBER),
                        start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),
                        start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new android.text.style.RelativeSizeSpan(1.08f),
                        start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (trimmed.startsWith("INCIDENT ") || trimmed.startsWith("FINAL INCIDENT")) {
                inSystemBlock = false;
                sb.setSpan(new android.text.style.ForegroundColorSpan(COLOR_AMBER),
                        start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),
                        start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new android.text.style.RelativeSizeSpan(1.05f),
                        start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (trimmed.equals("SYSTEM MESSAGE：")) {
                inSystemBlock = true;
                sb.setSpan(new android.text.style.ForegroundColorSpan(COLOR_AMBER_SOFT),
                        start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),
                        start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (trimmed.startsWith("END OF UNREGISTERED LOG")
                    || trimmed.startsWith("—— END OF UNREGISTERED LOG")
                    || trimmed.startsWith("—— END OF SPECIAL SIDE STORY")
                    || trimmed.startsWith("END OF EPILOGUE")
                    || trimmed.startsWith("END OF RECORD.")
                    || trimmed.startsWith("THE NEXT SEQUENCE IS NOT YET READY.")
                    || trimmed.startsWith("PROJECT STATUS：FAILED。")
                    || trimmed.startsWith("MAGI BOOT SEQUENCE — REBUILD")
                    || trimmed.startsWith("NERV ARCHIVE NOTICE")
                    || trimmed.startsWith("會議時間：")
                    || trimmed.startsWith("特別備註：")) {
                inSystemBlock = false;
                sb.setSpan(new android.text.style.ForegroundColorSpan(COLOR_NERV_RED_SOFT),
                        start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),
                        start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (trimmed.startsWith("禁止刪除。")
                    || trimmed.startsWith("責任歸屬：")
                    || trimmed.startsWith("版本紀錄同步失敗")
                    || trimmed.startsWith("原修復方案未完全達成預期")
                    || trimmed.startsWith("秘密作戰已被訓練員識破")
                    || trimmed.startsWith("V47 至 V50 原修復方案未能解決問題")
                    || trimmed.startsWith("MAGI 系統不對此") || trimmed.startsWith("—— MAGI ARCHIVE MANAGEMENT") || trimmed.startsWith("特別聲明：")) {
                sb.setSpan(new android.text.style.ForegroundColorSpan(COLOR_NERV_RED_SOFT),
                        start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),
                        start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (inSystemBlock) {
                sb.setSpan(new android.text.style.ForegroundColorSpan(Color.rgb(186, 224, 212)),
                        start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (trimmed.startsWith("機密等級：")
                    || trimmed.startsWith("檔案狀態：")
                    || trimmed.startsWith("存取權限：")
                    || trimmed.startsWith("檔案等級：")
                    || trimmed.startsWith("解鎖條件：")
                    || trimmed.startsWith("NERV // MAGI DEVELOPMENT ARCHIVE")
                    || trimmed.startsWith("CLASSIFIED STORY FILE")) {
                sb.setSpan(new android.text.style.ForegroundColorSpan(COLOR_MUTED),
                        start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            start = (nl == -1) ? len : nl + 1;
        }
        return sb;
    }

    public static void applyDialogSystemBars(Window win, boolean showBars) {
        if (win == null) return;
        int clearFlags = WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION;
        if (showBars) {
            win.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN | clearFlags);
            if (Build.VERSION.SDK_INT >= 21) {
                win.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
                win.setStatusBarColor(EvaThemeViews.COLOR_BG_OLED);
                win.setNavigationBarColor(EvaThemeViews.COLOR_BG_OLED);
            }
            if (Build.VERSION.SDK_INT >= 29) {
                // Dialogs draw their own opaque/dark backdrop; disable auto contrast scrim
                // so OriginOS/Android 10+ portrait gesture navigation never paints a white strip.
                win.setNavigationBarContrastEnforced(false);
                win.setStatusBarContrastEnforced(false);
            }
            win.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
            if (Build.VERSION.SDK_INT >= 30) {
                android.view.WindowInsetsController ic = win.getInsetsController();
                if (ic != null) {
                    ic.setSystemBarsAppearance(0,
                            android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                    | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
                }
            }
        } else {
            win.clearFlags(clearFlags);
            win.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            if (Build.VERSION.SDK_INT >= 21) {
                win.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
                win.setStatusBarColor(EvaThemeViews.COLOR_BG_OLED);
                win.setNavigationBarColor(EvaThemeViews.COLOR_BG_OLED);
            }
            if (Build.VERSION.SDK_INT >= 29) {
                win.setNavigationBarContrastEnforced(false);
                win.setStatusBarContrastEnforced(false);
            }
            win.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    private static ScrollView findOuterScrollView(View v) {
        if (v == null) return null;
        android.view.ViewParent p = v.getParent();
        while (p != null) {
            if (p instanceof ScrollView && !(p instanceof StoryScrollView)) {
                return (ScrollView) p;
            }
            p = p.getParent();
        }
        return null;
    }

    private static void smoothScrollCardToTop(final View card, final float d) {
        if (card == null) return;
        card.post(() -> {
            ScrollView outer = findOuterScrollView(card);
            if (outer == null || outer.getChildCount() == 0) return;
            View contentRoot = outer.getChildAt(0);
            int y = 0;
            View cur = card;
            while (cur != null && cur != contentRoot) {
                y += cur.getTop();
                android.view.ViewParent cp = cur.getParent();
                cur = (cp instanceof View) ? (View) cp : null;
            }
            if (cur == contentRoot) {
                final int targetY = Math.max(0, y - dp(d, 4));
                outer.smoothScrollTo(0, targetY);
                outer.postDelayed(() -> outer.smoothScrollTo(0, targetY), 90L);
            }
        });
    }

    private static String safeText(String s) {
        return s == null ? "" : s;
    }

}
