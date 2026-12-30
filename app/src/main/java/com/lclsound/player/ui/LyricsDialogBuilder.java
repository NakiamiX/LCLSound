package com.lclsound.player.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.lclsound.player.EvaThemeViews;
import com.lclsound.player.ZhConverter;

/**
 * View factory for the lyrics search bar and the empty-lyrics panel with its inline
 * "同步歌詞" search entry (V240). All search, network and lyric state handling stays in
 * MainActivity; batch progress is tracked by {@link LyricsController}.
 */
public final class LyricsDialogBuilder {

    /** Explicit host contract implemented by MainActivity. */
    public interface Host {
        Context getContext();

        int dp(int v);

        int dp(float v);

        float hudText(float v);

        Button makeHexPillButton(String text, int fillColor, int strokeColor, View.OnClickListener click);

        Drawable makeThemeButtonBg(int fill, int stroke, float strokeDp);

        GradientDrawable roundedBox(int color, int radiusPx);

        int getUnitBtnFillColor(int alpha);

        int getUnitAccentStrokeColor();

        void onRunLyricsSearch(String query);

        void onHideSearchBar();

        void onSyncLyricsClicked();
    }

    /** Created search bar views handed back to MainActivity. */
    public static final class SearchBarResult {
        public LinearLayout searchBarRow;
        public EditText searchInput;
        public Button btnRunSearch;
        public Button btnCloseSearch;
    }

    private final Host host;

    public LyricsDialogBuilder(Host host) {
        this.host = host;
    }

    public SearchBarResult buildSearchBar() {
        final Context ctx = host.getContext();
        final SearchBarResult result = new SearchBarResult();

        final LinearLayout searchBarRow = new LinearLayout(ctx);
        result.searchBarRow = searchBarRow;
        searchBarRow.setOrientation(LinearLayout.HORIZONTAL);
        searchBarRow.setGravity(Gravity.CENTER_VERTICAL);
        searchBarRow.setVisibility(View.GONE);
        searchBarRow.setPadding(0, 0, 0, host.dp(4));

        final EditText searchInput = new EditText(ctx);
        result.searchInput = searchInput;
        searchInput.setHint("輸入關鍵詞接入 MAGI 檢索");
        searchInput.setHintTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        searchInput.setTextColor(Color.WHITE);
        searchInput.setTextSize(host.hudText(12));
        searchInput.setSingleLine(true);
        searchInput.setBackground(host.roundedBox(Color.argb(220, 18, 14, 34), host.dp(6)));
        searchInput.setPadding(host.dp(8), host.dp(5), host.dp(8), host.dp(5));
        searchBarRow.addView(searchInput, new LinearLayout.LayoutParams(0, -2, 1f));

        Button btnRunSearch = host.makeHexPillButton("檢索", Color.argb(185, 16, 13, 28), EvaThemeViews.COLOR_PURPLE,
                v -> host.onRunLyricsSearch(searchInput.getText().toString()));
        result.btnRunSearch = btnRunSearch;
        btnRunSearch.setBackground(host.makeThemeButtonBg(Color.argb(185, 16, 13, 28), EvaThemeViews.COLOR_PURPLE, 1.4f));
        btnRunSearch.setTextColor(Color.rgb(245, 243, 255));
        btnRunSearch.setTextSize(host.hudText(11.5f));
        btnRunSearch.setPadding(host.dp(12), 0, host.dp(12), 0);
        btnRunSearch.setMinWidth(0);
        btnRunSearch.setMinimumWidth(0);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(-2, host.dp(30));
        sLp.setMargins(host.dp(6), 0, 0, 0);
        searchBarRow.addView(btnRunSearch, sLp);

        Button btnCloseSearch = host.makeHexPillButton("✕", Color.argb(165, 16, 13, 28), EvaThemeViews.COLOR_PURPLE_DIM,
                v -> host.onHideSearchBar());
        result.btnCloseSearch = btnCloseSearch;
        btnCloseSearch.setBackground(host.makeThemeButtonBg(Color.argb(165, 16, 13, 28), EvaThemeViews.COLOR_PURPLE_DIM, 1.2f));
        btnCloseSearch.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        btnCloseSearch.setTextSize(host.hudText(11.5f));
        btnCloseSearch.setPadding(host.dp(10), 0, host.dp(10), 0);
        btnCloseSearch.setMinWidth(0);
        btnCloseSearch.setMinimumWidth(0);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(-2, host.dp(30));
        cLp.setMargins(host.dp(4), 0, 0, 0);
        searchBarRow.addView(btnCloseSearch, cLp);
        return result;
    }

    /** Builds the empty-lyrics placeholder with its inline "同步歌詞" search entry. */
    public LinearLayout buildEmptyLyricsPanel(String messageText, boolean centerEmpty) {
        final Context ctx = host.getContext();
        LinearLayout emptyWrap = new LinearLayout(ctx);
        emptyWrap.setTag("empty_lyrics_wrap");
        emptyWrap.setOrientation(LinearLayout.VERTICAL);
        emptyWrap.setGravity(centerEmpty ? Gravity.CENTER_HORIZONTAL : Gravity.LEFT);

        TextView emptyMsg = new TextView(ctx);
        emptyMsg.setText(ZhConverter.tr(messageText));
        emptyMsg.setTextColor(EvaThemeViews.COLOR_TEXT_MUTED);
        emptyMsg.setTextSize(host.hudText(13.5f));
        emptyMsg.setGravity(centerEmpty ? Gravity.CENTER : Gravity.LEFT);
        emptyMsg.setIncludeFontPadding(false);
        LinearLayout.LayoutParams msgLp = new LinearLayout.LayoutParams(-2, -2);
        msgLp.gravity = centerEmpty ? Gravity.CENTER_HORIZONTAL : Gravity.LEFT;
        emptyWrap.addView(emptyMsg, msgLp);

        int inlineFill = host.getUnitBtnFillColor(195);
        int inlineStroke = host.getUnitAccentStrokeColor();
        Button inlineBtn = host.makeHexPillButton(ZhConverter.tr("同步歌詞"),
                inlineFill, inlineStroke,
                v -> host.onSyncLyricsClicked());
        inlineBtn.setBackground(host.makeThemeButtonBg(inlineFill, inlineStroke, 1.4f));
        inlineBtn.setTextColor(Color.rgb(245, 243, 255));
        inlineBtn.setTextSize(host.hudText(12f));
        inlineBtn.setPadding(host.dp(18), 0, host.dp(18), 0);
        inlineBtn.setMinWidth(0);
        inlineBtn.setMinimumWidth(0);
        inlineBtn.setTag("inline_search_btn");
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(-2, host.dp(34));
        bLp.gravity = centerEmpty ? Gravity.CENTER_HORIZONTAL : Gravity.LEFT;
        bLp.setMargins(0, host.dp(12), 0, 0);
        emptyWrap.addView(inlineBtn, bLp);
        return emptyWrap;
    }
}
