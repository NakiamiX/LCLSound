package com.lclsound.player.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.lclsound.player.BuildConfig;
import com.lclsound.player.EvaThemeViews;
import com.lclsound.player.PlaybackPrefs;
import android.content.Intent;
import com.lclsound.player.PlayerService;
import com.lclsound.player.audio.EqPresetCurve;
import com.lclsound.player.audio.TransitionEnvelope;
import com.lclsound.player.PlayerService;
import com.lclsound.player.UiThemeSpec;
import com.lclsound.player.ZhConverter;

/**
 * View factory for the EVA / MAGI settings drawer overlay (V240).
 *
 * <p>All SECTOR 01–05 build code and the top "00 // 場景預設" preset row live here.
 * The builder never touches MainActivity fields directly: it communicates through the
 * explicit {@link Host} callback interface and registers collapse resetters / theme
 * refreshers on the existing {@link SettingsDrawerController}.</p>
 */
public final class SettingsDrawerViewBuilder {

    /** Boolean callback used by toggle rows. */
    public interface BoolCallback {
        void onChanged(boolean value);
    }

    /** Explicit host contract implemented by MainActivity. */
    public interface Host {
        Context getContext();

        int dp(int v);

        int dp(float v);

        float stText(float v);

        int getUnitAccentColor();

        int getUnitAccentSoftTextColor();

        int getUnitAccentStrokeColor();

        int getUnitNeutralStrokeColor();

        int getUnitBtnFillColor(int alpha);

        int getCurrentUiTheme();

        int getCurrentLyricOffsetMs();

        Button makeHexPillButton(String text, int fillColor, int strokeColor, View.OnClickListener click);

        Button makeDrawerChamferButton(String text, boolean highlight, View.OnClickListener listener);

        void setDrawerChamferHighlight(Button b, boolean highlight);

        void refreshOptionGroup(Button[] btns, int selectedIdx);

        void setSettingsPanel(LinearLayout panel);

        void setSettingsScroll(ScrollView scroll);

        void setSettingsOffsetRefresher(Runnable r);

        void setSettingsCoverModeRefresher(Runnable r);

        void setSleepHeadView(LinearLayout v);

        void setSleepHeadTitle(TextView v);

        void setSleepHeadSummary(TextView v);

        void setSleepStatusView(TextView v);

        void setSleepModeButtons(Button[] btns);

        void setBtnBatchLyrics(Button b);

        void setBatchLyricStatusView(TextView v);

        void setBtnViewLog(Button b);

        void setUpdateBaseVerName(String name);

        void setUpdateVerTitleView(TextView v);

        void setUpdateNewBadgeView(TextView v);

        void setUpdateBadgeImgView(ImageView v);

        void setUpdateBadgeLabelView(TextView v);

        LinearLayout getSleepHeadView();

        boolean isSleepModeOff();

        boolean isSleepPanelExpanded();

        void setSleepPanelExpanded(boolean expanded);

        void setLastSleepStyleBucket(int bucket);

        void updateSleepTimerUI();

        void onPresetClicked(VisualPreset preset, int idx, Button[] presetBtns);

        void onOrientationSelected(int idx, Button[] oriBtns);

        void onLanguageSelected(int idx, Button[] langBtns);

        void setShowStatusBarEnabled(boolean enabled);


        void setWakeBringToFrontEnabled(boolean enabled);

        void onUiThemeCardClicked(int themeId, UiThemeSpec spec, Runnable refreshUnitCards);

        void onRingStyleSelected(int idx, Button[] ringStyleBtns);

        void onAmbientStyleSelected(int idx, Button[] ambientBtns);

        void onCoverModeSelected(int idx, Button[] coverModeBtns);

        void onAtFieldStyleSelected(int idx, Button[] atBtns);

        void onSeekStyleSelected(int idx, Button[] seekBtns);

        void setAnimationsEnabledToggle(boolean enabled);

        void setAnimationsToggleSync(BoolCallback cb);

        boolean isLowResCarHeadUnit();

        void refreshActiveLyricStyle();

        void applyUiTheme();

        void refreshLyricTextSizes();

        void applyCombatAndEmergencyState();

        void adjustLyricOffset(int deltaMs);

        String formatOffsetLabel();

        void onBatchLyricsButtonClicked();

        void onClearLogButtonClicked();

        void sendSleepModeCommand(int mode);

        void showDeadSeaScrollsDialog();

        void onVersionFooterClicked();

        void handleTrioUpdateClick();

        void refreshSettingsUpdateFooter();

        void closeSettingsDrawer();

        void applyOrientationPreference();

        void applyUiLanguage();

        void applySystemBarsPreference();
    }

    private final Host host;
    private final SettingsDrawerController controller;

    public SettingsDrawerViewBuilder(Host host, SettingsDrawerController controller) {
        this.host = host;
        this.controller = controller;
    }

    public FrameLayout build() {
        final Context ctx = host.getContext();
        controller.clearCallbacks();

        FrameLayout overlay = new FrameLayout(ctx);
        overlay.setBackgroundColor(Color.argb(195, 4, 3, 10));
        overlay.setVisibility(View.GONE);
        overlay.setOnClickListener(v -> host.closeSettingsDrawer());

        LinearLayout panel = new LinearLayout(ctx);
        host.setSettingsPanel(panel);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(Color.argb(190, 8, 9, 16));
        panel.setClickable(true);

        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Color.TRANSPARENT);
        header.setClickable(true);
        header.setPadding(host.dp(14), host.dp(10), host.dp(10), host.dp(10));

