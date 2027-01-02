package com.lclsound.player.layout;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.lclsound.player.ui.MainUiRefs;

/**
 * Arranges playback transport controls and utility buttons between wide (single-row)
 * and narrow/compact split-screen (two-row) dock layouts using shared MainUiRefs.
 */
public final class DockLayoutHelper {
    public interface Host {
        Context getUiContext();
        int dp(int value);
        boolean isCompactSplitUi();
        boolean isUltraShortSplitUi();
        void setNarrowDockUi(boolean narrow);
        void detachFromParent(View v);
    }

    private DockLayoutHelper() {}

    public static void apply(MainUiRefs refs, Host host, boolean narrowDock) {
        host.setNarrowDockUi(narrowDock);
        LinearLayout ctrlRow = refs.ctrlRow;
        LinearLayout ctrlRow2 = refs.ctrlRow2;
        if (ctrlRow == null || ctrlRow2 == null) return;

        host.detachFromParent(refs.leftZone);
        host.detachFromParent(refs.centerZone);
        host.detachFromParent(refs.rightZone);
        host.detachFromParent(refs.btnCombat);
        host.detachFromParent(refs.btnMode);
        host.detachFromParent(refs.btnFavorites);
        host.detachFromParent(refs.btnPlaylist);

        boolean tinySplit = host.isUltraShortSplitUi();
        boolean compactSplit = host.isCompactSplitUi();
        float fScale = host.getUiContext().getResources().getConfiguration().fontScale;
        float tinyDiv = (tinySplit && fScale > 1.0f) ? Math.min(fScale, 1.6f) : 1.0f;
        int sideW = compactSplit ? host.dp(tinySplit ? 60 : 78) : host.dp(82);
        int sideH = compactSplit ? host.dp(tinySplit ? 28 : 38) : host.dp(42);
        float sideSp = (compactSplit ? (tinySplit ? 12f : 14f) : 15f) / tinyDiv;
        int playSz = compactSplit ? host.dp(tinySplit ? 34 : 48) : host.dp(62);
        float playSp = (compactSplit ? (tinySplit ? 14f : 18f) : 21f) / tinyDiv;
        float timeSp = (compactSplit ? (tinySplit ? 9.5f : 10.5f) : 12f) / tinyDiv;

        if (refs.btnPrev != null) {
            refs.btnPrev.setLayoutParams(new LinearLayout.LayoutParams(sideW, sideH));
            refs.btnPrev.setTextSize(sideSp);
        }
        if (refs.btnNext != null) {
            refs.btnNext.setLayoutParams(new LinearLayout.LayoutParams(sideW, sideH));
            refs.btnNext.setTextSize(sideSp);
        }
        if (refs.btnPlay != null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(playSz, playSz);
            lp.setMargins(host.dp(compactSplit ? 10 : 12), 0, host.dp(compactSplit ? 10 : 12), 0);
            refs.btnPlay.setLayoutParams(lp);
            refs.btnPlay.setTextSize(playSp);
        }
        if (refs.timeCurView != null) refs.timeCurView.setTextSize(timeSp);
        if (refs.timeDurView != null) refs.timeDurView.setTextSize(timeSp);

        if (narrowDock) {
            ctrlRow.setGravity(Gravity.CENTER);
            ctrlRow.addView(refs.centerZone, new LinearLayout.LayoutParams(-2, -2));

            ctrlRow.setPadding(0, host.dp(tinySplit ? 0 : (compactSplit ? 6 : 4)), 0, 0);
            ctrlRow2.setPadding(0, host.dp(compactSplit ? 4 : 6), 0, 0);
            int btnH = compactSplit ? host.dp(32) : host.dp(38);
            int gap = host.dp(compactSplit ? 4 : 6);
            int hPad = host.dp(compactSplit ? 2 : 6);
            float bSp = compactSplit ? 10f : 11f;
            for (TextView b : new TextView[]{refs.btnCombat, refs.btnMode, refs.btnFavorites, refs.btnPlaylist}) {
                if (b != null) {
                    b.setSingleLine(true);
                    b.setTextSize(bSp);
                    b.setPadding(hPad, 0, hPad, 0);
                }
            }
            ctrlRow2.setVisibility(compactSplit ? View.GONE : View.VISIBLE);
            LinearLayout.LayoutParams u1 = new LinearLayout.LayoutParams(0, btnH, 1f);
            LinearLayout.LayoutParams u2 = new LinearLayout.LayoutParams(0, btnH, 1f);
            u2.setMargins(gap, 0, 0, 0);
            LinearLayout.LayoutParams u3 = new LinearLayout.LayoutParams(0, btnH, 1f);
            u3.setMargins(gap, 0, 0, 0);
            LinearLayout.LayoutParams u4 = new LinearLayout.LayoutParams(0, btnH, 1f);
            u4.setMargins(gap, 0, 0, 0);
            ctrlRow2.addView(refs.btnCombat, u1);
            ctrlRow2.addView(refs.btnMode, u2);
            ctrlRow2.addView(refs.btnFavorites, u3);
            ctrlRow2.addView(refs.btnPlaylist, u4);
        } else {
            ctrlRow.setPadding(0, host.dp(4), 0, 0);
            ctrlRow2.setPadding(0, host.dp(6), 0, 0);
            for (TextView b : new TextView[]{refs.btnCombat, refs.btnMode, refs.btnFavorites, refs.btnPlaylist}) {
                if (b != null) {
                    b.setSingleLine(true);
                    b.setTextSize(11f);
                    b.setPadding(host.dp(6), 0, host.dp(6), 0);
                }
            }
            ctrlRow2.setVisibility(View.GONE);
            ctrlRow.setGravity(Gravity.CENTER_VERTICAL);

            if (refs.leftZone instanceof LinearLayout) {
                LinearLayout lz = (LinearLayout) refs.leftZone;
                lz.addView(refs.btnCombat, new LinearLayout.LayoutParams(host.dp(106), host.dp(42)));
                LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(host.dp(84), host.dp(42));
                mLp.setMargins(host.dp(8), 0, 0, 0);
                lz.addView(refs.btnMode, mLp);
            }
            if (refs.rightZone instanceof LinearLayout) {
                LinearLayout rz = (LinearLayout) refs.rightZone;
                rz.addView(refs.btnFavorites, new LinearLayout.LayoutParams(host.dp(100), host.dp(42)));
                LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(host.dp(112), host.dp(42));
                pLp.setMargins(host.dp(8), 0, 0, 0);
                rz.addView(refs.btnPlaylist, pLp);
            }

            ctrlRow.addView(refs.leftZone, new LinearLayout.LayoutParams(0, -2, 1f));
            ctrlRow.addView(refs.centerZone, new LinearLayout.LayoutParams(-2, -2));
            ctrlRow.addView(refs.rightZone, new LinearLayout.LayoutParams(0, -2, 1f));
        }
    }
}
