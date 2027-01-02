package com.lclsound.player.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import com.lclsound.player.EvaThemeViews;
import com.lclsound.player.PlaybackPrefs;
import com.lclsound.player.ZhConverter;

import java.util.Locale;

/**
 * Builds the left slide-over Folder / Library drawer UI, matching the
 * PlaylistDrawerViewBuilder Result pattern.
 */
public final class FolderDrawerViewBuilder {
    public interface Host {
        Context getContext();
        int dp(int v);
        Button makeDrawerChamferButton(String text, boolean highlight, View.OnClickListener listener);
        void setDrawerChamferHighlight(Button b, boolean highlight);
        void addDrawerThemeRefresher(Runnable r);
        void refreshOptionGroup(Button[] btns, int selectedIdx);
        Drawable roundedBox(int color, int radiusPx);
        Button makeHexPillButton(String text, int fillColor, int strokeColor, View.OnClickListener click);
        int getUnitBtnFillColor(int alpha);
        int getUnitNeutralStrokeColor();
        void closeDrawer();
        void navigateUp();
        void runSongScan();
        void appendCurrentFolder();
        void confirmCurrentFolder();
        void onBrowserFilterChanged(String filterText);
        void onBrowserItemClicked(int pos);
        void showToast(String message);
    }

    public static final class Result {
        public FrameLayout drawerOverlay;
        public LinearLayout drawerPanel;
        public Button btnUpDir;
        public TextView breadcrumbView;
        public LinearLayout scanHudPanel;
        public View scanAccentBar;
        public View scanPulseDot;
        public TextView scanTitleView;
        public TextView scanCountView;
        public TextView storageStatusView;
        public EditText browserSearchInput;
        public Button browserClearFilterBtn;
        public ListView listView;
    }

    private final Host host;

    public FolderDrawerViewBuilder(Host host) {
        this.host = host;
    }

