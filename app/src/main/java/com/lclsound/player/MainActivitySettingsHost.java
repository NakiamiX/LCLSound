package com.lclsound.player;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.lclsound.player.ui.SettingsDrawerViewBuilder;
import com.lclsound.player.ui.VisualPreset;

/**
 * Same-package adapter implementing SettingsDrawerViewBuilder.Host without cluttering MainActivity.
 */
final class MainActivitySettingsHost implements SettingsDrawerViewBuilder.Host {
    private final MainActivity a;

    MainActivitySettingsHost(MainActivity a) {
        this.a = a;
    }

    @Override public Context getContext() { return a; }
    @Override public int dp(int v) { return a.dp(v); }
    @Override public int dp(float v) { return a.dp(v); }
    @Override public float stText(float v) { return a.stText(v); }
    @Override public int getUnitAccentColor() { return a.getUnitAccentColor(); }
    @Override public int getUnitAccentSoftTextColor() { return a.getUnitAccentSoftTextColor(); }
    @Override public int getUnitAccentStrokeColor() { return a.getUnitAccentStrokeColor(); }
    @Override public int getUnitNeutralStrokeColor() { return a.getUnitNeutralStrokeColor(); }
    @Override public int getUnitBtnFillColor(int alpha) { return a.getUnitBtnFillColor(alpha); }
    @Override public int getCurrentUiTheme() { return a.currentUiTheme; }
    @Override public int getCurrentLyricOffsetMs() { return a.currentLyricOffsetMs; }
    @Override public Button makeHexPillButton(String text, int fillColor, int strokeColor, View.OnClickListener click) {
        return a.makeHexPillButton(text, fillColor, strokeColor, click);
    }
    @Override public Button makeDrawerChamferButton(String text, boolean highlight, View.OnClickListener listener) {
        return a.makeDrawerChamferButton(text, highlight, listener);
    }
    @Override public void setDrawerChamferHighlight(Button b, boolean highlight) { a.setDrawerChamferHighlight(b, highlight); }
    @Override public void refreshOptionGroup(Button[] btns, int selectedIdx) { a.refreshOptionGroup(btns, selectedIdx); }
    @Override public void setSettingsPanel(LinearLayout panel) { a.settingsPanel = panel; }
    @Override public void setSettingsScroll(ScrollView scroll) { a.settingsScroll = scroll; }
    @Override public void setSettingsOffsetRefresher(Runnable r) { a.settingsOffsetRefresher = r; }
    @Override public void setSettingsCoverModeRefresher(Runnable r) { a.settingsCoverModeRefresher = r; }
    @Override public void setSleepHeadView(LinearLayout v) { a.sleepHeadView = v; }
    @Override public void setSleepHeadTitle(TextView v) { a.sleepHeadTitle = v; }
    @Override public void setSleepHeadSummary(TextView v) { a.sleepHeadSummary = v; }
    @Override public void setSleepStatusView(TextView v) { a.sleepStatusView = v; }
    @Override public void setSleepModeButtons(Button[] btns) { a.sleepModeBtns = btns; }
    @Override public void setBtnBatchLyrics(Button b) { a.btnBatchLyrics = b; }
    @Override public void setBatchLyricStatusView(TextView v) { a.batchLyricStatusView = v; }
    @Override public void setBtnViewLog(Button b) { a.btnViewLog = b; }
    @Override public void setUpdateBaseVerName(String name) { a.updateBaseVerName = name; }
    @Override public void setUpdateVerTitleView(TextView v) { a.updateVerTitleView = v; }
    @Override public void setUpdateNewBadgeView(TextView v) { a.updateNewBadgeView = v; }
    @Override public void setUpdateBadgeImgView(ImageView v) { a.updateBadgeImgView = v; }
    @Override public void setUpdateBadgeLabelView(TextView v) { a.updateBadgeLabelView = v; }
    @Override public LinearLayout getSleepHeadView() { return a.sleepHeadView; }
    @Override public boolean isSleepModeOff() { return a.svcSleepMode == PlayerService.SLEEP_OFF; }
    @Override public boolean isSleepPanelExpanded() { return a.sleepPanelExpanded; }
    @Override public void setSleepPanelExpanded(boolean expanded) { a.sleepPanelExpanded = expanded; }
    @Override public void setLastSleepStyleBucket(int bucket) { a.lastSleepStyleBucket = bucket; }
    @Override public void updateSleepTimerUI() { a.updateSleepTimerUI(); }
    @Override public boolean isLowResCarHeadUnit() { return a.isLowResCarHeadUnit(); }
    @Override public void onPresetClicked(VisualPreset preset, int idx, Button[] presetBtns) {
        a.onPresetClicked(preset, idx, presetBtns);
    }
    @Override public void onOrientationSelected(int idx, Button[] oriBtns) { a.onOrientationSelected(idx, oriBtns); }
    @Override public void onLanguageSelected(int idx, Button[] langBtns) { a.onLanguageSelected(idx, langBtns); }
    @Override public void setShowStatusBarEnabled(boolean enabled) {
        PlaybackPrefs.setShowStatusBar(a, enabled);
        a.applySystemBarsPreference();
    }
    @Override public void setWakeBringToFrontEnabled(boolean enabled) {
        PlaybackPrefs.setWakeBringToFront(a, enabled);
    }
    @Override public void onUiThemeCardClicked(int themeId, UiThemeSpec spec, Runnable refreshUnitCards) {
        a.onUiThemeCardClicked(themeId, spec, refreshUnitCards);
    }
    @Override public void onRingStyleSelected(int idx, Button[] ringStyleBtns) { a.onRingStyleSelected(idx, ringStyleBtns); }
    @Override public void onAmbientStyleSelected(int idx, Button[] ambientBtns) { a.onAmbientStyleSelected(idx, ambientBtns); }
    @Override public void onCoverModeSelected(int idx, Button[] coverModeBtns) { a.onCoverModeSelected(idx, coverModeBtns); }
    @Override public void onAtFieldStyleSelected(int idx, Button[] atBtns) { a.onAtFieldStyleSelected(idx, atBtns); }
    @Override public void onSeekStyleSelected(int idx, Button[] seekBtns) { a.onSeekStyleSelected(idx, seekBtns); }
    @Override public void setAnimationsEnabledToggle(boolean enabled) { a.setAnimationsEnabledToggle(enabled); }
    @Override public void setAnimationsToggleSync(SettingsDrawerViewBuilder.BoolCallback cb) { a.syncAnimToggle = cb; }
    @Override public void refreshActiveLyricStyle() { a.refreshActiveLyricStyle(); }
    @Override public void applyUiTheme() { a.applyUiTheme(); }
    @Override public void refreshLyricTextSizes() { a.refreshLyricTextSizes(); }
    @Override public void applyCombatAndEmergencyState() { a.applyCombatAndEmergencyState(); }
    @Override public void adjustLyricOffset(int deltaMs) { a.adjustLyricOffset(deltaMs); }
    @Override public String formatOffsetLabel() { return a.formatOffsetLabel(); }
    @Override public void onBatchLyricsButtonClicked() { a.onBatchLyricsButtonClicked(); }
    @Override public void onClearLogButtonClicked() { a.onClearLogButtonClicked(); }
    @Override public void sendSleepModeCommand(int mode) {
        Intent st = new Intent(a, PlayerService.class);
        st.setAction(PlayerService.ACTION_SET_SLEEP_TIMER);
        st.putExtra("mode", mode);
        a.sendPlayerCmd(st);
    }
    @Override public void showDeadSeaScrollsDialog() { a.showDeadSeaScrollsDialog(); }
    @Override public void onVersionFooterClicked() { a.onVersionFooterClicked(); }
    @Override public void handleTrioUpdateClick() { a.handleTrioUpdateClick(); }
    @Override public void refreshSettingsUpdateFooter() { a.refreshSettingsUpdateFooter(); }
    @Override public void closeSettingsDrawer() { a.closeSettingsDrawer(); }
    @Override public void applyOrientationPreference() { a.applyOrientationPreference(); }
    @Override public void applyUiLanguage() { a.applyUiLanguage(); }
    @Override public void applySystemBarsPreference() { a.applySystemBarsPreference(); }
}
