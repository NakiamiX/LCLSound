package com.lclsound.player.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import com.lclsound.player.EvaThemeViews;
import com.lclsound.player.ZhConverter;

/**
 * View factory for the unified right slide-over drawer (queue / favorites / library) (V240).
 *
 * <p>Pure view assembly only: every user action is routed back through the explicit {@link Host}
 * callbacks implemented by MainActivity. The builder reads tab state constants and records tab
 * switches on the existing {@link PlaylistDrawerController}.</p>
 */
public final class PlaylistDrawerViewBuilder {

    /** Explicit host contract implemented by MainActivity. */
    public interface Host {
        Context getContext();

        int dp(int v);

        int dp(float v);

        float stText(float v);

        Button makeDrawerChamferButton(String text, boolean highlight, View.OnClickListener listener);

        GradientDrawable roundedBox(int color, int radiusPx);

        BaseAdapter createPlaylistAdapter();

        BaseAdapter createFavAdapter();

        boolean isPortraitUi();

        boolean isPlaylistClosing();

        void closePlaylistDrawer();

        void openSettingsDrawerFromDrawer();

        void switchDrawerTab(int tab);

        void scrollToCurrentInPlaylist();

        void scrollToCurrentInFavorites(boolean showToastIfMissing);

        void confirmClearQueue();

        void confirmClearFavorites();

        void toggleRecentFavMode();

        void toggleMostFavMode();

        void playAllFavoritesFromCurrentTab();

        void handlePlaylistRowClick(int pos);

        boolean handlePlaylistRowLongClick(int pos);

        void handleFavRowClick(int pos);

        boolean handleFavRowLongClick(int pos);

        void applyPlaylistFilter(String query);

        void applyFavFilter(String query);
    }

    /** Created view references handed back to MainActivity for its fields. */
    public static final class Result {
        public FrameLayout playlistOverlay;
        public LinearLayout plPanel;
        public Button tabQueueBtn;
        public Button tabFavBtn;
        public Button tabLibBtn;
        public TextView drawerSourceBanner;
        public LinearLayout queuePage;
        public TextView playlistHeaderTitle;
        public EditText playlistFilterInput;
        public TextView playlistFilterCountView;
        public TextView playlistFilterClearBtn;
        public ListView playlistListView;
        public LinearLayout favPage;
        public TextView favHeaderTitle;
        public Button btnRecentList;
        public Button btnMostList;
        public Button btnClearFav;
        public EditText favFilterInput;
        public ListView favListView;
    }

    private final Host host;
    private final PlaylistDrawerController controller;

    public PlaylistDrawerViewBuilder(Host host, PlaylistDrawerController controller) {
        this.host = host;
        this.controller = controller;
    }