    public Result build() {
        final Context ctx = host.getContext();
        final Result res = new Result();

        res.drawerOverlay = new FrameLayout(ctx);
        res.drawerOverlay.setBackgroundColor(Color.argb(138, 4, 4, 10));
        res.drawerOverlay.setVisibility(View.GONE);
        res.drawerOverlay.setOnClickListener(v -> host.closeDrawer());

        res.drawerPanel = new LinearLayout(ctx);
        res.drawerPanel.setOrientation(LinearLayout.VERTICAL);
        res.drawerPanel.setBackgroundColor(Color.argb(190, 8, 9, 16));
        res.drawerPanel.setClickable(true);

        LinearLayout drawerHeader = new LinearLayout(ctx);
        drawerHeader.setOrientation(LinearLayout.HORIZONTAL);
        drawerHeader.setGravity(Gravity.CENTER_VERTICAL);
        drawerHeader.setBackgroundColor(Color.TRANSPARENT);
        drawerHeader.setClickable(true);
        drawerHeader.setPadding(host.dp(8), host.dp(8), host.dp(8), host.dp(8));

        res.btnUpDir = host.makeDrawerChamferButton("← 上層", false, v -> host.navigateUp());
        drawerHeader.addView(res.btnUpDir, new LinearLayout.LayoutParams(-2, host.dp(34)));

        res.breadcrumbView = new TextView(ctx);
        res.breadcrumbView.setText("/儲存根目錄");
        res.breadcrumbView.setTextColor(Color.WHITE);
        res.breadcrumbView.setTextSize(13);
        res.breadcrumbView.setSingleLine(true);
        res.breadcrumbView.setEllipsize(TextUtils.TruncateAt.START);
        res.breadcrumbView.setPadding(host.dp(8), 0, host.dp(8), 0);
        drawerHeader.addView(res.breadcrumbView, new LinearLayout.LayoutParams(0, -2, 1f));

        res.drawerPanel.addView(drawerHeader, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout drawerActions = new LinearLayout(ctx);
        drawerActions.setOrientation(LinearLayout.HORIZONTAL);
        drawerActions.setBackgroundColor(Color.TRANSPARENT);
        drawerActions.setPadding(host.dp(8), host.dp(6), host.dp(8), host.dp(6));

        final Button btnScanAll = host.makeDrawerChamferButton("全域檢索", false, v -> host.runSongScan());
        drawerActions.addView(btnScanAll, new LinearLayout.LayoutParams(0, host.dp(36), 1f));

        final Button btnAppendDir = host.makeDrawerChamferButton("+ 編入", false, v -> host.appendCurrentFolder());
        LinearLayout.LayoutParams appLp = new LinearLayout.LayoutParams(0, host.dp(36), 0.8f);
        appLp.setMargins(host.dp(6), 0, 0, 0);
        drawerActions.addView(btnAppendDir, appLp);

        final Button btnConfirmDir = host.makeDrawerChamferButton("載入序列", true, v -> host.confirmCurrentFolder());
        final Button btnUpDirRef = res.btnUpDir;
        host.addDrawerThemeRefresher(() -> {
            host.setDrawerChamferHighlight(btnUpDirRef, false);
            host.setDrawerChamferHighlight(btnScanAll, false);
            host.setDrawerChamferHighlight(btnAppendDir, false);
            host.setDrawerChamferHighlight(btnConfirmDir, true);
        });
        LinearLayout.LayoutParams confLp = new LinearLayout.LayoutParams(0, host.dp(36), 1f);
        confLp.setMargins(host.dp(6), 0, 0, 0);
        drawerActions.addView(btnConfirmDir, confLp);
        res.drawerPanel.addView(drawerActions, new LinearLayout.LayoutParams(-1, -2));

        // Compact inline duration filter right before scanning
        LinearLayout drawerDurRow = new LinearLayout(ctx);
        drawerDurRow.setOrientation(LinearLayout.HORIZONTAL);
        drawerDurRow.setGravity(Gravity.CENTER_VERTICAL);
        drawerDurRow.setBackgroundColor(Color.TRANSPARENT);
        drawerDurRow.setPadding(host.dp(8), host.dp(4), host.dp(8), host.dp(4));
        TextView durLbl = new TextView(ctx);
        durLbl.setText("濾除");
        durLbl.setTextColor(Color.rgb(168, 162, 198));
        durLbl.setTextSize(10.5f);
        durLbl.setPadding(0, 0, host.dp(6), 0);
        drawerDurRow.addView(durLbl, new LinearLayout.LayoutParams(-2, -2));
        final long[] dDurValues = {0L, 60_000L, 120_000L, 180_000L};
        final String[] dDurLabels = {"不過濾", "1分", "2分", "3分"};
        final Button[] dDurBtns = new Button[4];
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            dDurBtns[i] = new Button(ctx);
            dDurBtns[i].setText(dDurLabels[i]);
            dDurBtns[i].setTextSize(10f);
            dDurBtns[i].setSingleLine(true);
            dDurBtns[i].setPadding(0, 0, 0, 0);
            dDurBtns[i].setMinWidth(0);
            dDurBtns[i].setMinimumWidth(0);
            dDurBtns[i].setMinHeight(0);
            dDurBtns[i].setMinimumHeight(0);
            dDurBtns[i].setOnClickListener(v -> {
                PlaybackPrefs.setMinDurationMs(ctx, dDurValues[idx]);
                host.refreshOptionGroup(dDurBtns, idx);
                host.showToast(ZhConverter.tr("濾除閾值：" + dDurLabels[idx] + "（重掃生效）"));
            });
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, host.dp(26), 1f);
            if (i > 0) dlp.leftMargin = host.dp(5);
            drawerDurRow.addView(dDurBtns[i], dlp);
        }
        long initDur = PlaybackPrefs.getMinDurationMs(ctx);
        int initDurIdx = 2;
        for (int i = 0; i < dDurValues.length; i++) if (dDurValues[i] == initDur) initDurIdx = i;
        host.refreshOptionGroup(dDurBtns, initDurIdx);
        res.drawerPanel.addView(drawerDurRow, new LinearLayout.LayoutParams(-1, -2));

        res.scanHudPanel = new LinearLayout(ctx);
        res.scanHudPanel.setOrientation(LinearLayout.HORIZONTAL);
        res.scanHudPanel.setGravity(Gravity.CENTER_VERTICAL);
        res.scanHudPanel.setBackgroundColor(Color.argb(90, 0, 0, 0));
        res.scanHudPanel.setPadding(0, 0, host.dp(10), 0);

        res.scanAccentBar = new View(ctx);
        res.scanAccentBar.setBackgroundColor(Color.argb(140, 180, 185, 200));
        res.scanHudPanel.addView(res.scanAccentBar, new LinearLayout.LayoutParams(host.dp(3), -1));

        LinearLayout scanTextCol = new LinearLayout(ctx);
        scanTextCol.setOrientation(LinearLayout.VERTICAL);
        scanTextCol.setPadding(host.dp(9), host.dp(4), host.dp(4), host.dp(4));

        LinearLayout scanTopRow = new LinearLayout(ctx);
        scanTopRow.setOrientation(LinearLayout.HORIZONTAL);
        scanTopRow.setGravity(Gravity.CENTER_VERTICAL);

