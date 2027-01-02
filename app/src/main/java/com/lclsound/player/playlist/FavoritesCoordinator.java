package com.lclsound.player.playlist;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;

import com.lclsound.player.PlaybackHistoryStore;
import com.lclsound.player.PlayerService;
import com.lclsound.player.ZhConverter;
import com.lclsound.player.bridge.PlayerCommandBridge;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates Favorites / Recent / Most-Played row click and long-press actions.
 * Communicates with PlayerService strictly via PlayerCommandBridge.
 */
public final class FavoritesCoordinator {
    public static final class FavItem {
        public final String path;
        public final String title;
        public final String artist;
        public final String album;

        public FavItem(String path, String title, String artist, String album) {
            this.path = path;
            this.title = title;
            this.artist = artist;
            this.album = album;
        }
    }

    public interface Host {
        Context getUiContext();
        PlayerCommandBridge bridge();
        int getFavViewMode();
        List<String> getFavorites();
        List<String> getRecentPaths();
        List<String> getMostPlayedPaths();
        void showTrackEditDialog(String path, String title, String artist, String album);
        void refreshFavoriteIndicators();
        void refreshFavoritesData();
        void closePlaylistDrawer();
        void showToast(String message);
    }

    private final Host host;

    public FavoritesCoordinator(Host host) {
        this.host = host;
    }

    public void handleRowClick(List<FavItem> rows, int pos) {
        if (rows == null || pos < 0 || pos >= rows.size()) return;
        ArrayList<String> favs = new ArrayList<>(rows.size());
        for (FavItem r : rows) favs.add(r.path);
        int mode = host.getFavViewMode();
        Intent pi = new Intent(host.getUiContext(), PlayerService.class);
        pi.setAction(PlayerService.ACTION_PLAY_TEMP_LIST);
        pi.putExtra("source", mode == 1 ? "recent" : (mode == 2 ? "most" : "favorites"));
        pi.putStringArrayListExtra("paths", favs);
        pi.putExtra("index", pos);
        host.bridge().sendPlayerCmd(pi);
        host.closePlaylistDrawer();
    }

    public boolean handleRowLongClick(List<FavItem> rows, int pos) {
        if (rows == null || pos < 0 || pos >= rows.size()) return false;
        final FavItem row = rows.get(pos);
        final int mode = host.getFavViewMode();
        final List<String> favs = host.getFavorites();
        final boolean isFav = favs != null && favs.contains(row.path);
        final String secondAction = (mode == 0)
                ? ZhConverter.tr("移出精選")
                : (isFav ? ZhConverter.tr("移出精選") : ZhConverter.tr("加入精選"));
        final String[] opts = (mode == 0)
                ? new String[]{ ZhConverter.tr("編輯歌曲資訊與封面"), secondAction }
                : new String[]{ ZhConverter.tr("編輯歌曲資訊與封面"), secondAction, ZhConverter.tr("從播放歷史移除") };
        final Context ctx = host.getUiContext();
        new AlertDialog.Builder(ctx)
                .setTitle(row.title)
                .setItems(opts, (d, which) -> {
                    if (which == 0) {
                        host.showTrackEditDialog(row.path, row.title, row.artist, row.album);
                    } else if (which == 1) {
                        Intent fi = new Intent(ctx, PlayerService.class);
                        fi.setAction(PlayerService.ACTION_TOGGLE_FAV);
                        fi.putExtra("path", row.path);
                        host.bridge().sendPlayerCmd(fi);
                        if (mode == 0 && favs != null) {
                            favs.remove(row.path);
                            host.refreshFavoriteIndicators();
                            host.refreshFavoritesData();
                        }
                        host.showToast(secondAction + "：" + row.title);
                    } else if (which == 2) {
                        try {
                            PlaybackHistoryStore hs = new PlaybackHistoryStore(ctx);
                            hs.removePath(row.path);
                        } catch (Throwable ignored) {}
                        List<String> recent = host.getRecentPaths();
                        List<String> most = host.getMostPlayedPaths();
                        if (recent != null) recent.remove(row.path);
                        if (most != null) most.remove(row.path);
                        host.refreshFavoritesData();
                        host.showToast(ZhConverter.tr("已從播放歷史移除：") + row.title);
                    }
                })
                .show();
        return true;
    }
}
