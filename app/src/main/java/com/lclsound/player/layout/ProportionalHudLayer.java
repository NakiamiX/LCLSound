package com.lclsound.player.layout;

import com.lclsound.player.MagiHudBackgroundView;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.lclsound.player.EvaThemeViews;

/**
 * Constrains both onMeasure & onLayout by exact HUD percentages so ScrollView lyrics,
 * middle info/spectrum, top-right NERV emblem, and bottom controls align cleanly.
 */
public final class ProportionalHudLayer extends FrameLayout {
    private int uiTheme = EvaThemeViews.THEME_UNIT_00;
    private View gearView;
    private View nervView;
    private View midPanel;
    private View rightPanel;
    private View bottomPanel;
    private MagiHudBackgroundView hudBgRef;
    private View playBtnRef;
    private View discTapView;
    public interface LayoutModeListener {
        void onLayoutModeChanged(boolean portrait, boolean narrowDock, boolean compactSplit, boolean ultraShortSplit);
    }

    private boolean portraitLyricsExpanded = false;
    private boolean rightPanelListMode = false;

    public void setRightPanelListMode(boolean showList) {
        if (this.rightPanelListMode != showList) {
            this.rightPanelListMode = showList;
            requestLayout();
        }
    }
    private boolean combatExpanded = false;
    private boolean portraitCombatActive = false;

    public void setPortraitCombatActive(boolean active) {
        if (this.portraitCombatActive != active) {
            this.portraitCombatActive = active;
            requestLayout();
        }
    }
    private LayoutModeListener layoutModeListener;
    private Boolean lastNotifiedPortrait;
    private Boolean lastNotifiedNarrowDock;
    private Boolean lastNotifiedCompactSplit;
    private Boolean lastNotifiedUltraShort;

    public void setLayoutModeListener(LayoutModeListener listener) {
        this.layoutModeListener = listener;
    }

    public ProportionalHudLayer(Context ctx) {
        super(ctx);
    }

    public void setUiTheme(int theme) {
        this.uiTheme = theme;
        requestLayout();
    }

    public void setPortraitLyricsExpanded(boolean expanded) {
        if (this.portraitLyricsExpanded != expanded) {
            this.portraitLyricsExpanded = expanded;
            requestLayout();
        }
    }

    public void setCombatExpanded(boolean expanded) {
        if (this.combatExpanded != expanded) {
            this.combatExpanded = expanded;
            requestLayout();
        }
    }

    public void bindRegions(View gear, View nerv, View mid, View right, View bottom, View discTap) {
        this.gearView = gear;
        this.nervView = nerv;
        this.midPanel = mid;
        this.rightPanel = right;
        this.bottomPanel = bottom;
        this.discTapView = discTap;
    }

    public void bindHudBackground(MagiHudBackgroundView bg) {
        this.hudBgRef = bg;
    }

    public void bindPlayButton(View playBtn) {
        this.playBtnRef = playBtn;
    }


    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int h = MeasureSpec.getSize(heightMeasureSpec);
        setMeasuredDimension(w, h);
        if (w <= 0 || h <= 0) return;
        boolean portrait = h > w;
        boolean isFloat = true; // All 3 unit themes share the unified floating skeleton

