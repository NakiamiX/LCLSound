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
import java.lang.ref.SoftReference;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import org.json.JSONObject;
import org.json.JSONArray;
import android.content.Context;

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
        t.setText(safeText(te.era));
        t.setTextColor(Color.WHITE);
        t.setTextSize(cs(10.6f));
        t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        t.setIncludeFontPadding(false);
        top.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        card.addView(top);

        String actorStr = safeText(te.actor);
        if (!actorStr.isEmpty()) {
            TextView contrib = new TextView(activity);
            contrib.setText(actorStr);
            contrib.setTextColor(COLOR_MUTED);
            contrib.setTextSize(cs(8.8f));
            contrib.setTypeface(Typeface.MONOSPACE);
            contrib.setIncludeFontPadding(false);
            contrib.setSingleLine(true);
            contrib.setEllipsize(android.text.TextUtils.TruncateAt.END);
            contrib.setPadding(0, dp(d, 2), 0, dp(d, 3));
            card.addView(contrib, new LinearLayout.LayoutParams(-1, -2));
        }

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

    private static final class StoryCardSpec {
        String id, title, subtitle, body, bodyPart2;
        String prefKey, unlocksPrefKey, lockedHint, unlockedHint, pendingHint;
        String noticeTag, notice, scrollSlot, style;
        String finalRemarkBadge, finalRemarkQuote, finalRemarkSign, finalRemarkFoot;
        boolean compact;
        int heightDp;
        String[][] tableRows;
    }

    private static SoftReference<List<StoryCardSpec>> sStoryRecordsCache = null;

    private static List<StoryCardSpec> loadStoryRecords(Context ctx) {
        if (sStoryRecordsCache != null) {
            List<StoryCardSpec> cached = sStoryRecordsCache.get();
            if (cached != null) return cached;
        }
        List<StoryCardSpec> list = new ArrayList<>();
        InputStream in = null;
        try {
            in = ctx.getAssets().open("story_records.json");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                bos.write(buf, 0, n);
            }
            JSONObject root = new JSONObject(new String(bos.toByteArray(), "UTF-8"));
            JSONArray arr = root.optJSONArray("stories");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    StoryCardSpec spec = new StoryCardSpec();
                    spec.id = o.optString("id", "");
                    spec.title = o.optString("title", "");
                    spec.subtitle = o.optString("subtitle", "");
                    spec.body = o.optString("body", "");
                    spec.bodyPart2 = o.optString("bodyPart2", "");
                    spec.prefKey = o.optString("prefKey", "");
                    spec.unlocksPrefKey = o.optString("unlocksPrefKey", "");
                    spec.lockedHint = o.optString("lockedHint", "");
                    spec.unlockedHint = o.optString("unlockedHint", "");
                    spec.pendingHint = o.optString("pendingHint", "");
                    spec.noticeTag = o.optString("noticeTag", "");
                    spec.notice = o.optString("notice", "");
                    spec.scrollSlot = o.optString("scrollSlot", "");
                    spec.style = o.optString("style", "standard");
                    spec.finalRemarkBadge = o.optString("finalRemarkBadge", "");
                    spec.finalRemarkQuote = o.optString("finalRemarkQuote", "");
                    spec.finalRemarkSign = o.optString("finalRemarkSign", "");
                    spec.finalRemarkFoot = o.optString("finalRemarkFoot", "");
                    spec.compact = o.optBoolean("compact", true);
                    spec.heightDp = o.optInt("heightDp", 260);
                    JSONArray tr = o.optJSONArray("tableRows");
                    if (tr != null && tr.length() > 0) {
                        spec.tableRows = new String[tr.length()][];
                        for (int r = 0; r < tr.length(); r++) {
                            JSONArray row = tr.optJSONArray(r);
                            if (row == null) {
                                spec.tableRows[r] = new String[0];
                                continue;
                            }
                            spec.tableRows[r] = new String[row.length()];
                            for (int c = 0; c < row.length(); c++) {
                                spec.tableRows[r][c] = row.optString(c, "");
                            }
                        }
                    }
                    list.add(spec);
                }
            }
            if (!list.isEmpty()) {
                sStoryRecordsCache = new SoftReference<>(list);
            }
        } catch (Throwable ignored) {
        } finally {
            if (in != null) {
                try { in.close(); } catch (Throwable ignored) {}
            }
        }
        return list;
    }

    private static int getSavedStoryScrollY(String slot) {
        if ("log07".equals(slot)) return sLog07ScrollY;
        if ("log08".equals(slot)) return sLog08ScrollY;
        if ("log09".equals(slot)) return sLog09ScrollY;
        if ("special120".equals(slot)) return sSpecial120ScrollY;
        return 0;
    }

    private static void saveStoryScrollY(String slot, int y) {
        if ("log07".equals(slot)) sLog07ScrollY = y;
        else if ("log08".equals(slot)) sLog08ScrollY = y;
        else if ("log09".equals(slot)) sLog09ScrollY = y;
        else if ("special120".equals(slot)) sSpecial120ScrollY = y;
    }

    private static void addClassifiedAndEpilogueCards(final Activity activity, final float d,
                                                      final LinearLayout parent,
                                                      final boolean isPortrait,
                                                      final Dialog dlg) {
        final List<StoryCardSpec> specs = loadStoryRecords(activity);
        if (specs.isEmpty()) return;
        final List<Runnable> refreshers = new ArrayList<>(specs.size());
        final List<boolean[]> unlockedStates = new ArrayList<>(specs.size());
        for (int i = 0; i < specs.size(); i++) {
            final StoryCardSpec sp = specs.get(i);
            final boolean isOpen = sp.prefKey.isEmpty() || MagiArchiveStore.isStoryUnlocked(activity, sp.prefKey);
            unlockedStates.add(new boolean[]{isOpen});
            refreshers.add(null);
        }
        for (int i = 0; i < specs.size(); i++) {
            final int idx = i;
            final StoryCardSpec sp = specs.get(i);
            final boolean[] unlocked = unlockedStates.get(i);
            final boolean[] expanded = {false};
            final boolean isAlert = "alert".equals(sp.style);
            final boolean isAmber = "amber".equals(sp.style);

            final LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
            cardLp.topMargin = 0;
            cardLp.bottomMargin = dp(d, 10);
            parent.addView(card, cardLp);

            final LinearLayout header = new LinearLayout(activity);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(Gravity.CENTER_VERTICAL);
            card.addView(header, new LinearLayout.LayoutParams(-1, -2));

            LinearLayout titleCol = new LinearLayout(activity);
            titleCol.setOrientation(LinearLayout.VERTICAL);
            final TextView titleTv = new TextView(activity);
            titleTv.setText(sp.title);
            titleTv.setTextSize(cs(10.8f));
            titleTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            titleTv.setTextColor(isAlert ? COLOR_NERV_RED_SOFT : COLOR_TEXT);
            titleCol.addView(titleTv, new LinearLayout.LayoutParams(-1, -2));

            if (!sp.subtitle.isEmpty()) {
                TextView subTv = new TextView(activity);
                subTv.setText(sp.subtitle);
                subTv.setTextSize(cs(isAlert ? 9.6f : 8.4f));
                subTv.setTypeface(Typeface.MONOSPACE, isAlert ? Typeface.BOLD : Typeface.NORMAL);
                subTv.setTextColor(isAlert ? Color.WHITE : COLOR_AMBER_SOFT);
                subTv.setPadding(0, dp(d, 1), 0, 0);
                titleCol.addView(subTv, new LinearLayout.LayoutParams(-1, -2));
            }

            final TextView stateTv = new TextView(activity);
            stateTv.setTextSize(cs(8.9f));
            stateTv.setTypeface(Typeface.MONOSPACE);
            stateTv.setPadding(0, dp(d, 2), 0, 0);
            titleCol.addView(stateTv, new LinearLayout.LayoutParams(-1, -2));
            header.addView(titleCol, new LinearLayout.LayoutParams(0, -2, 1f));

            final TextView chevron = new TextView(activity);
            chevron.setTextSize(cs(11.8f));
            chevron.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            chevron.setPadding(dp(d, 8), 0, dp(d, 2), 0);
            header.addView(chevron, new LinearLayout.LayoutParams(-2, -2));

            final LinearLayout bodyWrap = new LinearLayout(activity);
            bodyWrap.setOrientation(LinearLayout.VERTICAL);
            bodyWrap.setVisibility(View.GONE);
            card.addView(bodyWrap, new LinearLayout.LayoutParams(-1, -2));

            View div = new View(activity);
            div.setBackgroundColor(isAmber
                    ? Color.argb(175, 255, 174, 48)
                    : Color.argb(175, 224, 58, 70));
            LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1)));
            divLp.topMargin = dp(d, 6);
            divLp.bottomMargin = dp(d, 6);
            bodyWrap.addView(div, divLp);

            final StoryScrollView scroll = new StoryScrollView(activity);
            scroll.setFillViewport(false);
            scroll.setVerticalScrollBarEnabled(true);
            bodyWrap.addView(scroll, new LinearLayout.LayoutParams(-1, dp(d, sp.heightDp)));

            LinearLayout inner = new LinearLayout(activity);
            inner.setOrientation(LinearLayout.VERTICAL);
            inner.setPadding(dp(d, 2), dp(d, 2), dp(d, 4), dp(d, 10));
            scroll.addView(inner, new ScrollView.LayoutParams(-1, -2));

            String bodyRaw = sp.compact ? compactStoryParagraphs(sp.body) : sp.body;
            TextView bodyTv = new TextView(activity);
            bodyTv.setText(formatStoryText(bodyRaw));
            bodyTv.setTextColor(isAmber ? Color.rgb(236, 230, 244) : (isAlert ? COLOR_TEXT : Color.rgb(228, 220, 240)));
            bodyTv.setTextSize(cs(isPortrait ? 11.4f : 10.6f));
            bodyTv.setLineSpacing(dp(d, 3.8f), 1f);
            bodyTv.setPadding(dp(d, 2), dp(d, 2), dp(d, 2), dp(d, 4));
            inner.addView(bodyTv, new LinearLayout.LayoutParams(-1, -2));

            if (sp.tableRows != null && sp.tableRows.length > 0) {
                TableLayout tbl = new TableLayout(activity);
                tbl.setStretchAllColumns(true);
                tbl.setShrinkAllColumns(true);
                tbl.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(215, 22, 14, 34), Color.argb(165, 255, 174, 48), dp(d, 5), Math.max(1f, 1.0f * d), false));
                tbl.setPadding(dp(d, 6), dp(d, 5), dp(d, 6), dp(d, 5));
                LinearLayout.LayoutParams tblLp = new LinearLayout.LayoutParams(-1, -2);
                tblLp.topMargin = dp(d, 6);
                tblLp.bottomMargin = dp(d, 8);
                for (int r = 0; r < sp.tableRows.length; r++) {
                    String[] cols = sp.tableRows[r];
                    if (cols == null || cols.length < 2) continue;
                    boolean isHdr = (r == 0);
                    if (!isHdr) {
                        View rowLine = new View(activity);
                        rowLine.setBackgroundColor(Color.argb(55, 255, 174, 48));
                        tbl.addView(rowLine, new TableLayout.LayoutParams(-1, Math.max(1, dp(d, 0.7f))));
                    }
                    TableRow tr = new TableRow(activity);
                    TextView c0 = new TextView(activity);
                    c0.setText(cols[0]);
                    c0.setTextColor(isHdr ? COLOR_AMBER : COLOR_GREEN);
                    c0.setTextSize(cs(isPortrait ? 10.6f : 10.0f));
                    c0.setTypeface(Typeface.MONOSPACE, isHdr ? Typeface.BOLD : Typeface.NORMAL);
                    c0.setPadding(dp(d, 4), dp(d, 4), dp(d, 8), dp(d, 4));
                    tr.addView(c0, new TableRow.LayoutParams(0, -2, 0.34f));

                    TextView c1 = new TextView(activity);
                    c1.setText(cols[1]);
                    c1.setTextColor(isHdr ? COLOR_AMBER : Color.rgb(236, 230, 244));
                    c1.setTextSize(cs(isPortrait ? 10.6f : 10.0f));
                    c1.setTypeface(isHdr ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                    c1.setPadding(dp(d, 4), dp(d, 4), dp(d, 4), dp(d, 4));
                    tr.addView(c1, new TableRow.LayoutParams(0, -2, 0.66f));
                    tbl.addView(tr, new TableLayout.LayoutParams(-1, -2));
                }
                inner.addView(tbl, tblLp);
            }

            if (!sp.bodyPart2.isEmpty()) {
                TextView part2Tv = new TextView(activity);
                part2Tv.setText(formatStoryText(sp.compact ? compactStoryParagraphs(sp.bodyPart2) : sp.bodyPart2));
                part2Tv.setTextColor(Color.rgb(236, 230, 244));
                part2Tv.setTextSize(cs(isPortrait ? 11.4f : 10.6f));
                part2Tv.setLineSpacing(dp(d, 3.8f), 1f);
                part2Tv.setPadding(dp(d, 2), dp(d, 2), dp(d, 2), dp(d, 4));
                inner.addView(part2Tv, new LinearLayout.LayoutParams(-1, -2));
            }

            if (!sp.notice.isEmpty()) {
                LinearLayout noticeBox = new LinearLayout(activity);
                noticeBox.setOrientation(LinearLayout.VERTICAL);
                noticeBox.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(215, 34, 12, 18), COLOR_NERV_RED, dp(d, 6), Math.max(1f, 1.1f * d), false));
                noticeBox.setPadding(dp(d, 10), dp(d, 8), dp(d, 10), dp(d, 8));
                LinearLayout.LayoutParams nLp = new LinearLayout.LayoutParams(-1, -2);
                nLp.topMargin = dp(d, 10);
                if (!sp.noticeTag.isEmpty()) {
                    TextView nTag = new TextView(activity);
                    nTag.setText(sp.noticeTag);
                    nTag.setTextColor(COLOR_NERV_RED_SOFT);
                    nTag.setTextSize(cs(9.0f));
                    nTag.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                    nTag.setPadding(0, 0, 0, dp(d, 4));
                    noticeBox.addView(nTag, new LinearLayout.LayoutParams(-1, -2));
                }
                TextView nBody = new TextView(activity);
                nBody.setText(formatStoryText(compactStoryParagraphs(sp.notice)));
                nBody.setTextColor(Color.rgb(255, 210, 214));
                nBody.setTextSize(cs(10.0f));
                nBody.setLineSpacing(dp(d, 3.0f), 1f);
                noticeBox.addView(nBody, new LinearLayout.LayoutParams(-1, -2));
                inner.addView(noticeBox, nLp);
            }

            if (!sp.finalRemarkQuote.isEmpty()) {
                LinearLayout finalBox = new LinearLayout(activity);
                finalBox.setOrientation(LinearLayout.VERTICAL);
                finalBox.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(228, 36, 10, 16), COLOR_NERV_RED, dp(d, 7), Math.max(1.4f, 1.4f * d), false));
                finalBox.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));
                LinearLayout.LayoutParams fbLp = new LinearLayout.LayoutParams(-1, -2);
                fbLp.topMargin = dp(d, 12);
                if (!sp.finalRemarkBadge.isEmpty()) {
                    TextView fBadge = new TextView(activity);
                    fBadge.setText(sp.finalRemarkBadge);
                    fBadge.setTextColor(Color.rgb(255, 198, 202));
                    fBadge.setTextSize(cs(8.6f));
                    fBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                    fBadge.setPadding(dp(d, 6), dp(d, 2), dp(d, 6), dp(d, 2));
                    fBadge.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                            Color.argb(185, 118, 22, 34), COLOR_NERV_RED_SOFT, dp(d, 4), Math.max(1f, 0.9f * d), false));
                    finalBox.addView(fBadge, new LinearLayout.LayoutParams(-2, -2));
                }
                TextView fQuote = new TextView(activity);
                fQuote.setText(sp.finalRemarkQuote);
                fQuote.setTextColor(Color.rgb(255, 86, 98));
                fQuote.setTextSize(cs(13.2f));
                fQuote.setTypeface(Typeface.DEFAULT_BOLD);
                fQuote.setLineSpacing(dp(d, 4.0f), 1f);
                fQuote.setPadding(0, dp(d, 8), 0, dp(d, 8));
                finalBox.addView(fQuote, new LinearLayout.LayoutParams(-1, -2));
                View fDiv = new View(activity);
                fDiv.setBackgroundColor(COLOR_NERV_RED);
                finalBox.addView(fDiv, new LinearLayout.LayoutParams(-1, Math.max(1, dp(d, 1))));
                if (!sp.finalRemarkSign.isEmpty()) {
                    TextView fSign = new TextView(activity);
                    fSign.setText(sp.finalRemarkSign);
                    fSign.setTextColor(Color.rgb(255, 86, 98));
                    fSign.setTextSize(cs(10.5f));
                    fSign.setTypeface(Typeface.DEFAULT_BOLD);
                    fSign.setPadding(0, dp(d, 6), 0, dp(d, 2));
                    finalBox.addView(fSign, new LinearLayout.LayoutParams(-1, -2));
                }
                if (!sp.finalRemarkFoot.isEmpty()) {
                    TextView fFoot = new TextView(activity);
                    fFoot.setText(sp.finalRemarkFoot);
                    fFoot.setTextColor(COLOR_NERV_RED_SOFT);
                    fFoot.setTextSize(cs(8.5f));
                    fFoot.setTypeface(Typeface.MONOSPACE);
                    finalBox.addView(fFoot, new LinearLayout.LayoutParams(-1, -2));
                }
                inner.addView(finalBox, fbLp);
            }

            final TextView progressTv = isAlert ? new TextView(activity) : null;
            if (progressTv != null) {
                progressTv.setTextSize(cs(9.0f));
                progressTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                progressTv.setPadding(0, dp(d, 6), 0, 0);
                bodyWrap.addView(progressTv, new LinearLayout.LayoutParams(-1, -2));
            }

            final Runnable refresh = () -> {
                boolean open = unlocked[0];
                boolean nextUnlocked = !sp.unlocksPrefKey.isEmpty()
                        && MagiArchiveStore.isStoryUnlocked(activity, sp.unlocksPrefKey);
                if (isAlert) {
                    card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                            COLOR_ALERT_BG, Color.argb(195, 218, 52, 68), dp(d, 7), Math.max(1.1f, 1.15f * d), false));
                    stateTv.setText(sp.lockedHint);
                    stateTv.setTextColor(COLOR_MUTED);
                    chevron.setText(expanded[0] ? "▴" : "▾");
                    chevron.setTextColor(COLOR_NERV_RED_SOFT);
                    if (progressTv != null) {
                        progressTv.setText(nextUnlocked ? sp.unlockedHint : sp.pendingHint);
                        progressTv.setTextColor(nextUnlocked ? COLOR_GREEN : COLOR_AMBER_SOFT);
                    }
                } else if (open) {
                    int fill = isAmber ? Color.argb(214, 24, 18, 30) : Color.argb(210, 14, 28, 22);
                    int stroke = isAmber ? COLOR_AMBER : COLOR_GREEN;
                    card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                            fill, stroke, dp(d, 7), Math.max(1.1f, 1.15f * d), false));
                    ZhConverter.setText(stateTv, "🔓 ACCESS GRANTED" + (expanded[0] ? " · 點擊收起" : " · 點擊展開閱讀"));
                    stateTv.setTextColor(isAmber ? COLOR_AMBER : COLOR_GREEN);
                    chevron.setText(expanded[0] ? "▴" : "▾");
                    chevron.setTextColor(isAmber ? COLOR_AMBER : COLOR_GREEN);
                } else {
                    card.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                            Color.argb(195, 20, 16, 26), Color.argb(110, 130, 120, 148), dp(d, 7), Math.max(1f, 1f * d), false));
                    stateTv.setText(sp.lockedHint);
                    stateTv.setTextColor(COLOR_MUTED);
                    chevron.setText("🔒");
                    chevron.setTextColor(COLOR_MUTED);
                }
            };
            refreshers.set(idx, refresh);
            refresh.run();

            header.setOnClickListener(v -> {
                if (!unlocked[0]) {
                    Toast.makeText(activity, sp.lockedHint, Toast.LENGTH_SHORT).show();
                    return;
                }
                expanded[0] = !expanded[0];
                bodyWrap.setVisibility(expanded[0] ? View.VISIBLE : View.GONE);
                refresh.run();
                if (expanded[0]) {
                    if (!sp.scrollSlot.isEmpty()) {
                        final int restoreY = getSavedStoryScrollY(sp.scrollSlot);
                        if (restoreY > 0) {
                            scroll.postDelayed(() -> scroll.scrollTo(0, restoreY), 120L);
                        }
                    }
                    smoothScrollCardToTop(card, d);
                    if (!sp.unlocksPrefKey.isEmpty() && !MagiArchiveStore.isStoryUnlocked(activity, sp.unlocksPrefKey)) {
                        scroll.post(() -> {
                            View child = scroll.getChildCount() > 0 ? scroll.getChildAt(0) : null;
                            int contentH = child != null ? child.getHeight() : 0;
                            int viewH = scroll.getHeight();
                            if (contentH > 0 && viewH > 0 && viewH >= contentH - dp(d, 28)) {
                                if (!MagiArchiveStore.isStoryUnlocked(activity, sp.unlocksPrefKey)) {
                                    MagiArchiveStore.setStoryUnlocked(activity, sp.unlocksPrefKey, true);
                                    for (int j = 0; j < specs.size(); j++) {
                                        if (sp.unlocksPrefKey.equals(specs.get(j).prefKey)) {
                                            unlockedStates.get(j)[0] = true;
                                            Runnable r = refreshers.get(j);
                                            if (r != null) r.run();
                                        }
                                    }
                                    refresh.run();
                                    Toast.makeText(activity, "🔓 下一篇機密紀錄已解鎖", Toast.LENGTH_SHORT).show();
                                }
                            }
                        });
                    }
                }
            });

            scroll.setStoryScrollListener((scrollY, viewH, contentH) -> {
                if (!sp.scrollSlot.isEmpty() && expanded[0]) {
                    saveStoryScrollY(sp.scrollSlot, scrollY);
                }
                if (sp.unlocksPrefKey.isEmpty()) return;
                if (contentH > 0 && scrollY + viewH >= contentH - dp(d, 28)) {
                    if (!MagiArchiveStore.isStoryUnlocked(activity, sp.unlocksPrefKey)) {
                        MagiArchiveStore.setStoryUnlocked(activity, sp.unlocksPrefKey, true);
                        for (int j = 0; j < specs.size(); j++) {
                            if (sp.unlocksPrefKey.equals(specs.get(j).prefKey)) {
                                unlockedStates.get(j)[0] = true;
                                Runnable r = refreshers.get(j);
                                if (r != null) r.run();
                            }
                        }
                        refresh.run();
                        Toast.makeText(activity, "🔓 下一篇機密紀錄已解鎖", Toast.LENGTH_SHORT).show();
                    }
                }
            });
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