    public Result build(LinearLayout libPage) {
        final Context ctx = host.getContext();
        final Result result = new Result();

        FrameLayout playlistOverlay = new FrameLayout(ctx);
        result.playlistOverlay = playlistOverlay;
        playlistOverlay.setBackgroundColor(Color.argb(138, 4, 4, 10));
        playlistOverlay.setVisibility(View.GONE);
        playlistOverlay.setOnClickListener(v -> host.closePlaylistDrawer());

        final LinearLayout plPanel = new LinearLayout(ctx);
        result.plPanel = plPanel;
        plPanel.setOrientation(LinearLayout.VERTICAL);
        plPanel.setBackgroundColor(Color.argb(190, 8, 9, 16));
        plPanel.setClickable(true);

        // V190: Minimalist centered drag handle pill for portrait bottom-sheet pull-to-dismiss
        final FrameLayout dragHandleWrap = new FrameLayout(ctx);
        dragHandleWrap.setPadding(0, host.dp(8), 0, host.dp(2));
        final View dragPill = new View(ctx);
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setShape(GradientDrawable.RECTANGLE);
        pillBg.setCornerRadius(host.dp(2));
        pillBg.setColor(Color.argb(88, 232, 236, 248));
        dragPill.setBackground(pillBg);
        FrameLayout.LayoutParams pillLp = new FrameLayout.LayoutParams(host.dp(38), host.dp(4), Gravity.CENTER);
        dragHandleWrap.addView(dragPill, pillLp);
        final float[] dragStartY = new float[]{0f};
        final boolean[] isDragging = new boolean[]{false};
        dragHandleWrap.setOnTouchListener((v, ev) -> {
            if (!host.isPortraitUi() || host.isPlaylistClosing() || plPanel == null) return false;
            int action = ev.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                dragStartY[0] = ev.getRawY();
                isDragging[0] = true;
                plPanel.animate().cancel();
                return true;
            } else if (action == MotionEvent.ACTION_MOVE && isDragging[0]) {
                float dy = Math.max(0f, ev.getRawY() - dragStartY[0]);
                plPanel.setTranslationY(dy);
                return true;
            } else if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) && isDragging[0]) {
                isDragging[0] = false;
                float dy = ev.getRawY() - dragStartY[0];
                if (dy > host.dp(88)) {
                    host.closePlaylistDrawer();
                } else {
                    plPanel.animate().translationY(0f).setDuration(180L)
                            .setInterpolator(new DecelerateInterpolator(2.0f)).start();
                }
                return true;
            }
            return false;
        });
        plPanel.addView(dragHandleWrap, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout tabRow = new LinearLayout(ctx);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        tabRow.setGravity(Gravity.CENTER_VERTICAL);
        tabRow.setBackgroundColor(Color.TRANSPARENT);
        tabRow.setPadding(host.dp(8), host.dp(8), host.dp(8), host.dp(6));

        final Button tabQueueBtn = host.makeDrawerChamferButton("出擊序列 (0)", true, v -> {
            controller.setActiveTab(PlaylistDrawerController.TAB_QUEUE);
            host.switchDrawerTab(PlaylistDrawerController.TAB_QUEUE);
        });
        result.tabQueueBtn = tabQueueBtn;
        tabQueueBtn.setTextSize(11f);
        tabQueueBtn.setSingleLine(true);
        tabRow.addView(tabQueueBtn, new LinearLayout.LayoutParams(0, host.dp(34), 1f));

        final Button tabFavBtn = host.makeDrawerChamferButton("精選檔案 (0)", false, v -> {
            controller.setActiveTab(PlaylistDrawerController.TAB_FAVORITES);
            host.switchDrawerTab(PlaylistDrawerController.TAB_FAVORITES);
        });
        result.tabFavBtn = tabFavBtn;
        tabFavBtn.setTextSize(11f);
        tabFavBtn.setSingleLine(true);
        LinearLayout.LayoutParams tfLp = new LinearLayout.LayoutParams(0, host.dp(34), 1f);
        tfLp.setMargins(host.dp(5), 0, 0, 0);
        tabRow.addView(tabFavBtn, tfLp);

        final Button tabLibBtn = host.makeDrawerChamferButton("檔案庫", false, v -> {
            controller.setActiveTab(PlaylistDrawerController.TAB_LIBRARY);
            host.switchDrawerTab(PlaylistDrawerController.TAB_LIBRARY);
        });
        result.tabLibBtn = tabLibBtn;
        tabLibBtn.setTextSize(11f);
        tabLibBtn.setSingleLine(true);
        LinearLayout.LayoutParams tlLp = new LinearLayout.LayoutParams(0, host.dp(34), 0.72f);
        tlLp.setMargins(host.dp(5), 0, 0, 0);
        tabRow.addView(tabLibBtn, tlLp);

        Button btnDrawerSettings = host.makeDrawerChamferButton("⚙", false, v -> host.openSettingsDrawerFromDrawer());
        LinearLayout.LayoutParams dsLp = new LinearLayout.LayoutParams(-2, host.dp(34));
        dsLp.setMargins(host.dp(5), 0, 0, 0);
        tabRow.addView(btnDrawerSettings, dsLp);

        Button btnCloseUnified = host.makeDrawerChamferButton("✕", false, v -> host.closePlaylistDrawer());
        LinearLayout.LayoutParams cuLp = new LinearLayout.LayoutParams(-2, host.dp(34));
        cuLp.setMargins(host.dp(5), 0, 0, 0);
        tabRow.addView(btnCloseUnified, cuLp);
        plPanel.addView(tabRow, new LinearLayout.LayoutParams(-1, -2));

        // V192: Shared live playback source banner visible on both Queue (0) & Favorites (1) tabs
        final TextView drawerSourceBanner = new TextView(ctx);
        result.drawerSourceBanner = drawerSourceBanner;
        drawerSourceBanner.setTextSize(host.stText(9.5f));
        drawerSourceBanner.setTypeface(Typeface.MONOSPACE);
        drawerSourceBanner.setSingleLine(true);
        drawerSourceBanner.setEllipsize(android.text.TextUtils.TruncateAt.END);
        drawerSourceBanner.setPadding(host.dp(10), host.dp(4), host.dp(10), host.dp(4));
        LinearLayout.LayoutParams srcLp = new LinearLayout.LayoutParams(-1, -2);
        srcLp.setMargins(host.dp(8), 0, host.dp(8), host.dp(2));
        plPanel.addView(drawerSourceBanner, srcLp);

        LinearLayout queuePage = new LinearLayout(ctx);
        result.queuePage = queuePage;
        queuePage.setOrientation(LinearLayout.VERTICAL);

        LinearLayout plHeader = new LinearLayout(ctx);
        plHeader.setOrientation(LinearLayout.HORIZONTAL);
        plHeader.setGravity(Gravity.CENTER_VERTICAL);
        plHeader.setBackgroundColor(Color.TRANSPARENT);
        plHeader.setPadding(host.dp(10), host.dp(8), host.dp(10), host.dp(8));

        final TextView playlistHeaderTitle = new TextView(ctx);
        result.playlistHeaderTitle = playlistHeaderTitle;
        playlistHeaderTitle.setText(ZhConverter.tr("出擊序列 (0)"));
        playlistHeaderTitle.setTextColor(Color.WHITE);
        playlistHeaderTitle.setTextSize(13.5f);
        playlistHeaderTitle.setTypeface(null, Typeface.BOLD);
        playlistHeaderTitle.setSingleLine(true);
        playlistHeaderTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        plHeader.addView(playlistHeaderTitle, new LinearLayout.LayoutParams(-2, -2));

        TextView queueLongPressHint = new TextView(ctx);
        queueLongPressHint.setText(ZhConverter.tr("長按2s抹除"));
        queueLongPressHint.setTextColor(Color.argb(155, 178, 198, 218));
        queueLongPressHint.setTextSize(9.5f);
        queueLongPressHint.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
        queueLongPressHint.setSingleLine(true);
        queueLongPressHint.setEllipsize(android.text.TextUtils.TruncateAt.END);
        queueLongPressHint.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(0, -2, 1f);
        hintLp.leftMargin = host.dp(6);
        hintLp.rightMargin = host.dp(6);
        plHeader.addView(queueLongPressHint, hintLp);

        Button btnLocateCurrent = host.makeDrawerChamferButton("追蹤同步", false, v -> host.scrollToCurrentInPlaylist());
        LinearLayout.LayoutParams locLp = new LinearLayout.LayoutParams(-2, host.dp(32));
        locLp.setMargins(0, 0, host.dp(5), 0);
        plHeader.addView(btnLocateCurrent, locLp);

        Button btnClearPl = host.makeDrawerChamferButton("解除序列", false, v -> host.confirmClearQueue());
        LinearLayout.LayoutParams clrLp = new LinearLayout.LayoutParams(-2, host.dp(32));
        clrLp.setMargins(host.dp(6), 0, 0, 0);
        plHeader.addView(btnClearPl, clrLp);

        queuePage.addView(plHeader, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout plFilterRow = new LinearLayout(ctx);
        plFilterRow.setOrientation(LinearLayout.HORIZONTAL);
        plFilterRow.setGravity(Gravity.CENTER_VERTICAL);
        plFilterRow.setBackgroundColor(Color.TRANSPARENT);
        plFilterRow.setPadding(host.dp(8), host.dp(6), host.dp(8), host.dp(6));

        final EditText playlistFilterInput = new EditText(ctx);
        result.playlistFilterInput = playlistFilterInput;
        playlistFilterInput.setHint("搜尋曲名 / 歌手 / 專輯…");
        playlistFilterInput.setHintTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        playlistFilterInput.setTextColor(Color.WHITE);
        playlistFilterInput.setTextSize(12);
        playlistFilterInput.setSingleLine(true);
        playlistFilterInput.setBackground(host.roundedBox(Color.rgb(28, 22, 46), host.dp(6)));
        playlistFilterInput.setPadding(host.dp(10), host.dp(6), host.dp(8), host.dp(6));
        playlistFilterInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                host.applyPlaylistFilter(s == null ? "" : s.toString());
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        plFilterRow.addView(playlistFilterInput, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView playlistFilterCountView = new TextView(ctx);
        result.playlistFilterCountView = playlistFilterCountView;
        playlistFilterCountView.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        playlistFilterCountView.setTypeface(Typeface.MONOSPACE);
        playlistFilterCountView.setTextSize(9.5f);
        playlistFilterCountView.setPadding(host.dp(6), 0, host.dp(2), 0);
        playlistFilterCountView.setVisibility(View.GONE);
        plFilterRow.addView(playlistFilterCountView, new LinearLayout.LayoutParams(-2, -2));

        final TextView playlistFilterClearBtn = new TextView(ctx);
        result.playlistFilterClearBtn = playlistFilterClearBtn;
        playlistFilterClearBtn.setText("✕");
        playlistFilterClearBtn.setTextColor(Color.rgb(255, 138, 128));
        playlistFilterClearBtn.setTextSize(13f);
        playlistFilterClearBtn.setGravity(Gravity.CENTER);
        playlistFilterClearBtn.setPadding(host.dp(8), host.dp(4), host.dp(8), host.dp(4));
        playlistFilterClearBtn.setVisibility(View.GONE);
        playlistFilterClearBtn.setContentDescription("清除搜尋條件");
        playlistFilterClearBtn.setOnClickListener(v -> playlistFilterInput.setText(""));
        plFilterRow.addView(playlistFilterClearBtn, new LinearLayout.LayoutParams(-2, -2));
        queuePage.addView(plFilterRow, new LinearLayout.LayoutParams(-1, -2));

        final ListView playlistListView = new ListView(ctx);
        result.playlistListView = playlistListView;
        playlistListView.setTag(ZhConverter.TAG_NO_CONVERT);
        playlistListView.setDividerHeight(1);
        playlistListView.setAdapter(host.createPlaylistAdapter());
        playlistListView.setOnItemClickListener((parent, view, pos, id) -> host.handlePlaylistRowClick(pos));
        playlistListView.setOnItemLongClickListener((parent, view, pos, id) -> host.handlePlaylistRowLongClick(pos));
        queuePage.addView(playlistListView, new LinearLayout.LayoutParams(-1, 0, 1f));

        plPanel.addView(queuePage, new LinearLayout.LayoutParams(-1, 0, 1f));

        // Tab 1: 精选档案 (Favorites)
        LinearLayout favPage = new LinearLayout(ctx);
        result.favPage = favPage;
        favPage.setOrientation(LinearLayout.VERTICAL);
        favPage.setVisibility(View.GONE);

        LinearLayout favHeader = new LinearLayout(ctx);
        favHeader.setOrientation(LinearLayout.HORIZONTAL);
        favHeader.setGravity(Gravity.CENTER_VERTICAL);
        favHeader.setBackgroundColor(Color.TRANSPARENT);
        favHeader.setPadding(host.dp(10), host.dp(8), host.dp(10), host.dp(8));

        final TextView favHeaderTitle = new TextView(ctx);
        result.favHeaderTitle = favHeaderTitle;
        favHeaderTitle.setText(ZhConverter.tr("精選檔案 (0)"));
        favHeaderTitle.setTextColor(Color.WHITE);
        favHeaderTitle.setTextSize(13.5f);
        favHeaderTitle.setTypeface(null, Typeface.BOLD);
        favHeaderTitle.setSingleLine(true);
        favHeaderTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        favHeader.addView(favHeaderTitle, new LinearLayout.LayoutParams(0, -2, 1f));

        final Button btnRecentList = host.makeDrawerChamferButton("最近", false, v -> host.toggleRecentFavMode());
        result.btnRecentList = btnRecentList;
        LinearLayout.LayoutParams recLp = new LinearLayout.LayoutParams(-2, host.dp(32));
        recLp.setMargins(0, 0, host.dp(4), 0);
        favHeader.addView(btnRecentList, recLp);

        final Button btnMostList = host.makeDrawerChamferButton("常聽", false, v -> host.toggleMostFavMode());
        result.btnMostList = btnMostList;
        LinearLayout.LayoutParams mostLp = new LinearLayout.LayoutParams(-2, host.dp(32));
        mostLp.setMargins(0, 0, host.dp(4), 0);
        favHeader.addView(btnMostList, mostLp);

        Button btnLocateFav = host.makeDrawerChamferButton("定位", false, v -> host.scrollToCurrentInFavorites(true));
        LinearLayout.LayoutParams lfvLp = new LinearLayout.LayoutParams(-2, host.dp(32));
        lfvLp.setMargins(0, 0, host.dp(4), 0);
        favHeader.addView(btnLocateFav, lfvLp);

        Button btnPlayAllFav = host.makeDrawerChamferButton("全部出擊", true, v -> host.playAllFavoritesFromCurrentTab());
        favHeader.addView(btnPlayAllFav, new LinearLayout.LayoutParams(-2, host.dp(32)));

        final Button btnClearFav = host.makeDrawerChamferButton("抹除", false, v -> host.confirmClearFavorites());
        result.btnClearFav = btnClearFav;
        LinearLayout.LayoutParams cfvLp = new LinearLayout.LayoutParams(-2, host.dp(32));
        cfvLp.setMargins(host.dp(6), 0, 0, 0);
        favHeader.addView(btnClearFav, cfvLp);
        favPage.addView(favHeader, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout favFilterRow = new LinearLayout(ctx);
        favFilterRow.setOrientation(LinearLayout.HORIZONTAL);
        favFilterRow.setBackgroundColor(Color.TRANSPARENT);
        favFilterRow.setPadding(host.dp(8), host.dp(6), host.dp(8), host.dp(6));

        final EditText favFilterInput = new EditText(ctx);
        result.favFilterInput = favFilterInput;
        favFilterInput.setHint("檢索精選檔案…");
        favFilterInput.setHintTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        favFilterInput.setTextColor(Color.WHITE);
        favFilterInput.setTextSize(12);
        favFilterInput.setSingleLine(true);
        favFilterInput.setBackground(host.roundedBox(Color.rgb(28, 22, 46), host.dp(6)));
        favFilterInput.setPadding(host.dp(10), host.dp(6), host.dp(10), host.dp(6));
        favFilterInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                host.applyFavFilter(s == null ? "" : s.toString());
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        favFilterRow.addView(favFilterInput, new LinearLayout.LayoutParams(-1, -2));
        favPage.addView(favFilterRow, new LinearLayout.LayoutParams(-1, -2));

        final ListView favListView = new ListView(ctx);
        result.favListView = favListView;
        favListView.setTag(ZhConverter.TAG_NO_CONVERT);
        favListView.setDividerHeight(1);
        favListView.setAdapter(host.createFavAdapter());
        favListView.setOnItemClickListener((parent, view, pos, id) -> host.handleFavRowClick(pos));
        favListView.setOnItemLongClickListener((parent, view, pos, id) -> host.handleFavRowLongClick(pos));
        favPage.addView(favListView, new LinearLayout.LayoutParams(-1, 0, 1f));
        plPanel.addView(favPage, new LinearLayout.LayoutParams(-1, 0, 1f));

        // Tab 2: 档案库 (reused drawerPanel content)
        libPage.setVisibility(View.GONE);
        libPage.setBackgroundColor(Color.TRANSPARENT);
        plPanel.addView(libPage, new LinearLayout.LayoutParams(-1, 0, 1f));

        playlistOverlay.addView(plPanel, new FrameLayout.LayoutParams(host.dp(430), -1, Gravity.RIGHT));
        return result;
    }
}