        TextView title = new TextView(ctx);
        title.setText("⚙  NERV / MAGI 系統設定");
        title.setTextColor(host.getUnitAccentSoftTextColor());
        title.setTextSize(host.stText(15));
        title.setTypeface(null, Typeface.BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));

        Button btnClose = new Button(ctx);
        btnClose.setText("✕");
        btnClose.setTextColor(Color.rgb(214, 208, 236));
        btnClose.setTextSize(host.stText(13));
        btnClose.setPadding(host.dp(12), 0, host.dp(12), 0);
        btnClose.setMinWidth(0); btnClose.setMinimumWidth(0); btnClose.setMinHeight(0); btnClose.setMinimumHeight(0);
        btnClose.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                host.getUnitBtnFillColor(125), host.getUnitNeutralStrokeColor(), host.dp(6), host.dp(1.1f)));
        btnClose.setOnClickListener(v -> host.closeSettingsDrawer());
        header.addView(btnClose, new LinearLayout.LayoutParams(-2, host.dp(32)));
        panel.addView(header, new LinearLayout.LayoutParams(-1, -2));

        final TextView titleRef = title;
        final Button btnCloseRef = btnClose;
        controller.registerThemeRefresher(() -> {
            titleRef.setTextColor(host.getUnitAccentSoftTextColor());
            btnCloseRef.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                    host.getUnitBtnFillColor(125), host.getUnitNeutralStrokeColor(), host.dp(6), host.dp(1.1f)));
        });

        ScrollView scroll = new ScrollView(ctx);
        host.setSettingsScroll(scroll);
        LinearLayout body = new LinearLayout(ctx);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(host.dp(14), host.dp(8), host.dp(14), host.dp(16));

        // === V210 P2: One-Tap Curated Scene Presets (always visible at top) ===
        addSettingLabel(body, "00 // 場景預設");
        LinearLayout presetRow = new LinearLayout(ctx);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(-1, -2);
        prLp.bottomMargin = host.dp(10);
        final VisualPreset[] allPresets = VisualPreset.ALL;
        final Button[] presetBtns = new Button[allPresets.length];
        final Button[][] ringBtnsRef = new Button[1][];
        final Button[][] ambientBtnsRef = new Button[1][];
        final Button[][] atBtnsRef = new Button[1][];
        final Button[] seekBtnsRef = new Button[4];
        final BoolCallback[] syncAnimBtn = new BoolCallback[1];
        final BoolCallback[] syncNightBtn = new BoolCallback[1];
        final Runnable syncPresetHighlight = () -> {
            int matched = VisualPresetResolver.match(
                    PlaybackPrefs.getRingStyle(ctx),
                    PlaybackPrefs.isAmbientBlurEnabled(ctx), PlaybackPrefs.getAmbientStyle(ctx),
                    PlaybackPrefs.isAtFieldAutoDeployEnabled(ctx), PlaybackPrefs.getAtFieldStyle(ctx),
                    PlaybackPrefs.isAnimationsEnabled(ctx), PlaybackPrefs.isNightMode(ctx),
                    PlaybackPrefs.getSeekBarStyle(ctx));
            host.refreshOptionGroup(presetBtns, matched >= 0 && matched < allPresets.length ? matched : -1);
        };
        final Runnable syncSector2FromPrefs = () -> {
            if (ringBtnsRef[0] != null) {
                host.refreshOptionGroup(ringBtnsRef[0], PlaybackPrefs.getRingStyle(ctx));
            }
            if (ambientBtnsRef[0] != null) {
                int ambientIdx = PlaybackPrefs.isAmbientBlurEnabled(ctx)
                        ? (PlaybackPrefs.getAmbientStyle(ctx) + 1) : 0;
                host.refreshOptionGroup(ambientBtnsRef[0], ambientIdx);
            }
            if (atBtnsRef[0] != null) {
                int atIdx = PlaybackPrefs.isAtFieldAutoDeployEnabled(ctx)
                        ? (PlaybackPrefs.getAtFieldStyle(ctx) + 1) : 0;
                host.refreshOptionGroup(atBtnsRef[0], atIdx);
            }
            host.refreshOptionGroup(seekBtnsRef, PlaybackPrefs.getSeekBarStyle(ctx));
            if (syncAnimBtn[0] != null) {
                syncAnimBtn[0].onChanged(PlaybackPrefs.isAnimationsEnabled(ctx));
            }
            if (syncNightBtn[0] != null) {
                syncNightBtn[0].onChanged(PlaybackPrefs.isNightMode(ctx));
            }
        };
        for (int i = 0; i < allPresets.length; i++) {
            final VisualPreset preset = allPresets[i];
            final int idx = i;
            presetBtns[i] = host.makeHexPillButton(ZhConverter.tr(preset.label), Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                host.onPresetClicked(preset, idx, presetBtns);
                syncSector2FromPrefs.run();
                syncPresetHighlight.run();
            });
            presetBtns[i].setTextSize(host.stText(11f));
            presetBtns[i].setSingleLine(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, host.dp(38), 1f);
            if (i > 0) lp.setMargins(host.dp(6), 0, 0, 0);
            presetRow.addView(presetBtns[i], lp);
        }
        syncPresetHighlight.run();
        body.addView(presetRow, prLp);

        // === SECTION I: 系統與終端行為 ===
        LinearLayout sec1 = addCollapsibleSector(body, "SECTOR 01 // 系統與終端行為", SettingsDrawerController.sectorOneCountLabel(BuildConfig.HAS_CAR_LITE_MODE), false, Color.rgb(184, 168, 240));

        addSettingLabel(sec1, "01 // 畫面方向");
        LinearLayout oriRow = new LinearLayout(ctx);
        oriRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[] oriLabels = {"自律感應", "固定橫置", "固定縱置"};
        final Button[] oriBtns = new Button[3];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            oriBtns[i] = host.makeHexPillButton(oriLabels[i], Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                host.onOrientationSelected(idx, oriBtns);
            });
            oriBtns[i].setTextSize(host.stText(11));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, host.dp(36), 1f);
            if (i > 0) lp.setMargins(host.dp(6), 0, 0, 0);
            oriRow.addView(oriBtns[i], lp);
        }
        host.refreshOptionGroup(oriBtns, PlaybackPrefs.getOrientationMode(ctx));
        sec1.addView(oriRow, new LinearLayout.LayoutParams(-1, -2));

        addSettingLabel(sec1, "02 // 介面語言");
        LinearLayout langRow = new LinearLayout(ctx);
        langRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[] langLabels = {"繁體中文", "简体中文"};
        final Button[] langBtns = new Button[2];
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            langBtns[i] = host.makeHexPillButton(langLabels[i], host.getUnitBtnFillColor(125), host.getUnitNeutralStrokeColor(), v -> {
                host.onLanguageSelected(idx, langBtns);
            });
            langBtns[i].setTag(ZhConverter.TAG_NO_CONVERT);
            langBtns[i].setTextSize(host.stText(11f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, host.dp(34), 1f);
            if (i > 0) lp.leftMargin = host.dp(6);
            langRow.addView(langBtns[i], lp);
        }
        host.refreshOptionGroup(langBtns, PlaybackPrefs.isSimplifiedChinese(ctx) ? 1 : 0);
        controller.registerThemeRefresher(() -> host.refreshOptionGroup(langBtns, PlaybackPrefs.isSimplifiedChinese(ctx) ? 1 : 0));
        sec1.addView(langRow, new LinearLayout.LayoutParams(-1, -2));

        addSettingToggleRow(sec1, "03 // 外部狀態列",
                PlaybackPrefs.isShowStatusBar(ctx),
                enabled -> host.setShowStatusBarEnabled(enabled));

        if (BuildConfig.HAS_CAR_LITE_MODE) {
            addSettingToggleRow(sec1, "04 // 喚醒時自動拉回主介面",
                    PlaybackPrefs.isWakeBringToFront(ctx),
                    enabled -> host.setWakeBringToFrontEnabled(enabled));
        }

        // === SECTION II: 外觀與動力渲染 ===
        LinearLayout sec2 = addCollapsibleSector(body, "SECTOR 02 // 外觀與動力渲染", SettingsDrawerController.sectorTwoCountLabel(BuildConfig.HAS_CAR_LITE_MODE), false, Color.rgb(184, 168, 240));

        // 01-04: 核心外觀標籤組（純 pill 選項，高頻齊整）
        addSettingLabel(sec2, "01 // 機體配色");
        LinearLayout themeRow = new LinearLayout(ctx);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        final int[] themeOrder = UiThemeSpec.DISPLAY_ORDER;
        final LinearLayout[] unitCards = new LinearLayout[3];
        final TextView[] unitCodes = new TextView[3];
        final TextView[] unitNames = new TextView[3];
        final TextView[] unitBadges = new TextView[3];
        final Runnable refreshUnitCards = () -> {
            int activeId = PlaybackPrefs.getUiTheme(ctx);
            for (int k = 0; k < 3; k++) {
                UiThemeSpec s = UiThemeSpec.of(themeOrder[k]);
                boolean act = (s.id == activeId);
                int ac = s.primary;
                int fill = act
                        ? Color.argb(150, Color.red(ac) / 4, Color.green(ac) / 4, Color.blue(ac) / 4)
                        : Color.argb(115, 14, 16, 28);
                int stroke = act
                        ? Color.argb(230, Color.red(ac), Color.green(ac), Color.blue(ac))
                        : Color.argb(110, Color.red(ac) / 2 + 40, Color.green(ac) / 2 + 40, Color.blue(ac) / 2 + 40);
                unitCards[k].setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        fill, stroke, host.dp(7), host.dp(act ? 1.6f : 1.0f)));
                unitCodes[k].setTextColor(act ? Color.WHITE : Color.argb(185, 204, 210, 228));
                unitNames[k].setTextColor(act ? Color.WHITE : Color.argb(210, 220, 224, 238));
                String unitNum = (s.id == UiThemeSpec.ID_UNIT_00) ? "00" : (s.id == UiThemeSpec.ID_UNIT_02 ? "02" : "01");
                unitBadges[k].setText(act ? "ACTIVE" : unitNum);
                unitBadges[k].setTextColor(act ? Color.rgb(122, 244, 164) : ac);
                unitBadges[k].setBackground(act
                        ? new EvaThemeViews.ChamferButtonDrawable(Color.argb(140, 20, 88, 52), Color.argb(190, 76, 232, 134), host.dp(4), host.dp(0.8f))
                        : null);
            }
        };
        for (int i = 0; i < 3; i++) {
            final UiThemeSpec spec = UiThemeSpec.of(themeOrder[i]);
            final int themeId = spec.id;
            final String unitTag = (themeId == UiThemeSpec.ID_UNIT_00) ? "UNIT 00"
                    : (themeId == UiThemeSpec.ID_UNIT_02 ? "UNIT 02" : "UNIT 01");
            final String unitCn = (themeId == UiThemeSpec.ID_UNIT_00) ? "蒼藍"
                    : (themeId == UiThemeSpec.ID_UNIT_02 ? "紅蓮" : "懸浮");
            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(host.dp(9), host.dp(7), host.dp(9), host.dp(8));
            card.setClickable(true);
            card.setOnClickListener(v -> host.onUiThemeCardClicked(themeId, spec, refreshUnitCards));
            LinearLayout top = new LinearLayout(ctx);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            TextView tvCode = new TextView(ctx);
            tvCode.setTag(ZhConverter.TAG_NO_CONVERT);
            tvCode.setText(unitTag);
            tvCode.setTextSize(host.stText(9f));
            tvCode.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            top.addView(tvCode, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView tvBadge = new TextView(ctx);
            tvBadge.setTag(ZhConverter.TAG_NO_CONVERT);
            tvBadge.setTextSize(host.stText(7.5f));
            tvBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            tvBadge.setPadding(host.dp(4), host.dp(1), host.dp(4), host.dp(1));
            top.addView(tvBadge, new LinearLayout.LayoutParams(-2, -2));
            card.addView(top, new LinearLayout.LayoutParams(-1, -2));

            TextView tvName = new TextView(ctx);
            tvName.setText(ZhConverter.tr(unitCn));
            tvName.setTextSize(host.stText(13f));
            tvName.setTypeface(null, Typeface.BOLD);
            LinearLayout.LayoutParams nmLp = new LinearLayout.LayoutParams(-1, -2);
            nmLp.topMargin = host.dp(4);
            card.addView(tvName, nmLp);

            unitCards[i] = card;
            unitCodes[i] = tvCode;
            unitNames[i] = tvName;
            unitBadges[i] = tvBadge;

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.topMargin = host.dp(4);
            if (i > 0) lp.setMargins(host.dp(6), host.dp(4), 0, 0);
            themeRow.addView(card, lp);
        }
        refreshUnitCards.run();
        controller.registerThemeRefresher(refreshUnitCards);
        sec2.addView(themeRow, new LinearLayout.LayoutParams(-1, -2));

        // V200 streamlined SECTOR 02: removed redundant NERV badge & persistent EMERGENCY stripes
        {
            addSettingLabel(sec2, "02 // 唱片外圈與按鍵材質");
            LinearLayout ringStyleRow = new LinearLayout(ctx);
            ringStyleRow.setOrientation(LinearLayout.HORIZONTAL);
            ringStyleRow.setPadding(host.dp(2), 0, 0, host.dp(6));
            final String[] ringStyleLabels = {"經典機械", "液態玻璃", "懸浮光暈", "冷冽陶瓷"};
            final Button[] ringStyleBtns = new Button[4];
            ringBtnsRef[0] = ringStyleBtns;
            for (int i = 0; i < 4; i++) {
                final int idx = i;
                ringStyleBtns[i] = host.makeHexPillButton(ZhConverter.tr(ringStyleLabels[i]), Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                    host.onRingStyleSelected(idx, ringStyleBtns);
                    syncPresetHighlight.run();
                });
                ringStyleBtns[i].setTextSize(host.stText(10f));
                ringStyleBtns[i].setSingleLine(true);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, host.dp(32), 1f);
                if (i > 0) lp.setMargins(host.dp(5), 0, 0, 0);
                ringStyleRow.addView(ringStyleBtns[i], lp);
            }
            host.refreshOptionGroup(ringStyleBtns, PlaybackPrefs.getRingStyle(ctx));
            sec2.addView(ringStyleRow, new LinearLayout.LayoutParams(-1, -2));
        }

        // V200 merged 4-in-1 背景氛圍 (關閉 / 柔光 / 流光 / 網格)
        addSettingLabel(sec2, "03 // 背景氛圍");
        {
            LinearLayout ambientStyleRow = new LinearLayout(ctx);
            ambientStyleRow.setOrientation(LinearLayout.HORIZONTAL);
            final String[] ambientLabels = {"關閉", "柔光", "流光", "網格"};
            final Button[] ambientBtns = new Button[4];
            ambientBtnsRef[0] = ambientBtns;
            for (int i = 0; i < 4; i++) {
                final int idx = i;
                ambientBtns[i] = host.makeHexPillButton(ZhConverter.tr(ambientLabels[i]), Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                    host.onAmbientStyleSelected(idx, ambientBtns);
                    syncPresetHighlight.run();
                });
                ambientBtns[i].setTextSize(host.stText(10.5f));
                ambientBtns[i].setSingleLine(true);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, host.dp(34), 1f);
                if (i > 0) lp.setMargins(host.dp(5), 0, 0, 0);
                ambientStyleRow.addView(ambientBtns[i], lp);
            }
            int initAmbientIdx = PlaybackPrefs.isAmbientBlurEnabled(ctx)
                    ? (PlaybackPrefs.getAmbientStyle(ctx) + 1) : 0;
            host.refreshOptionGroup(ambientBtns, initAmbientIdx);
            sec2.addView(ambientStyleRow, new LinearLayout.LayoutParams(-1, -2));
        }

        TextView coverModeLbl = new TextView(ctx);
        coverModeLbl.setText("04 // 封面映像協議");
        coverModeLbl.setTextColor(Color.rgb(220, 214, 240));
        coverModeLbl.setTextSize(host.stText(11.5f));
        LinearLayout.LayoutParams cmLblLp = new LinearLayout.LayoutParams(-1, -2);
        cmLblLp.topMargin = host.dp(10);
        cmLblLp.bottomMargin = host.dp(6);
        sec2.addView(coverModeLbl, cmLblLp);

        LinearLayout coverModeRow = new LinearLayout(ctx);
        coverModeRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[] coverModeLabels = {"原始優先", "三機彩蛋", "NERV 強制"};
        final Button[] coverModeBtns = new Button[3];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            coverModeBtns[i] = host.makeHexPillButton(coverModeLabels[i], Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                host.onCoverModeSelected(idx, coverModeBtns);
            });
            coverModeBtns[i].setTextSize(host.stText(10.5f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, host.dp(34), 1f);
            if (i > 0) lp.setMargins(host.dp(5), 0, 0, 0);
            coverModeRow.addView(coverModeBtns[i], lp);
        }
        Runnable coverModeRefresher = () -> host.refreshOptionGroup(coverModeBtns, PlaybackPrefs.getCoverDisplayMode(ctx));
        host.setSettingsCoverModeRefresher(coverModeRefresher);
        coverModeRefresher.run();
        sec2.addView(coverModeRow, new LinearLayout.LayoutParams(-1, -2));

        // V200 merged 4-in-1 切歌 AT 力場 (關閉 / 絕對屏障 / 經典力場 / 撕裂突破)
        addSettingLabel(sec2, "05 // 切歌 AT 力場");
        {
            LinearLayout atStyleRow = new LinearLayout(ctx);
            atStyleRow.setOrientation(LinearLayout.HORIZONTAL);
            final String[] atLabels = {"關閉", "絕對屏障", "經典力場", "撕裂突破"};
            final Button[] atBtns = new Button[4];
            atBtnsRef[0] = atBtns;
            for (int i = 0; i < 4; i++) {
                final int idx = i;
                atBtns[i] = host.makeHexPillButton(ZhConverter.tr(atLabels[i]), Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                    host.onAtFieldStyleSelected(idx, atBtns);
                    syncPresetHighlight.run();
                });
                atBtns[i].setTextSize(host.stText(9.5f));
                atBtns[i].setSingleLine(true);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, host.dp(34), 1f);
                if (i > 0) lp.setMargins(host.dp(4), 0, 0, 0);
                atStyleRow.addView(atBtns[i], lp);
            }
            int initAtIdx = PlaybackPrefs.isAtFieldAutoDeployEnabled(ctx)
                    ? (PlaybackPrefs.getAtFieldStyle(ctx) + 1) : 0;
            host.refreshOptionGroup(atBtns, initAtIdx);
            sec2.addView(atStyleRow, new LinearLayout.LayoutParams(-1, -2));
        }

        addSettingLabel(sec2, "06 // 進度軌樣式");
        LinearLayout seekStyleRow = new LinearLayout(ctx);
        seekStyleRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[] seekLabels = {"懸浮軌", "同步格", "警示紋", "雙軌"};
        final Button[] seekBtns = seekBtnsRef;
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            seekBtns[i] = host.makeHexPillButton(seekLabels[i], Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                host.onSeekStyleSelected(idx, seekBtns);
                syncPresetHighlight.run();
            });
            seekBtns[i].setTextSize(host.stText(10.5f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, host.dp(34), 1f);
            if (i > 0) lp.setMargins(host.dp(5), 0, 0, 0);
            seekStyleRow.addView(seekBtns[i], lp);
        }
        host.refreshOptionGroup(seekBtns, PlaybackPrefs.getSeekBarStyle(ctx));
        sec2.addView(seekStyleRow, new LinearLayout.LayoutParams(-1, -2));

        syncAnimBtn[0] = addSettingToggleRowWithSync(sec2, "07 // LCL 同步環與歌詞動效",
                PlaybackPrefs.isAnimationsEnabled(ctx),
                enabled -> {
                    host.setAnimationsEnabledToggle(enabled);
                    syncPresetHighlight.run();
                });
        host.setAnimationsToggleSync(syncAnimBtn[0]);

        if (BuildConfig.HAS_CAR_LITE_MODE) {
            syncNightBtn[0] = addSettingToggleRowWithSync(sec2, "08 // 夜航暗琥珀濾鏡",
                    PlaybackPrefs.isNightMode(ctx),
                    enabled -> {
                        PlaybackPrefs.setNightMode(ctx, enabled);
                        host.refreshActiveLyricStyle();
                        host.applyUiTheme();
                        syncPresetHighlight.run();
                    });
        }

        // === SECTION III: 言语同调与解析模块（默认收起，点击展开） ===
        // SECTOR 03 unified collapsible card

        final String[] fontLabels = {"標準", "偏大", "超大"};
        final boolean[] lyricsExpanded = {false};

        LinearLayout lyricCollapseHeader = new LinearLayout(ctx);
        lyricCollapseHeader.setOrientation(LinearLayout.HORIZONTAL);
        lyricCollapseHeader.setGravity(Gravity.CENTER_VERTICAL);
        lyricCollapseHeader.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(95, 0, 0, 0), host.getUnitNeutralStrokeColor(), host.dp(6), host.dp(1.05f)));
        lyricCollapseHeader.setPadding(host.dp(12), host.dp(9), host.dp(12), host.dp(9));

        final TextView lyricHeadTitle = new TextView(ctx);
        ZhConverter.setText(lyricHeadTitle, "▸ SECTOR 03 // 歌詞同調與檢索模組");
        lyricHeadTitle.setTextColor(host.getUnitAccentSoftTextColor());
        lyricHeadTitle.setTextSize(host.stText(11.5f));
        lyricHeadTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        lyricCollapseHeader.addView(lyricHeadTitle, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView lyricHeadSummary = new TextView(ctx);
        ZhConverter.setText(lyricHeadSummary, "6項 · 展開 ▾");
        lyricHeadSummary.setTextColor(Color.rgb(154, 148, 184));
        lyricHeadSummary.setTypeface(Typeface.MONOSPACE);
        lyricHeadSummary.setTextSize(host.stText(10f));
        lyricCollapseHeader.addView(lyricHeadSummary, new LinearLayout.LayoutParams(-2, -2));

        LinearLayout.LayoutParams lhLp = new LinearLayout.LayoutParams(-1, -2);
        lhLp.setMargins(0, host.dp(8), 0, 0);
        body.addView(lyricCollapseHeader, lhLp);

        final LinearLayout lyricSubGroup = new LinearLayout(ctx);
        lyricSubGroup.setOrientation(LinearLayout.VERTICAL);
        lyricSubGroup.setBackgroundColor(Color.argb(85, 0, 0, 0));
        lyricSubGroup.setPadding(host.dp(12), host.dp(8), host.dp(12), host.dp(10));
        lyricSubGroup.setVisibility(View.GONE);

        addSettingLabel(lyricSubGroup, "01 // 歌詞字號");
        LinearLayout fontRow = new LinearLayout(ctx);
        fontRow.setOrientation(LinearLayout.HORIZONTAL);
        final Button[] fontBtns = new Button[3];
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            fontBtns[i] = host.makeHexPillButton(fontLabels[i], Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                PlaybackPrefs.setLyricSizeLevel(ctx, idx);
                host.refreshOptionGroup(fontBtns, idx);
                host.refreshLyricTextSizes();
                ZhConverter.setText(lyricHeadSummary, "6項" + (lyricsExpanded[0] ? " · 收起 ▴" : " · 展開 ▾"));
            });
            fontBtns[i].setTextSize(host.stText(11));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, host.dp(34), 1f);
            if (i > 0) lp.setMargins(host.dp(6), 0, 0, 0);
            fontRow.addView(fontBtns[i], lp);
        }
        host.refreshOptionGroup(fontBtns, PlaybackPrefs.getLyricSizeLevel(ctx));
        lyricSubGroup.addView(fontRow, new LinearLayout.LayoutParams(-1, -2));

        addSettingToggleRow(lyricSubGroup, "02 // 線上歌詞同步",
                PlaybackPrefs.isAutoOnlineLyrics(ctx),
                enabled -> PlaybackPrefs.setAutoOnlineLyrics(ctx, enabled));

        addSettingToggleRow(lyricSubGroup, "03 // 來源狀態列",
                PlaybackPrefs.isShowLyricStatus(ctx),
                enabled -> {
                    PlaybackPrefs.setShowLyricStatus(ctx, enabled);
                    host.applyCombatAndEmergencyState();
                });

        LinearLayout offsetRow = new LinearLayout(ctx);
        offsetRow.setOrientation(LinearLayout.HORIZONTAL);
        offsetRow.setGravity(Gravity.CENTER_VERTICAL);
        offsetRow.setPadding(0, host.dp(8), 0, host.dp(4));
        TextView offsetLbl = new TextView(ctx);
        offsetLbl.setTextColor(Color.WHITE);
        offsetLbl.setTextSize(host.stText(12f));
        ZhConverter.setText(offsetLbl, host.formatOffsetLabel());
        offsetRow.addView(offsetLbl, new LinearLayout.LayoutParams(0, -2, 1f));
        final Button[] offsetBtns = new Button[3];
        final Runnable refreshOffsetHighlight = () -> {
            host.setDrawerChamferHighlight(offsetBtns[0], host.getCurrentLyricOffsetMs() < 0);
            host.setDrawerChamferHighlight(offsetBtns[1], host.getCurrentLyricOffsetMs() == 0);
            host.setDrawerChamferHighlight(offsetBtns[2], host.getCurrentLyricOffsetMs() > 0);
        };
        host.setSettingsOffsetRefresher(() -> {
            ZhConverter.setText(offsetLbl, host.formatOffsetLabel());
            refreshOffsetHighlight.run();
        });
        final int curOffset = host.getCurrentLyricOffsetMs();
        Button btnMinus = host.makeDrawerChamferButton("-0.5s", curOffset < 0, v -> {
            host.adjustLyricOffset(-500);
            ZhConverter.setText(offsetLbl, host.formatOffsetLabel());
            refreshOffsetHighlight.run();
        });
        Button btnReset = host.makeDrawerChamferButton("0.0s", curOffset == 0, v -> {
            host.adjustLyricOffset(-host.getCurrentLyricOffsetMs());
            ZhConverter.setText(offsetLbl, host.formatOffsetLabel());
            refreshOffsetHighlight.run();
        });
        Button btnPlus = host.makeDrawerChamferButton("+0.5s", curOffset > 0, v -> {
            host.adjustLyricOffset(500);
            ZhConverter.setText(offsetLbl, host.formatOffsetLabel());
            refreshOffsetHighlight.run();
        });
        offsetBtns[0] = btnMinus;
        offsetBtns[1] = btnReset;
        offsetBtns[2] = btnPlus;
        btnMinus.setTextSize(host.stText(10f)); btnMinus.setPadding(0, 0, 0, 0);
        btnReset.setTextSize(host.stText(10f)); btnReset.setPadding(0, 0, 0, 0);
        btnPlus.setTextSize(host.stText(10f)); btnPlus.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams obLp1 = new LinearLayout.LayoutParams(host.dp(52), host.dp(28));
        obLp1.setMargins(host.dp(5), 0, 0, 0);
        LinearLayout.LayoutParams obLp2 = new LinearLayout.LayoutParams(host.dp(48), host.dp(28));
        obLp2.setMargins(host.dp(5), 0, 0, 0);
        LinearLayout.LayoutParams obLp3 = new LinearLayout.LayoutParams(host.dp(52), host.dp(28));
        obLp3.setMargins(host.dp(5), 0, 0, 0);
        offsetRow.addView(btnMinus, obLp1);
        offsetRow.addView(btnReset, obLp2);
        offsetRow.addView(btnPlus, obLp3);
        lyricSubGroup.addView(offsetRow, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout offsetCoarseRow = new LinearLayout(ctx);
        offsetCoarseRow.setOrientation(LinearLayout.HORIZONTAL);
        offsetCoarseRow.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        offsetCoarseRow.setPadding(0, host.dp(2), 0, host.dp(4));
        int[] coarseDeltas = {-15000, -5000, 5000, 15000};
        String[] coarseLabels = {"-15s", "-5s", "+5s", "+15s"};
        for (int ci = 0; ci < coarseDeltas.length; ci++) {
            final int delta = coarseDeltas[ci];
            Button cb = host.makeDrawerChamferButton(coarseLabels[ci], false, v -> {
                host.adjustLyricOffset(delta);
                ZhConverter.setText(offsetLbl, host.formatOffsetLabel());
                refreshOffsetHighlight.run();
            });
            cb.setTextSize(host.stText(10f));
            cb.setPadding(0, 0, 0, 0);
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(host.dp(50), host.dp(26));
            cLp.setMargins(host.dp(5), 0, 0, 0);
            offsetCoarseRow.addView(cb, cLp);
        }
        lyricSubGroup.addView(offsetCoarseRow, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout batchRow = new LinearLayout(ctx);
        batchRow.setOrientation(LinearLayout.HORIZONTAL);
        batchRow.setGravity(Gravity.CENTER_VERTICAL);
        batchRow.setPadding(0, host.dp(10), 0, host.dp(2));

        TextView batchLbl = new TextView(ctx);
        ZhConverter.setText(batchLbl, "05 // 佇列歌詞補全");
        batchLbl.setTextColor(Color.WHITE);
        batchLbl.setTextSize(host.stText(12f));
        batchRow.addView(batchLbl, new LinearLayout.LayoutParams(0, -2, 1f));

        final Button btnBatchLyrics = host.makeDrawerChamferButton("全域補全", true, v -> host.onBatchLyricsButtonClicked());
        host.setBtnBatchLyrics(btnBatchLyrics);
        btnBatchLyrics.setTextSize(host.stText(11.5f));
        btnBatchLyrics.setSingleLine(true);
        batchRow.addView(btnBatchLyrics, new LinearLayout.LayoutParams(host.dp(96), host.dp(34)));
        lyricSubGroup.addView(batchRow, new LinearLayout.LayoutParams(-1, -2));

        final TextView batchLyricStatusView = new TextView(ctx);
        host.setBatchLyricStatusView(batchLyricStatusView);
        ZhConverter.setText(batchLyricStatusView, "待命 · 自動跳過已有本地 LRC 與封鎖曲目");
        batchLyricStatusView.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        batchLyricStatusView.setTypeface(Typeface.MONOSPACE);
        batchLyricStatusView.setTextSize(host.stText(10f));
        batchLyricStatusView.setPadding(0, host.dp(3), 0, host.dp(2));
        lyricSubGroup.addView(batchLyricStatusView, new LinearLayout.LayoutParams(-1, -2));

        body.addView(lyricSubGroup, new LinearLayout.LayoutParams(-1, -2));

        final Runnable applyLyricCollapseUi = () -> {
            lyricSubGroup.setVisibility(lyricsExpanded[0] ? View.VISIBLE : View.GONE);
            ZhConverter.setText(lyricHeadTitle, (lyricsExpanded[0] ? "▾ " : "▸ ") + "SECTOR 03 // 歌詞同調與檢索模組");
            ZhConverter.setText(lyricHeadSummary, "6項" + (lyricsExpanded[0] ? " · 收起 ▴" : " · 展開 ▾"));
            lyricHeadSummary.setTextColor(lyricsExpanded[0] ? Color.rgb(142, 238, 152) : Color.rgb(154, 148, 184));
        };
        lyricCollapseHeader.setOnClickListener(v -> {
            lyricsExpanded[0] = !lyricsExpanded[0];
            applyLyricCollapseUi.run();
        });
        controller.registerCollapseResetter(() -> {
            lyricsExpanded[0] = false;
            applyLyricCollapseUi.run();
        });

        controller.registerThemeRefresher(() -> {
            lyricHeadTitle.setTextColor(host.getUnitAccentSoftTextColor());
            lyricCollapseHeader.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                    Color.argb(95, 0, 0, 0), host.getUnitNeutralStrokeColor(), host.dp(6), host.dp(1.05f)));
        });

        // SECTOR 04 // 活動限界 · 定時休眠 (default collapsed, runs inside :playback service)
        host.setSleepPanelExpanded(false);
        host.setLastSleepStyleBucket(-1);
        final LinearLayout sleepHeadView = new LinearLayout(ctx);
        host.setSleepHeadView(sleepHeadView);
        sleepHeadView.setOrientation(LinearLayout.HORIZONTAL);
        sleepHeadView.setGravity(Gravity.CENTER_VERTICAL);
        sleepHeadView.setPadding(host.dp(12), host.dp(9), host.dp(12), host.dp(9));
        sleepHeadView.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(95, 0, 0, 0), host.getUnitNeutralStrokeColor(), host.dp(6), host.dp(1.05f)));

        final TextView sleepHeadTitle = new TextView(ctx);
        host.setSleepHeadTitle(sleepHeadTitle);
        ZhConverter.setText(sleepHeadTitle, "▸ SECTOR 04 // 活動限界 · 定時休眠");
        sleepHeadTitle.setTextColor(Color.rgb(214, 158, 72));
        sleepHeadTitle.setTextSize(host.stText(11.5f));
        sleepHeadTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        sleepHeadView.addView(sleepHeadTitle, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView sleepHeadSummary = new TextView(ctx);
        host.setSleepHeadSummary(sleepHeadSummary);
        ZhConverter.setText(sleepHeadSummary, "待機中 · 展開 ▾");
        sleepHeadSummary.setTextColor(Color.rgb(154, 148, 184));
        sleepHeadSummary.setTextSize(host.stText(10f));
        sleepHeadSummary.setTypeface(Typeface.MONOSPACE);
        sleepHeadView.addView(sleepHeadSummary, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams sleepHeadLp = new LinearLayout.LayoutParams(-1, -2);
        sleepHeadLp.topMargin = host.dp(8);
        body.addView(sleepHeadView, sleepHeadLp);

        final LinearLayout sleepSubGroup = new LinearLayout(ctx);
        sleepSubGroup.setOrientation(LinearLayout.VERTICAL);
        sleepSubGroup.setBackgroundColor(Color.argb(85, 0, 0, 0));
        sleepSubGroup.setPadding(host.dp(12), host.dp(8), host.dp(12), host.dp(10));
        sleepSubGroup.setVisibility(View.GONE);

        final TextView sleepStatusView = new TextView(ctx);
        host.setSleepStatusView(sleepStatusView);
        ZhConverter.setText(sleepStatusView, "狀態 // 協議待機中");
        sleepStatusView.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        sleepStatusView.setTypeface(Typeface.MONOSPACE);
        sleepStatusView.setTextSize(host.stText(10.5f));
        sleepStatusView.setPadding(0, host.dp(2), 0, host.dp(6));
        sleepSubGroup.addView(sleepStatusView, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout sleepRow = new LinearLayout(ctx);
        sleepRow.setOrientation(LinearLayout.HORIZONTAL);
        final int[] sModes = {
                PlayerService.SLEEP_OFF,
                PlayerService.SLEEP_15M,
                PlayerService.SLEEP_30M,
                PlayerService.SLEEP_60M,
                PlayerService.SLEEP_END_OF_TRACK
        };
        final String[] sLabels = {"解除", "15分", "30分", "60分", "末曲終止"};
        final Button[] sleepModeBtns = new Button[sModes.length];
        host.setSleepModeButtons(sleepModeBtns);
        for (int i = 0; i < sModes.length; i++) {
            final int mVal = sModes[i];
            Button b = new Button(ctx);
            b.setText(sLabels[i]);
            b.setTextSize(host.stText(9.5f));
            b.setSingleLine(true);
            b.setPadding(0, 0, 0, 0);
            b.setMinWidth(0); b.setMinimumWidth(0); b.setMinHeight(0); b.setMinimumHeight(0);
            b.setOnClickListener(v -> host.sendSleepModeCommand(mVal));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, host.dp(32), i == 4 ? 1.25f : 0.9f);
            if (i > 0) slp.leftMargin = host.dp(4);
            sleepRow.addView(b, slp);
            sleepModeBtns[i] = b;
        }
        sleepSubGroup.addView(sleepRow, new LinearLayout.LayoutParams(-1, -2));

        final Runnable applySleepCollapseUi = () -> {
            sleepSubGroup.setVisibility(host.isSleepPanelExpanded() ? View.VISIBLE : View.GONE);
            host.updateSleepTimerUI();
        };
        sleepHeadView.setOnClickListener(v -> {
            host.setSleepPanelExpanded(!host.isSleepPanelExpanded());
            applySleepCollapseUi.run();
        });
        controller.registerCollapseResetter(() -> {
            host.setSleepPanelExpanded(false);
            applySleepCollapseUi.run();
        });
        body.addView(sleepSubGroup, new LinearLayout.LayoutParams(-1, -2));
        host.updateSleepTimerUI();

        // === V253 SECTOR 05 // 聽感引擎 (before SECTOR 06 死海文書, default collapsed) ===
        LinearLayout secAudio = addCollapsibleSector(body, "SECTOR 05 // 聽感引擎", "4項", false, Color.rgb(184, 168, 240));
        final Runnable notifyAudioFx = () -> {
            try {
                Intent fxIntent = new Intent(ctx, PlayerService.class);
                fxIntent.setAction(PlayerService.ACTION_REFRESH_AUDIO_FX);
                ctx.startService(fxIntent);
            } catch (Throwable ignored) {}
        };
        addSettingToggleRow(secAudio, "01 // 響度歸一化（ReplayGain / R128）",
                PlaybackPrefs.isLoudnessNormEnabled(ctx),
                enabled -> {
                    PlaybackPrefs.setLoudnessNormEnabled(ctx, enabled);
                    notifyAudioFx.run();
                });

        addSettingLabel(secAudio, "02 // 無縫切歌與交叉淡入淡出");
        LinearLayout transitionRow = new LinearLayout(ctx);
        transitionRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[] transitionLabels = {"關閉", "無縫", "3s", "5s"};
        final Button[] transitionBtns = new Button[4];
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            transitionBtns[i] = host.makeHexPillButton(ZhConverter.tr(transitionLabels[i]),
                    Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                        boolean gapless = (idx >= 1);
                        int cfSec = TransitionEnvelope.pillToCrossfadeSeconds(idx);
                        PlaybackPrefs.setGaplessEnabled(ctx, gapless);
                        PlaybackPrefs.setCrossfadeSeconds(ctx, cfSec);
                        host.refreshOptionGroup(transitionBtns, idx);
                    });
            transitionBtns[i].setTextSize(host.stText(10.5f));
            transitionBtns[i].setSingleLine(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, host.dp(34), 1f);
            if (i > 0) lp.setMargins(host.dp(5), 0, 0, 0);
            transitionRow.addView(transitionBtns[i], lp);
        }
        host.refreshOptionGroup(transitionBtns, TransitionEnvelope.stateToPill(
                PlaybackPrefs.isGaplessEnabled(ctx), PlaybackPrefs.getCrossfadeSeconds(ctx)));
        secAudio.addView(transitionRow, new LinearLayout.LayoutParams(-1, -2));

        addSettingLabel(secAudio, "03 // 場景均衡器（EQ）");
        LinearLayout eqRow = new LinearLayout(ctx);
        eqRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[] eqLabels = EqPresetCurve.PRESET_LABELS;
        final Button[] eqBtns = new Button[eqLabels.length];
        for (int i = 0; i < eqLabels.length; i++) {
            final int idx = i;
            eqBtns[i] = host.makeHexPillButton(ZhConverter.tr(eqLabels[i]),
                    Color.rgb(22, 18, 38), EvaThemeViews.COLOR_PURPLE_DIM, v -> {
                        PlaybackPrefs.setEqPreset(ctx, idx);
                        host.refreshOptionGroup(eqBtns, idx);
                        notifyAudioFx.run();
                    });
            eqBtns[i].setTextSize(host.stText(9.5f));
            eqBtns[i].setSingleLine(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, host.dp(34), 1f);
            if (i > 0) lp.setMargins(host.dp(4), 0, 0, 0);
            eqRow.addView(eqBtns[i], lp);
        }
        host.refreshOptionGroup(eqBtns, PlaybackPrefs.getEqPreset(ctx));
        secAudio.addView(eqRow, new LinearLayout.LayoutParams(-1, -2));

        addSettingToggleRow(secAudio, "04 // 夜間小音量等響度補償（ISO 226）",
                PlaybackPrefs.isIso226LoudnessEnabled(ctx),
                enabled -> {
                    PlaybackPrefs.setIso226LoudnessEnabled(ctx, enabled);
                    notifyAudioFx.run();
                });


        // SECTOR 06 // 机密档案记录 — 死海文书 (default collapsed)
        final boolean[] logExpanded = {false};
        final LinearLayout logHead = new LinearLayout(ctx);
        logHead.setOrientation(LinearLayout.HORIZONTAL);
        logHead.setGravity(Gravity.CENTER_VERTICAL);
        logHead.setPadding(host.dp(12), host.dp(9), host.dp(12), host.dp(9));
        logHead.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(95, 0, 0, 0), host.getUnitNeutralStrokeColor(), host.dp(6), host.dp(1.05f)));

        final TextView logHeadTitle = new TextView(ctx);
        ZhConverter.setText(logHeadTitle, BuildConfig.HAS_ARCHIVE ? "▸ SECTOR 06 // 死海文書" : "▸ SECTOR 06 // 運行記錄");
        logHeadTitle.setTextColor(EvaThemeViews.COLOR_AMBER);
        logHeadTitle.setTextSize(host.stText(11.5f));
        logHeadTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        logHead.addView(logHeadTitle, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView logHeadSummary = new TextView(ctx);
        ZhConverter.setText(logHeadSummary, BuildConfig.HAS_ARCHIVE ? "卷宗 · 展開 ▾" : "日誌 · 展開 ▾");
        logHeadSummary.setTextColor(Color.rgb(154, 148, 184));
        logHeadSummary.setTextSize(host.stText(10f));
        logHeadSummary.setTypeface(Typeface.MONOSPACE);
        logHead.addView(logHeadSummary, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams logHeadLp = new LinearLayout.LayoutParams(-1, -2);
        logHeadLp.topMargin = host.dp(8);
        body.addView(logHead, logHeadLp);

        final LinearLayout logSubGroup = new LinearLayout(ctx);
        logSubGroup.setOrientation(LinearLayout.VERTICAL);
        logSubGroup.setBackgroundColor(Color.argb(85, 0, 0, 0));
        logSubGroup.setPadding(host.dp(12), host.dp(8), host.dp(12), host.dp(10));
        logSubGroup.setVisibility(View.GONE);

        addSettingToggleRow(logSubGroup, "01 // 生命週期日誌",
                PlaybackPrefs.isLifecycleLogEnabled(ctx),
                enabled -> PlaybackPrefs.setLifecycleLogEnabled(ctx, enabled));

        LinearLayout logBtnRow = new LinearLayout(ctx);
        logBtnRow.setOrientation(LinearLayout.HORIZONTAL);
        logBtnRow.setPadding(0, host.dp(6), 0, host.dp(4));

        int logBtnH = host.dp(host.isLowResCarHeadUnit() ? 40 : 36);
        final Button btnViewLog = new Button(ctx);
        host.setBtnViewLog(btnViewLog);
        btnViewLog.setText(ZhConverter.tr(BuildConfig.HAS_ARCHIVE ? "閱覽卷宗" : "檢視日誌"));
        btnViewLog.setTextColor(host.getUnitAccentColor());
        btnViewLog.setGravity(Gravity.CENTER);
        btnViewLog.setSingleLine(true);
        btnViewLog.setAllCaps(false);
        btnViewLog.setIncludeFontPadding(false);
        btnViewLog.setPadding(host.dp(8), 0, host.dp(8), 0);
        btnViewLog.setMinWidth(0); btnViewLog.setMinimumWidth(0); btnViewLog.setMinHeight(0); btnViewLog.setMinimumHeight(0);
        if (Build.VERSION.SDK_INT >= 21) btnViewLog.setStateListAnimator(null);
        int logAcc = host.getUnitAccentColor();
        btnViewLog.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                host.getUnitBtnFillColor(175),
                Color.argb(215, Color.red(logAcc), Color.green(logAcc), Color.blue(logAcc)),
                host.dp(6), host.dp(1.4f)));
        btnViewLog.setOnClickListener(v -> host.showDeadSeaScrollsDialog());
        btnViewLog.setTextSize(host.stText(11));
        LinearLayout.LayoutParams vlLp = new LinearLayout.LayoutParams(0, logBtnH, 1f);
        vlLp.setMargins(0, 0, host.dp(8), 0);
        logBtnRow.addView(btnViewLog, vlLp);

        Button btnClearLog = new Button(ctx);
        btnClearLog.setText("銷毀記錄");
        btnClearLog.setTextColor(Color.rgb(248, 128, 128));
        btnClearLog.setGravity(Gravity.CENTER);
        btnClearLog.setSingleLine(true);
        btnClearLog.setAllCaps(false);
        btnClearLog.setIncludeFontPadding(false);
        btnClearLog.setPadding(host.dp(8), 0, host.dp(8), 0);
        btnClearLog.setMinWidth(0); btnClearLog.setMinimumWidth(0); btnClearLog.setMinHeight(0); btnClearLog.setMinimumHeight(0);
        if (Build.VERSION.SDK_INT >= 21) btnClearLog.setStateListAnimator(null);
        btnClearLog.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(165, 54, 18, 22), Color.argb(215, 236, 48, 56), host.dp(6), host.dp(1.4f)));
        btnClearLog.setOnClickListener(v -> host.onClearLogButtonClicked());
        btnClearLog.setTextSize(host.stText(11));
        logBtnRow.addView(btnClearLog, new LinearLayout.LayoutParams(0, logBtnH, 1f));
        logSubGroup.addView(logBtnRow, new LinearLayout.LayoutParams(-1, -2));

        TextView logHint = new TextView(ctx);
        logHint.setText("檔案上限 32KB · 超出自動覆寫");
        logHint.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        logHint.setTextSize(host.stText(10));
        logHint.setTypeface(Typeface.MONOSPACE);
        logHint.setPadding(0, host.dp(4), 0, 0);
        logSubGroup.addView(logHint, new LinearLayout.LayoutParams(-1, -2));

        final Runnable applyLogCollapseUi = () -> {
            logSubGroup.setVisibility(logExpanded[0] ? View.VISIBLE : View.GONE);
            ZhConverter.setText(logHeadTitle, (logExpanded[0] ? "▾ " : "▸ ") + (BuildConfig.HAS_ARCHIVE ? "SECTOR 06 // 死海文書" : "SECTOR 06 // 運行記錄"));
            ZhConverter.setText(logHeadSummary, (BuildConfig.HAS_ARCHIVE ? "卷宗" : "日誌") + (logExpanded[0] ? " · 收起 ▴" : " · 展開 ▾"));
            logHeadSummary.setTextColor(logExpanded[0] ? Color.rgb(142, 238, 152) : Color.rgb(154, 148, 184));
            if (logExpanded[0]) {
                logBtnRow.requestLayout();
                btnViewLog.invalidate();
                btnClearLog.invalidate();
            }
        };
        controller.registerThemeRefresher(() -> {
            if (host.isSleepModeOff() && host.getSleepHeadView() != null) {
                host.getSleepHeadView().setBackground(new EvaThemeViews.ChamferButtonDrawable(
                        Color.argb(95, 0, 0, 0), host.getUnitNeutralStrokeColor(), host.dp(6), host.dp(1.05f)));
            }
            logHead.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                    Color.argb(95, 0, 0, 0), host.getUnitNeutralStrokeColor(), host.dp(6), host.dp(1.05f)));
        });
        logHead.setOnClickListener(v -> {
            logExpanded[0] = !logExpanded[0];
            applyLogCollapseUi.run();
        });
        controller.registerCollapseResetter(() -> {
            logExpanded[0] = false;
            applyLogCollapseUi.run();
        });
        body.addView(logSubGroup, new LinearLayout.LayoutParams(-1, -2));

        // Bottom Centered Version Footer (reads versionName dynamically from build.gradle)

        LinearLayout verFooter = new LinearLayout(ctx);
        verFooter.setOrientation(LinearLayout.VERTICAL);
        verFooter.setGravity(Gravity.CENTER_HORIZONTAL);
        verFooter.setPadding(host.dp(12), host.dp(10), host.dp(12), host.dp(14));

        View footerLine = new View(ctx);
        footerLine.setBackgroundColor(Color.argb(90, 122, 79, 214));
        LinearLayout.LayoutParams flLp = new LinearLayout.LayoutParams(host.dp(180), Math.max(1, host.dp(1)));
        flLp.setMargins(0, 0, 0, host.dp(12));
        verFooter.addView(footerLine, flLp);

        String verName = BuildConfig.VERSION_NAME;
        try {
            String pkgVer = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0).versionName;
            if (pkgVer != null && !pkgVer.trim().isEmpty()) verName = pkgVer.trim();
        } catch (Exception ignored) {}
        host.setUpdateBaseVerName(verName);

        LinearLayout verRow = new LinearLayout(ctx);
        verRow.setOrientation(LinearLayout.HORIZONTAL);
        verRow.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        verRow.setBaselineAligned(false);
        verRow.setPadding(host.dp(8), host.dp(4), host.dp(8), host.dp(4));
        verRow.setOnClickListener(v -> host.onVersionFooterClicked());

        TextView verTitle = new TextView(ctx);
        verTitle.setTag(ZhConverter.TAG_NO_CONVERT);
        verTitle.setText("LCL Sound " + verName);
        verTitle.setTextColor(Color.rgb(240, 236, 255));
        float verTitleSp = host.stText(14);
        verTitle.setTextSize(verTitleSp);
        verTitle.setIncludeFontPadding(false);
        verTitle.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        verTitle.setGravity(Gravity.CENTER_VERTICAL);
        host.setUpdateVerTitleView(verTitle);
        verRow.addView(verTitle, new LinearLayout.LayoutParams(-2, -2));

        TextView newBadge = new TextView(ctx);
        newBadge.setTag(ZhConverter.TAG_NO_CONVERT);
        newBadge.setText("NEW");
        newBadge.setTextColor(Color.rgb(255, 191, 0)); // #FFBF00 vivid amber-gold
        newBadge.setTextSize(verTitleSp * 0.50f);      // strictly half height of version text
        newBadge.setIncludeFontPadding(false);
        newBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        newBadge.setVisibility(View.GONE);
        LinearLayout.LayoutParams nbLp = new LinearLayout.LayoutParams(-2, -2);
        nbLp.gravity = Gravity.TOP;
        nbLp.setMargins(host.dp(3), 0, 0, 0);
        newBadge.setTranslationY(-host.dp(1));
        host.setUpdateNewBadgeView(newBadge);
        verRow.addView(newBadge, nbLp);

        verFooter.addView(verRow, new LinearLayout.LayoutParams(-1, -2));

        TextView verSub = new TextView(ctx);
        verSub.setText("「YOU CAN (NOT) REDO」");
        verSub.setTextColor(EvaThemeViews.COLOR_AMBER);
        verSub.setTextSize(host.stText(11));
        verSub.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        verSub.setGravity(Gravity.CENTER);
        verSub.setPadding(0, host.dp(4), 0, host.dp(4));
        if (Build.VERSION.SDK_INT >= 21) {
            verSub.setLetterSpacing(0.06f);
        }
        verFooter.addView(verSub, new LinearLayout.LayoutParams(-1, -2));

        TextView verMeta = new TextView(ctx);
        verMeta.setText("MAGI AUDIO SYSTEM");
        verMeta.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        verMeta.setTextSize(host.stText(9));
        verMeta.setTypeface(Typeface.MONOSPACE);
        verMeta.setGravity(Gravity.CENTER);
        verFooter.addView(verMeta, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout iconBadgeCol = new LinearLayout(ctx);
        iconBadgeCol.setOrientation(LinearLayout.VERTICAL);
        iconBadgeCol.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams ibColLp = new LinearLayout.LayoutParams(-2, -2);
        ibColLp.gravity = Gravity.CENTER_HORIZONTAL;
        ibColLp.topMargin = host.dp(10);

        ImageView iconBadgeImg = new ImageView(ctx);
        iconBadgeImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        try {
            iconBadgeImg.setImageResource(com.lclsound.player.R.drawable.default_cover_07);
        } catch (Throwable ignored) {
            iconBadgeImg.setVisibility(View.GONE);
        }
        final float ibRadius = host.dp(10);
        if (Build.VERSION.SDK_INT >= 21) {
            iconBadgeImg.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(View view, android.graphics.Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), ibRadius);
                }
            });
            iconBadgeImg.setClipToOutline(true);
        }
        iconBadgeCol.setClickable(true);
        iconBadgeImg.setClickable(true);
        View.OnClickListener trioUpdateClick = v -> host.handleTrioUpdateClick();
        iconBadgeImg.setOnClickListener(trioUpdateClick);
        iconBadgeCol.setOnClickListener(trioUpdateClick);
        host.setUpdateBadgeImgView(iconBadgeImg);
        iconBadgeCol.addView(iconBadgeImg, new LinearLayout.LayoutParams(host.dp(60), host.dp(60)));

        TextView iconBadgeLbl = new TextView(ctx);
        iconBadgeLbl.setTag(ZhConverter.TAG_NO_CONVERT);
        iconBadgeLbl.setText("ICON ARCHIVE");
        iconBadgeLbl.setTextColor(EvaThemeViews.COLOR_AMBER);
        iconBadgeLbl.setTextSize(host.stText(7.5f));
        iconBadgeLbl.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        iconBadgeLbl.setGravity(Gravity.CENTER);
        iconBadgeLbl.setPadding(0, host.dp(4), 0, 0);
        host.setUpdateBadgeLabelView(iconBadgeLbl);
        iconBadgeCol.addView(iconBadgeLbl, new LinearLayout.LayoutParams(-2, -2));

        verFooter.addView(iconBadgeCol, ibColLp);
        host.refreshSettingsUpdateFooter();

        LinearLayout.LayoutParams vfLp = new LinearLayout.LayoutParams(-1, -2);
        vfLp.topMargin = host.dp(10);
        body.addView(verFooter, vfLp);
        scroll.addView(body);
        panel.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        overlay.addView(panel, new FrameLayout.LayoutParams(host.dp(460), -1, Gravity.RIGHT));
        return overlay;
    }

    private void addSettingLabel(LinearLayout parent, String text) {
        Context ctx = host.getContext();
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(host.stText(12));
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(0, host.dp(10), 0, host.dp(6));
        parent.addView(tv, new LinearLayout.LayoutParams(-1, -2));
    }

    private LinearLayout addCollapsibleSector(LinearLayout parent, final String titleText,
                                              final String summaryText, boolean startExpanded, int titleColor) {
        final Context ctx = host.getContext();
        final boolean[] expanded = {startExpanded};
        final LinearLayout head = new LinearLayout(ctx);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(host.dp(12), host.dp(9), host.dp(12), host.dp(9));
        int initAcc = host.getUnitAccentColor();
        int initStroke = startExpanded
                ? Color.argb(165, Color.red(initAcc), Color.green(initAcc), Color.blue(initAcc))
                : host.getUnitNeutralStrokeColor();
        UiThemeSpec initSpec = UiThemeSpec.of(host.getCurrentUiTheme());
        head.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(118, 10, 12, 22), initStroke, host.dp(initSpec.panelChamferDp * 0.75f), host.dp(initSpec.panelStrokeDp)));

        final TextView tvTitle = new TextView(ctx);
        ZhConverter.setText(tvTitle, (startExpanded ? "▾ " : "▸ ") + titleText);
        tvTitle.setTextColor(host.getUnitAccentSoftTextColor());
        tvTitle.setTextSize(host.stText(11.5f));
        tvTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        head.addView(tvTitle, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView tvSum = new TextView(ctx);
        ZhConverter.setText(tvSum, summaryText + (startExpanded ? " · 收起 ▴" : " · 展開 ▾"));
        tvSum.setTextColor(startExpanded ? host.getUnitAccentSoftTextColor() : Color.rgb(174, 178, 196));
        tvSum.setTextSize(host.stText(10f));
        tvSum.setTypeface(Typeface.MONOSPACE);
        head.addView(tvSum, new LinearLayout.LayoutParams(-2, -2));

        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(-1, -2);
        hLp.topMargin = host.dp(8);
        parent.addView(head, hLp);

        final LinearLayout content = new LinearLayout(ctx);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                Color.argb(108, 6, 8, 16),
                Color.argb(96, Color.red(initAcc), Color.green(initAcc), Color.blue(initAcc)),
                host.dp(initSpec.panelChamferDp * 0.75f), host.dp(0.9f)));
        content.setPadding(host.dp(12), host.dp(10), host.dp(12), host.dp(12));
        content.setVisibility(startExpanded ? View.VISIBLE : View.GONE);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(-1, -2);
        cLp.topMargin = host.dp(3);
        parent.addView(content, cLp);

        final Runnable applySectorUi = () -> {
            int sAcc = host.getUnitAccentColor();
            content.setVisibility(expanded[0] ? View.VISIBLE : View.GONE);
            ZhConverter.setText(tvTitle, (expanded[0] ? "▾ " : "▸ ") + titleText);
            tvTitle.setTextColor(host.getUnitAccentSoftTextColor());
            ZhConverter.setText(tvSum, summaryText + (expanded[0] ? " · 收起 ▴" : " · 展開 ▾"));
            tvSum.setTextColor(expanded[0] ? host.getUnitAccentSoftTextColor() : Color.rgb(174, 178, 196));
            UiThemeSpec sSpec = UiThemeSpec.of(host.getCurrentUiTheme());
            head.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                    Color.argb(expanded[0] ? 132 : 104, 10, 12, 22),
                    expanded[0] ? Color.argb(180, Color.red(sAcc), Color.green(sAcc), Color.blue(sAcc)) : host.getUnitNeutralStrokeColor(),
                    host.dp(sSpec.panelChamferDp * 0.75f), host.dp(sSpec.panelStrokeDp)));
            content.setBackground(new EvaThemeViews.ChamferButtonDrawable(
                    Color.argb(108, 6, 8, 16),
                    Color.argb(96, Color.red(sAcc), Color.green(sAcc), Color.blue(sAcc)),
                    host.dp(sSpec.panelChamferDp * 0.75f), host.dp(0.9f)));
        };
        head.setOnClickListener(v -> {
            expanded[0] = !expanded[0];
            applySectorUi.run();
        });
        controller.registerCollapseResetter(() -> {
            expanded[0] = false;
            applySectorUi.run();
        });
        controller.registerThemeRefresher(applySectorUi);
        return content;
    }

    private void addSettingToggleRow(LinearLayout parent, String label, boolean initial, BoolCallback cb) {
        addSettingToggleRowWithSync(parent, label, initial, cb);
    }

    private BoolCallback addSettingToggleRowWithSync(LinearLayout parent, String label, boolean initial, BoolCallback cb) {
        final Context ctx = host.getContext();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, host.dp(8), 0, host.dp(4));

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(host.stText(12));
        row.addView(tv, new LinearLayout.LayoutParams(0, -2, 1f));

        final boolean[] state = {initial};
        final View sw = new View(ctx);
        sw.setClickable(true);
        sw.setContentDescription(label);
        final Runnable renderSw = () -> sw.setBackground(
                new EvaThemeViews.MagiToggleSwitchDrawable(state[0], host.dp(1.1f)));
        renderSw.run();
        sw.setOnClickListener(v -> {
            state[0] = !state[0];
            renderSw.run();
            cb.onChanged(state[0]);
        });
        row.setOnClickListener(v -> sw.performClick());
        row.addView(sw, new LinearLayout.LayoutParams(host.dp(52), host.dp(28)));
        parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return newVal -> {
            state[0] = newVal;
            renderSw.run();
        };
    }
}