        res.scanPulseDot = new View(ctx);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(Color.rgb(112, 104, 140));
        res.scanPulseDot.setBackground(dotBg);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(host.dp(6), host.dp(6));
        dotLp.rightMargin = host.dp(6);
        scanTopRow.addView(res.scanPulseDot, dotLp);

        res.scanTitleView = new TextView(ctx);
        res.scanTitleView.setText("檔案庫待命");
        res.scanTitleView.setTextColor(Color.rgb(214, 206, 238));
        res.scanTitleView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        res.scanTitleView.setTextSize(9.5f);
        res.scanTitleView.setSingleLine(true);
        res.scanTitleView.setEllipsize(TextUtils.TruncateAt.END);
        scanTopRow.addView(res.scanTitleView, new LinearLayout.LayoutParams(0, -2, 1f));

        res.scanCountView = new TextView(ctx);
        res.scanCountView.setText("0000 曲");
        res.scanCountView.setTextColor(Color.rgb(176, 168, 204));
        res.scanCountView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        res.scanCountView.setTextSize(11.5f);
        res.scanCountView.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        res.scanCountView.setSingleLine(true);
        res.scanCountView.setMinimumWidth(host.dp(72));
        scanTopRow.addView(res.scanCountView, new LinearLayout.LayoutParams(host.dp(74), -2));

        scanTextCol.addView(scanTopRow, new LinearLayout.LayoutParams(-1, -2));

        res.storageStatusView = new TextView(ctx);
        res.storageStatusView.setText("當前扇區 // 就緒");
        res.storageStatusView.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        res.storageStatusView.setTypeface(Typeface.MONOSPACE);
        res.storageStatusView.setTextSize(9.5f);
        res.storageStatusView.setSingleLine(true);
        res.storageStatusView.setEllipsize(TextUtils.TruncateAt.END);
        res.storageStatusView.setPadding(0, host.dp(1), 0, 0);
        scanTextCol.addView(res.storageStatusView, new LinearLayout.LayoutParams(-1, -2));

        res.scanHudPanel.addView(scanTextCol, new LinearLayout.LayoutParams(0, -2, 1f));

        LinearLayout filterRow = new LinearLayout(ctx);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        filterRow.setGravity(Gravity.CENTER_VERTICAL);
        filterRow.setBackgroundColor(Color.TRANSPARENT);
        filterRow.setPadding(host.dp(8), host.dp(4), host.dp(8), host.dp(4));
        res.browserSearchInput = new EditText(ctx);
        res.browserSearchInput.setHint("檢索檔案關鍵詞…");
        res.browserSearchInput.setHintTextColor(Color.rgb(120, 114, 146));
        res.browserSearchInput.setTextColor(Color.WHITE);
        res.browserSearchInput.setTextSize(12);
        res.browserSearchInput.setSingleLine(true);
        res.browserSearchInput.setBackground(host.roundedBox(Color.rgb(20, 16, 36), host.dp(4)));
        res.browserSearchInput.setPadding(host.dp(8), host.dp(4), host.dp(8), host.dp(4));
        res.browserSearchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                host.onBrowserFilterChanged(s == null ? "" : s.toString().trim().toLowerCase(Locale.ROOT));
            }
        });
        filterRow.addView(res.browserSearchInput, new LinearLayout.LayoutParams(0, host.dp(30), 1f));
        res.browserClearFilterBtn = host.makeHexPillButton("×", host.getUnitBtnFillColor(150), host.getUnitNeutralStrokeColor(), v -> {
            res.browserSearchInput.setText("");
        });
        LinearLayout.LayoutParams cfLp = new LinearLayout.LayoutParams(host.dp(34), host.dp(30));
        cfLp.setMargins(host.dp(6), 0, 0, 0);
        filterRow.addView(res.browserClearFilterBtn, cfLp);
        res.drawerPanel.addView(filterRow, new LinearLayout.LayoutParams(-1, -2));

        res.drawerPanel.addView(res.scanHudPanel, new LinearLayout.LayoutParams(-1, -2));

        res.listView = new ListView(ctx);
        res.listView.setDividerHeight(1);
        res.listView.setTag(ZhConverter.TAG_NO_CONVERT);
        res.listView.setOnItemClickListener((parent, view, pos, id) -> host.onBrowserItemClicked(pos));
        res.drawerPanel.addView(res.listView, new LinearLayout.LayoutParams(-1, 0, 1f));

        res.drawerOverlay.setVisibility(View.GONE);
        return res;
    }
}
