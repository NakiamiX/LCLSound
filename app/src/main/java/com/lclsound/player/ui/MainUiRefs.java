package com.lclsound.player.ui;

import com.lclsound.player.MagiHudBackgroundView;
import com.lclsound.player.LclSyncTurntableView;

import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import com.lclsound.player.EvaThemeViews;

/**
 * Shared public view-reference holder populated once in MainActivity.buildUi().
 * Eliminates repetitive @Override getter boilerplate across UI coordinators and appliers.
 */
public final class MainUiRefs {
    public MagiHudBackgroundView hudBg;
    public LclSyncTurntableView discView;
    public View discTapZone;
    public TextView btnGear;
    public View nervLogoView;

    public LinearLayout midCol;
    public TextView trackTitleView;
    public TextView trackSubView;
    public View specPillsRow;
    public TextView specInlineView;
    public LinearLayout lyricStatusRow;
    public TextView lyricStatusView;
    public ImageView mainFavBtn;
    public TextView eggQuoteView;
    public TextView sleepMiniBadge;

    public ScrollView lyricScroll;
    public LinearLayout lyricRows;
    public TextView combatMiniTitleView;
    public TextView syncRatioView;

    public View bottomDockBar;
    public TextView timeCurView;
    public TextView timeDurView;
    public SeekBar seekBar;
    public LinearLayout ctrlRow;
    public LinearLayout ctrlRow2;
    public View leftZone;
    public View centerZone;
    public View rightZone;
    public Button btnCombat;
    public Button btnFavorites;
    public Button btnPrev;
    public Button btnPlay;
    public Button btnNext;
    public Button btnMode;
    public Button btnPlaylist;

    public LinearLayout settingsPanel;
    public LinearLayout plPanel;
    public Button tabQueueBtn;
    public Button tabFavBtn;
    public Button tabLibBtn;
    public View drawerPanel;

    public TextView sleepStatusView;
    public TextView sleepHeadTitle;
    public TextView sleepHeadSummary;
    public View sleepHeadView;
    public Button[] sleepModeBtns;
}
