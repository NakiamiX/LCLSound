package com.lclsound.player.cover;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.lclsound.player.CoverRollStore;
import com.lclsound.player.OnlineLyricsHelper;
import com.lclsound.player.TrackMetaOverrideStore;
import com.lclsound.player.ZhConverter;

/**
 * Self-contained dialog helper for editing local track metadata overrides
 * (title/artist/album) and picking/clearing manual locked cover images.
 */
public final class TrackEditDialogHelper {
    public interface Host {
        Context getUiContext();
        int dp(int value);
        String getLoadedTrackPath();
        void setPendingManualCoverStatus(TextView statusView);
        TextView getPendingManualCoverStatus();
        void onPickManualCover(String path);
        void cleanupPrivateManualCover(String path);
        void reloadTrackDisplayAfterEdit(String path);
        void scheduleOnlineLyricsSearch(String query, long delayMs);
        void showResetConfirmDialog(Runnable onConfirm);
        void showToast(String message);
    }

    private TrackEditDialogHelper() {}

    public static void show(final Host host, final String path,
                            String curTitle, String curArtist, String curAlbum) {
        if (path == null || path.isEmpty()) return;
        final Context ctx = host.getUiContext();
        final TrackMetaOverrideStore ovStore = TrackMetaOverrideStore.getInstance(ctx);
        final CoverRollStore rollStore = CoverRollStore.getInstance(ctx);
        TrackMetaOverrideStore.Record existingOv = ovStore != null ? ovStore.get(path) : null;
        CoverRollStore.RollRecord existingRoll = rollStore != null ? rollStore.get(path) : null;

        String initTitle = (existingOv != null && !existingOv.title.isEmpty()) ? existingOv.title : (curTitle == null ? "" : curTitle);
        String initArtist = (existingOv != null && !existingOv.artist.isEmpty()) ? existingOv.artist : (curArtist == null ? "" : curArtist);
        String initAlbum = (existingOv != null && !existingOv.album.isEmpty()) ? existingOv.album : (curAlbum == null ? "" : curAlbum);

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(host.dp(18), host.dp(12), host.dp(18), host.dp(8));

        final EditText etTitle = new EditText(ctx);
        etTitle.setHint(ZhConverter.tr("歌名（留空則使用原檔案資訊）"));
        etTitle.setText(initTitle);
        etTitle.setSingleLine(true);
        box.addView(etTitle);

        final EditText etArtist = new EditText(ctx);
        etArtist.setHint(ZhConverter.tr("歌手（留空則使用原檔案資訊）"));
        etArtist.setText(initArtist);
        etArtist.setSingleLine(true);
        box.addView(etArtist);

        final EditText etAlbum = new EditText(ctx);
        etAlbum.setHint(ZhConverter.tr("專輯（留空則使用原檔案資訊）"));
        etAlbum.setText(initAlbum);
        etAlbum.setSingleLine(true);
        box.addView(etAlbum);

        LinearLayout assistRow = new LinearLayout(ctx);
        assistRow.setOrientation(LinearLayout.HORIZONTAL);
        assistRow.setPadding(0, host.dp(8), 0, host.dp(4));

        Button btnClean = new Button(ctx);
        btnClean.setText(ZhConverter.tr("清洗雜詞"));
        btnClean.setAllCaps(false);
        btnClean.setOnClickListener(v -> {
            String cleaned = TrackMetaOverrideStore.cleanVideoTitle(etTitle.getText().toString());
            if (etArtist.getText().toString().trim().isEmpty()) {
                String[] pair = TrackMetaOverrideStore.splitArtistTitle(cleaned);
                if (pair != null) {
                    etArtist.setText(pair[0]);
                    etTitle.setText(pair[1]);
                    return;
                }
            }
            etTitle.setText(cleaned);
        });
        assistRow.addView(btnClean, new LinearLayout.LayoutParams(0, -2, 1f));

        Button btnSwap = new Button(ctx);
        btnSwap.setText(ZhConverter.tr("互換歌名/歌手"));
        btnSwap.setAllCaps(false);
        btnSwap.setOnClickListener(v -> {
            String t = etTitle.getText().toString();
            String a = etArtist.getText().toString();
            etTitle.setText(a);
            etArtist.setText(t);
        });
        assistRow.addView(btnSwap, new LinearLayout.LayoutParams(0, -2, 1f));
        box.addView(assistRow);

        final TextView coverStatus = new TextView(ctx);
        boolean hasManualCover = existingRoll != null && existingRoll.manualLocked && !existingRoll.manualCoverUri.isEmpty();
        coverStatus.setText(ZhConverter.tr(hasManualCover ? "封面狀態：已鎖定自訂封面" : "封面狀態：目前使用自動封面"));
        coverStatus.setTextSize(12f);
        coverStatus.setPadding(0, host.dp(8), 0, host.dp(4));
        box.addView(coverStatus);
        host.setPendingManualCoverStatus(coverStatus);

        LinearLayout coverRow = new LinearLayout(ctx);
        coverRow.setOrientation(LinearLayout.HORIZONTAL);

        Button btnPickCover = new Button(ctx);
        btnPickCover.setText(ZhConverter.tr("選擇封面"));
        btnPickCover.setAllCaps(false);
        btnPickCover.setOnClickListener(v -> host.onPickManualCover(path));
        coverRow.addView(btnPickCover, new LinearLayout.LayoutParams(0, -2, 1f));

        Button btnClearCover = new Button(ctx);
        btnClearCover.setText(ZhConverter.tr("清除封面"));
        btnClearCover.setAllCaps(false);
        btnClearCover.setOnClickListener(v -> {
            if (rollStore != null) rollStore.clearManualCover(path);
            host.cleanupPrivateManualCover(path);
            coverStatus.setText(ZhConverter.tr("封面狀態：目前使用自動封面"));
            host.reloadTrackDisplayAfterEdit(path);
            host.showToast(ZhConverter.tr("已恢復自動封面"));
        });
        coverRow.addView(btnClearCover, new LinearLayout.LayoutParams(0, -2, 1f));
        box.addView(coverRow);

        ScrollView sv = new ScrollView(ctx);
        sv.addView(box);

        AlertDialog dialog = new AlertDialog.Builder(ctx)
                .setTitle(ZhConverter.tr("編輯歌曲資訊與封面"))
                .setView(sv)
                .setPositiveButton(ZhConverter.tr("儲存並重搜歌詞"), (d, w) -> {
                    String newT = etTitle.getText().toString().trim();
                    String newA = etArtist.getText().toString().trim();
                    String newAl = etAlbum.getText().toString().trim();
                    boolean saved = ovStore != null && ovStore.save(path, newT, newA, newAl);
                    if (!saved) {
                        host.showToast(ZhConverter.tr("儲存本地資訊覆寫失敗"));
                        return;
                    }
                    host.reloadTrackDisplayAfterEdit(path);
                    if (path.equals(host.getLoadedTrackPath())) {
                        String q = !newT.isEmpty() ? OnlineLyricsHelper.cleanTitle(newT) : null;
                        if (q != null && !newA.isEmpty() && !newA.contains("未登錄")) {
                            q = newA + " " + q;
                        }
                        host.scheduleOnlineLyricsSearch(q, 280L);
                    }
                    host.showToast(ZhConverter.tr("已儲存本地資訊覆寫"));
                })
                .setNeutralButton(ZhConverter.tr("僅儲存"), (d, w) -> {
                    boolean saved = ovStore != null && ovStore.save(
                            path, etTitle.getText().toString(), etArtist.getText().toString(), etAlbum.getText().toString());
                    if (!saved) {
                        host.showToast(ZhConverter.tr("儲存本地資訊覆寫失敗"));
                        return;
                    }
                    host.reloadTrackDisplayAfterEdit(path);
                    host.showToast(ZhConverter.tr("已儲存本地資訊覆寫"));
                })
                .setNegativeButton(ZhConverter.tr("恢復預設"), (d, w) ->
                        host.showResetConfirmDialog(() -> {
                            if (ovStore != null) ovStore.delete(path);
                            if (rollStore != null) rollStore.clearManualCover(path);
                            host.cleanupPrivateManualCover(path);
                            host.reloadTrackDisplayAfterEdit(path);
                            host.showToast(ZhConverter.tr("已恢復原檔案資訊與自動封面"));
                        }))
                .create();
        dialog.setOnDismissListener(d -> {
            if (host.getPendingManualCoverStatus() == coverStatus) {
                host.setPendingManualCoverStatus(null);
            }
        });
        dialog.show();
    }
}