        float dpLocal = getResources().getDisplayMetrics().density;
        int nervH = Math.round((portrait ? 46f : 56f) * dpLocal);
        int nervW = Math.round(nervH * 420f / 393f);
        boolean isTextSys = (uiTheme != EvaThemeViews.THEME_UNIT_00);
        int gW = Math.round((isTextSys ? 58f : 28f) * dpLocal);
        int gH = Math.round((isTextSys ? 22f : 28f) * dpLocal);
        if (gearView != null) {
            gearView.measure(
                    MeasureSpec.makeMeasureSpec(gW, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(gH, MeasureSpec.EXACTLY));
        }
        if (nervView != null) {
            nervView.measure(
                    MeasureSpec.makeMeasureSpec(nervW, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(nervH, MeasureSpec.EXACTLY));
        }
        if (midPanel != null) {
            float mw = portrait ? 0.88f : (isFloat ? (0.955f - 0.415f) : (0.650f - 0.345f));
            float mh = portrait ? (isFloat ? 0.160f : 0.185f) : (isFloat ? (0.395f - 0.155f) : (0.730f - 0.220f));
            midPanel.measure(
                    MeasureSpec.makeMeasureSpec(Math.round(w * mw), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(Math.round(h * mh), MeasureSpec.EXACTLY));
        }
        if (rightPanel != null) {
            float pRightH = portraitLyricsExpanded ? 0.640f : (portraitCombatActive ? 0.330f : (isFloat ? 0.165f : 0.145f));
            boolean wideLandM = (w >= h * 1.9f);
            boolean dockHiddenM = (bottomPanel == null || bottomPanel.getVisibility() == View.GONE);
            float lRightW = combatExpanded
                    ? ((wideLandM ? 0.935f : 0.945f) - (wideLandM ? 0.44f : 0.425f))
                    : (isFloat ? ((wideLandM ? 0.90f : 0.935f) - (wideLandM ? 0.44f : 0.415f)) : (0.975f - 0.665f));
            float lRightH = combatExpanded
                    ? (dockHiddenM ? (0.865f - 0.145f) : (0.735f - 0.195f))
                    : (isFloat ? (dockHiddenM ? (0.880f - 0.145f) : (0.735f - 0.414f)) : (0.725f - 0.27f));
            rightPanel.measure(
                    MeasureSpec.makeMeasureSpec(Math.round(w * (portrait ? 0.88f : lRightW)), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(Math.round(h * (portrait ? pRightH : lRightH)), MeasureSpec.EXACTLY));
        }
        if (discTapView != null) {
            int tw = Math.round(w * (portrait ? 0.62f : 0.29f));
            int th = Math.round(h * (portrait ? 0.34f : 0.50f));
            discTapView.measure(
                    MeasureSpec.makeMeasureSpec(tw, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(th, MeasureSpec.EXACTLY));
        }
        if (bottomPanel != null) {
            float bw = isFloat ? (0.945f - 0.055f) : (portrait ? 0.92f : (0.968f - 0.032f));
            float bh = isFloat ? (portrait ? (0.962f - 0.778f) : (0.962f - 0.768f)) : (portrait ? 0.205f : (0.975f - 0.752f));
            bottomPanel.measure(
                    MeasureSpec.makeMeasureSpec(Math.round(w * bw), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(Math.round(h * bh), MeasureSpec.EXACTLY));
        }
    }

    private void layoutExact(View v, int l, int t, int r, int b) {
        int tw = Math.max(0, r - l);
        int th = Math.max(0, b - t);
        if (v.getMeasuredWidth() != tw || v.getMeasuredHeight() != th) {
            v.measure(
                    MeasureSpec.makeMeasureSpec(tw, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(th, MeasureSpec.EXACTLY));
        }
        v.layout(l, t, r, b);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int w = right - left;
        int h = bottom - top;
        if (w <= 0 || h <= 0) return;
        boolean portrait = h > w;
        boolean isFloat = true; // All 3 unit themes share the unified floating skeleton

        float dpLocal = getResources().getDisplayMetrics().density;
        boolean widePortraitFold = portrait && ((float) w / h) >= 0.65f;
        boolean foldTriLand = !portrait && ((float) w / h) <= 1.52f && Math.min(w, h) >= Math.round(520f * dpLocal);
        boolean compactPortraitSplit = portrait && h < Math.round(540f * dpLocal);
        int safeHLocal = Math.max(1, h - getPaddingTop() - getPaddingBottom());
        boolean ultraShortSplit = !portrait && (safeHLocal < Math.round(340f * dpLocal)
                || (w < Math.round(560f * dpLocal) && safeHLocal < Math.round(430f * dpLocal)));
        boolean narrowDock = portrait || w < Math.round(560f * dpLocal);
        boolean compactSplit = compactPortraitSplit || ultraShortSplit || (portrait && h < Math.round(620f * dpLocal));
        if (layoutModeListener != null) {
            if (lastNotifiedPortrait == null
                    || lastNotifiedPortrait != portrait
                    || lastNotifiedNarrowDock != narrowDock
                    || lastNotifiedCompactSplit != compactSplit
                    || lastNotifiedUltraShort != ultraShortSplit) {
                lastNotifiedPortrait = portrait;
                lastNotifiedNarrowDock = narrowDock;
                lastNotifiedCompactSplit = compactSplit;
                lastNotifiedUltraShort = ultraShortSplit;
                final LayoutModeListener listener = layoutModeListener;
                final boolean fp = portrait, fn = narrowDock, fc = compactSplit, fu = ultraShortSplit;
                post(() -> listener.onLayoutModeChanged(fp, fn, fc, fu));
            }
        }
        int nervW = nervView != null ? nervView.getMeasuredWidth() : Math.round(49f * dpLocal);
        int nervH = nervView != null ? nervView.getMeasuredHeight() : Math.round(46f * dpLocal);
        int pL = getPaddingLeft();
        int pT = getPaddingTop();
        int pR = getPaddingRight();
        int pB = getPaddingBottom();
        int nervRight = w - pR - Math.round(16f * dpLocal);
        int nervLeft = nervRight - nervW;
        int nervTop = pT + Math.round((portrait ? 12f : 8f) * dpLocal);
        if (nervView != null) {
            nervView.layout(nervLeft, nervTop, nervRight, nervTop + nervH);
        }
        if (gearView != null) {
            int gW = gearView.getMeasuredWidth();
            int gH = gearView.getMeasuredHeight();
            int gx = nervLeft - Math.round(10f * dpLocal) - gW;
            int gy = (uiTheme != EvaThemeViews.THEME_UNIT_00)
                    ? (nervTop + nervH - gH - Math.round(2f * dpLocal))
                    : (nervTop + (nervH - gH) / 2);
            gearView.layout(gx, gy, gx + gW, gy + gH);
        }
        int maxBotSafe = h - pB - Math.round(6f * dpLocal);
        int pDockTop;
        int pDockBot = Math.min(Math.round(h * 0.954f), maxBotSafe);
        boolean slimDock = compactSplit;
        if (portrait) {
            if (slimDock) {
                int exactDockH = Math.round(98f * dpLocal);
                pDockTop = Math.max(Math.round(h * 0.640f), pDockBot - exactDockH);
            } else {
                int minDockH = Math.round(136f * dpLocal);
                pDockTop = Math.min(Math.round(h * 0.790f), Math.max(Math.round(h * 0.640f), pDockBot - minDockH));
            }
        } else {
            int lDockBot = Math.min(Math.round(h * 0.962f), maxBotSafe);
            pDockTop = ultraShortSplit
                    ? Math.max(Math.round(h * 0.680f), lDockBot - Math.round(74f * dpLocal))
                    : (narrowDock
                        ? Math.min(Math.round(h * 0.690f), Math.max(Math.round(h * 0.620f), lDockBot - Math.round(112f * dpLocal)))
                        : Math.round(h * 0.768f));
            pDockBot = lDockBot;
        }
        int computedMidBot = 0;
        if (midPanel != null) {
            if (ultraShortSplit || rightPanelListMode) {
                midPanel.setVisibility(View.GONE);
            } else if (combatExpanded || (portrait && portraitCombatActive)) {
                midPanel.setVisibility(View.INVISIBLE);
            } else {
                if (midPanel.getVisibility() != View.VISIBLE) midPanel.setVisibility(View.VISIBLE);
            }
            if (portrait) {
                if (compactPortraitSplit) {
                    int mTopP = Math.round(h * 0.372f);
                    int mBotP = Math.max(Math.round(h * 0.558f), mTopP + Math.round(98f * dpLocal));
                    computedMidBot = mBotP;
                    layoutExact(midPanel, Math.round(w * 0.05f), mTopP,
                            Math.round(w * 0.95f), mBotP);
                } else if (widePortraitFold) {
                    computedMidBot = Math.round(h * 0.562f);
                    layoutExact(midPanel, Math.round(w * 0.10f), Math.round(h * 0.452f),
                            Math.round(w * 0.90f), computedMidBot);
                } else {
                    int mTopP = Math.round(h * (isFloat ? 0.415f : 0.428f));
                    int mBotP = Math.max(Math.round(h * (isFloat ? 0.562f : 0.613f)), mTopP + Math.round(118f * dpLocal));
                    computedMidBot = mBotP;
                    layoutExact(midPanel, Math.round(w * 0.06f), mTopP,
                            Math.round(w * 0.94f), mBotP);
                }
            } else if (isFloat && !ultraShortSplit) {
                boolean wideLand = (w >= h * 1.9f);
                int mLeft = Math.round(w * (wideLand ? 0.44f : 0.415f));
                int mRight = Math.min(Math.round(w * (wideLand ? 0.90f : 0.935f)), w - pR - Math.round(14f * dpLocal));
                int mTop = foldTriLand
                        ? Math.max(Math.round(h * 0.195f), pT + Math.round(14f * dpLocal))
                        : Math.max(Math.round(h * 0.155f), pT + Math.round(10f * dpLocal));
                int mBot = Math.round(h * (foldTriLand ? 0.405f : 0.395f));
                computedMidBot = mBot;
                layoutExact(midPanel, mLeft, mTop, mRight, mBot);
            } else {
                computedMidBot = Math.round(h * 0.730f);
                midPanel.layout(Math.round(w * 0.345f), Math.round(h * 0.220f),
                        Math.round(w * 0.650f), computedMidBot);
            }
        }
        if (rightPanel != null) {
            if (portrait) {
                if (rightPanel.getVisibility() != View.VISIBLE) rightPanel.setVisibility(View.VISIBLE);
                boolean dockHidden = (bottomPanel == null || bottomPanel.getVisibility() == View.GONE);
                int rSafeBot = dockHidden
                        ? Math.round(h * 0.895f)
                        : Math.min(Math.round(h * (widePortraitFold ? 0.768f : (compactPortraitSplit ? 0.758f : 0.762f))), pDockTop - Math.round(6f * dpLocal));
                if (compactPortraitSplit) {
                    int rTop = portraitLyricsExpanded
                            ? Math.round(h * 0.100f)
                            : (rightPanelListMode
                                    ? Math.round(h * 0.405f)
                                    : (portraitCombatActive
                                            ? Math.round(h * 0.382f)
                                            : Math.min(rSafeBot, Math.max(Math.round(h * 0.566f), computedMidBot + Math.round(4f * dpLocal)))));
                    layoutExact(rightPanel, Math.round(w * 0.05f), rTop,
                            Math.round(w * 0.95f), rSafeBot);
                } else if (widePortraitFold) {
                    int rTop = portraitLyricsExpanded
                            ? Math.round(h * 0.115f)
                            : (rightPanelListMode
                                    ? Math.round(h * 0.480f)
                                    : (portraitCombatActive ? Math.round(h * 0.452f) : Math.round(h * 0.566f)));
                    layoutExact(rightPanel, Math.round(w * 0.10f), rTop,
                            Math.round(w * 0.90f), Math.max(rTop + Math.round(40f * dpLocal), rSafeBot));
                } else {
                    int rTop = portraitLyricsExpanded
                            ? Math.round(h * 0.120f)
                            : (rightPanelListMode
                                    ? Math.round(h * 0.468f)
                                    : (portraitCombatActive
                                            ? Math.round(h * 0.432f)
                                            : Math.min(rSafeBot, Math.max(Math.round(h * (isFloat ? 0.568f : 0.615f)), computedMidBot + Math.round(6f * dpLocal)))));
                    layoutExact(rightPanel, Math.round(w * 0.06f), rTop,
                            Math.round(w * 0.94f), rSafeBot);
                }
            } else if (combatExpanded) {
                boolean wideLandC = (w >= h * 1.9f);
                boolean dockHiddenC = (bottomPanel == null || bottomPanel.getVisibility() == View.GONE);
                int cLeft = Math.round(w * (wideLandC ? 0.44f : 0.425f));
                int cRight = Math.min(Math.round(w * (wideLandC ? 0.935f : 0.945f)), w - pR - Math.round(16f * dpLocal));
                int cTop = dockHiddenC ? Math.max(Math.round(h * 0.145f), pT + Math.round(12f * dpLocal)) : Math.round(h * 0.195f);
                int cBot = dockHiddenC ? Math.round(h * 0.865f) : Math.round(h * 0.735f);
                layoutExact(rightPanel, cLeft, cTop, cRight, cBot);
            } else if (isFloat) {
                if (rightPanel.getVisibility() != View.VISIBLE) rightPanel.setVisibility(View.VISIBLE);
                boolean wideLand = (w >= h * 1.9f);
                int rLeft = Math.round(w * (wideLand ? 0.44f : 0.415f));
                int rRight = Math.min(Math.round(w * (wideLand ? 0.90f : 0.935f)), w - pR - Math.round(14f * dpLocal));
                boolean dockHiddenL = (bottomPanel == null || bottomPanel.getVisibility() == View.GONE);
                if (ultraShortSplit) {
                    int rTopL = Math.max(Math.round(h * 0.180f), pT + Math.round(44f * dpLocal));
                    int rBotL = dockHiddenL
                            ? Math.round(h * 0.90f)
                            : Math.max(rTopL + Math.round(40f * dpLocal), pDockTop - Math.round(8f * dpLocal));
                    layoutExact(rightPanel, rLeft, rTopL, rRight, rBotL);
                } else {
                    boolean midHidden = rightPanelListMode || (midPanel != null && midPanel.getVisibility() == View.GONE);
                    int rBotL = dockHiddenL
                            ? Math.round(h * 0.880f)
                            : (narrowDock ? Math.min(Math.round(h * 0.675f), pDockTop - Math.round(6f * dpLocal)) : Math.round(h * 0.735f));
                    int rTopL = midHidden
                            ? Math.max(Math.round(h * (dockHiddenL ? 0.145f : (foldTriLand ? 0.195f : 0.155f))), pT + Math.round(12f * dpLocal))
                            : Math.min(rBotL, Math.max(Math.round(h * 0.414f), computedMidBot + Math.round(4f * dpLocal)));
                    layoutExact(rightPanel, rLeft, rTopL, rRight, rBotL);
                }
            } else {
                rightPanel.layout(Math.round(w * 0.665f), Math.round(h * 0.27f),
                        Math.round(w * 0.970f), Math.round(h * 0.725f));
            }
        }
        if (discTapView != null) {
            if (portrait) {
                discTapView.layout(Math.round(w * (compactPortraitSplit ? 0.22f : 0.15f)),
                        Math.round(h * 0.085f),
                        Math.round(w * (compactPortraitSplit ? 0.78f : 0.85f)),
                        Math.round(h * (compactPortraitSplit ? 0.375f : 0.435f)));
            } else {
                int tLeft = Math.max(Math.round(w * 0.035f), pL + Math.round(12f * dpLocal));
                int tTop = Math.max(Math.round(h * 0.20f), pT + Math.round(46f * dpLocal));
                discTapView.layout(tLeft, tTop,
                        Math.max(tLeft + Math.round(120f * dpLocal), Math.round(w * 0.345f)), Math.round(h * 0.72f));
            }
        }
        if (hudBgRef != null) {
            boolean dockHiddenHud = (bottomPanel == null || bottomPanel.getVisibility() == View.GONE);
            if (!dockHiddenHud && isFloat && (slimDock || narrowDock)) {
                float dockPad = ultraShortSplit ? 2f * dpLocal : 4f * dpLocal;
                hudBgRef.setDockBounds(Math.max(0f, pDockTop - dockPad), Math.min(h, pDockBot + dockPad));
            } else {
                hudBgRef.setDockBounds(-1f, -1f);
            }
        }
        if (bottomPanel != null) {
            if (isFloat) {
                if (portrait) {
                    int bTop = pDockTop;
                    int bBot = pDockBot;
                    int pDockL = Math.round(w * 0.055f);
                    int pDockR = Math.round(w * 0.945f);
                    if (widePortraitFold) {
                        int maxDockW = Math.min(pDockR - pDockL, Math.round(h * 0.68f));
                        pDockL = (w - maxDockW) / 2;
                        pDockR = pDockL + maxDockW;
                    }
                    layoutExact(bottomPanel, pDockL, bTop, pDockR, bBot);
                } else {
                    int bTop = pDockTop;
                    int bBot = pDockBot;
                    int bLeft = Math.max(Math.round(w * 0.055f), pL + Math.round(14f * dpLocal));
                    int bRight = Math.min(Math.round(w * 0.945f), w - pR - Math.round(14f * dpLocal));
                    boolean ultraWideStrip = ((float) w / h) >= 2.35f;
                    if (foldTriLand || ultraWideStrip) {
                        int availW = bRight - bLeft;
                        int cap = foldTriLand ? Math.round(860f * dpLocal) : Math.round(h * 2.20f);
                        int maxDockW = Math.min(availW, cap);
                        if (maxDockW < availW) {
                            int cx = (bLeft + bRight) / 2;
                            bLeft = cx - maxDockW / 2;
                            bRight = bLeft + maxDockW;
                        }
                    }
                    layoutExact(bottomPanel, bLeft, bTop, bRight, bBot);
                    if (playBtnRef != null && playBtnRef.getLayoutParams() != null) {
                        float d = getResources().getDisplayMetrics().density;
                        int dockH = bBot - bTop;
                        int minPlay = Math.round((ultraShortSplit ? 30f : (slimDock ? 36f : (narrowDock ? 34f : 42f))) * d);
                        int maxPlay = Math.round((ultraShortSplit ? 34f : (slimDock ? 42f : (narrowDock ? 38f : 62f))) * d);
                        int padPlay = Math.round((ultraShortSplit ? 38f : (slimDock ? 50f : (narrowDock ? 64f : 40f))) * d);
                        int targetPlay = Math.max(minPlay, Math.min(maxPlay, dockH - padPlay));
                        ViewGroup.LayoutParams pLp = playBtnRef.getLayoutParams();
                        if (pLp.width != targetPlay || pLp.height != targetPlay) {
                            pLp.width = targetPlay;
                            pLp.height = targetPlay;
                            playBtnRef.setLayoutParams(pLp);
                        }
                    }
                }
            } else if (portrait) {
                bottomPanel.layout(Math.round(w * 0.04f), Math.round(h * 0.772f),
                        Math.round(w * 0.96f), Math.round(h * 0.977f));
            } else {
                bottomPanel.layout(Math.round(w * 0.032f), Math.round(h * 0.752f),
                        Math.round(w * 0.968f), Math.round(h * 0.972f));
            }
        }
    }
}
