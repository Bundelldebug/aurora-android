package com.oneuibook.aurora;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RecordingCanvas;
import android.graphics.RectF;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Spatial Liquid Glass Tab Overview:
 * - Single centered hero tab card when 1 tab is open, 2/3/4-column spatial grid when 2+ tabs are open
 * - Interactive horizontal swipe to switch smoothly between Private Browsing and Normal Tabs
 * - Portrait floating chrome: right-edge [🔍]/[•••] + [+]/[✓ Blue] & bottom [개인정보 보호 | N개의 탭] pill
 * - Wide/Foldable floating chrome: top [개인정보 보호 | N개의 탭] pill + [+ | 🔍] + [✓ Blue]
 */
final class TabOverviewView extends FrameLayout {
    interface Listener {
        void onSelectTab(boolean priv, int index);
        void onCloseTab(boolean priv, int index);
        void onNewTab(boolean priv);
        void onSwitchPrivate(boolean priv);
        void onCloseAllPrivate();
        void onDone();
    }

    private final AuroraGlass.Backdrop backdrop;
    private final TabManager tabs;
    private final Listener listener;
    private final ScrollView scroll;
    private final LinearLayout rowsHost;
    private final LinearLayout searchBar;
    private final EditText searchInput;
    private final ChromeOverlay chrome;

    private String filterQuery = "";
    private boolean searching;
    private float dragDownX, dragDownY;
    private boolean hSwiping;

    TabOverviewView(Context c, AuroraGlass.Backdrop backdrop, TabManager tabs, Listener listener) {
        super(c);
        this.backdrop = backdrop;
        this.tabs = tabs;
        this.listener = listener;
        setVisibility(GONE);

        scroll = new ScrollView(c);
        scroll.setClipToPadding(false);
        rowsHost = new LinearLayout(c);
        rowsHost.setOrientation(LinearLayout.VERTICAL);
        rowsHost.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.addView(rowsHost, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        addView(scroll, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Inline Liquid Glass Tab Search Pill
        searchBar = new LinearLayout(c);
        searchBar.setOrientation(LinearLayout.HORIZONTAL);
        searchBar.setGravity(Gravity.CENTER_VERTICAL);
        searchBar.setPadding(Ui.dp(14), Ui.dp(6), Ui.dp(12), Ui.dp(6));
        searchBar.setVisibility(GONE);
        View sIc = new View(c) {
            @Override protected void onDraw(Canvas canvas) {
                Icons.draw(canvas, Icons.SEARCH, getWidth() / 2f, getHeight() / 2f, Ui.dpf(16), Ui.text2());
            }
        };
        searchBar.addView(sIc, new LinearLayout.LayoutParams(Ui.dp(20), Ui.dp(20)));
        searchInput = new EditText(c);
        searchInput.setBackground(null);
        searchInput.setSingleLine(true);
        searchInput.setHint("탭 검색");
        searchInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        searchInput.setPadding(Ui.dp(8), 0, Ui.dp(8), 0);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable e) {
                filterQuery = e == null ? "" : e.toString().trim().toLowerCase(Locale.ROOT);
                rebuildCards();
            }
        });
        searchBar.addView(searchInput, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView sClose = Ui.text(c, "닫기", 13.5f, Ui.semibold, Ui.activeAccent());
        sClose.setOnClickListener(v -> toggleSearch(false));
        searchBar.addView(sClose);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(44), Gravity.TOP);
        slp.leftMargin = Ui.dp(16);
        slp.rightMargin = Ui.dp(72);
        addView(searchBar, slp);

        chrome = new ChromeOverlay(c);
        addView(chrome, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    void toggleSearch(boolean on) {
        searching = on;
        if (on) {
            searchBar.setBackground(Ui.roundStroke(Ui.sheetTint(), Ui.glassStroke(), 0.9f, 100));
            searchInput.setTextColor(Ui.text());
            searchInput.setHintTextColor(Ui.text2());
            searchBar.setVisibility(VISIBLE);
            searchInput.requestFocus();
        } else {
            searchBar.setVisibility(GONE);
            if (searchInput.getText().length() > 0) searchInput.setText("");
            filterQuery = "";
            rebuildCards();
        }
        applyInsets();
    }

    void applyInsets() {
        int curW = getWidth() > 0 ? getWidth() : Ui.screenW;
        boolean wide = (curW / Ui.density) >= 600f;
        int safeTop = Math.max(Ui.statusInset, Ui.dp(16));
        int safeBot = Math.max(Ui.navInset, Ui.dp(12));
        FrameLayout.LayoutParams slp = (FrameLayout.LayoutParams) searchBar.getLayoutParams();
        slp.topMargin = wide ? (safeTop + Ui.dp(60)) : (safeTop + Ui.dp(10));
        slp.rightMargin = wide ? Ui.dp(20) : Ui.dp(68);
        searchBar.setLayoutParams(slp);

        int topPad = wide
                ? (safeTop + Ui.dp(searching ? 116 : 68))
                : (safeTop + Ui.dp(searching ? 74 : 22));
        int botPad = wide ? (safeBot + Ui.dp(28)) : (safeBot + Ui.dp(104));
        int leftPad = wide ? Ui.dp(24) : Ui.dp(18);
        int rightPad = wide ? Ui.dp(24) : Ui.dp(64);
        scroll.setPadding(leftPad, topPad, rightPad, botPad);
        chrome.invalidate();
    }

    void refresh() {
        applyInsets();
        setBackgroundColor(Ui.bg());
        chrome.syncMode(tabs.privateMode);
        rebuildCards();
    }

    private void rebuildCards() {
        rowsHost.removeAllViews();
        boolean priv = tabs.privateMode;
        List<TabManager.Tab> list = tabs.activeList();
        int active = tabs.activeIndex();
        Context c = getContext();

        List<Integer> shownIndices = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            TabManager.Tab t = list.get(i);
            if (filterQuery.isEmpty()
                    || (t.title != null && t.title.toLowerCase(Locale.ROOT).contains(filterQuery))
                    || (t.url != null && t.url.toLowerCase(Locale.ROOT).contains(filterQuery))) {
                shownIndices.add(i);
            }
        }

        int curW = getWidth() > 0 ? getWidth() : Ui.screenW;
        int wDp = Math.round(curW / Ui.density);
        boolean wide = wDp >= 600;

        if (shownIndices.size() == 1) {
            int onlyIdx = shownIndices.get(0);
            int heroW = wide ? Math.min(Ui.dp(420), curW - Ui.dp(120)) : Math.min(Ui.dp(304), curW - Ui.dp(92));
            int heroH = wide ? 284 : 380;
            View hero = buildTabCard(c, list.get(onlyIdx), priv, onlyIdx, onlyIdx == active, heroH);
            LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(Math.max(Ui.dp(200), heroW), ViewGroup.LayoutParams.WRAP_CONTENT);
            hlp.gravity = Gravity.CENTER_HORIZONTAL;
            hlp.topMargin = Ui.dp(wide ? 12 : 14);
            hlp.bottomMargin = Ui.dp(16);
            rowsHost.addView(hero, hlp);
            chrome.invalidate();
            return;
        }

        int cols = wDp >= 840 ? 4 : (wDp >= 600 ? 3 : 2);
        int cardH = wDp >= 840 ? 210 : (wDp >= 600 ? 204 : 210);
        int cardIdx = 0;
        for (int rowStart = 0; rowStart < shownIndices.size(); rowStart += cols) {
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < cols; col++) {
                int pos = rowStart + col;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.setMargins(Ui.dp(6), Ui.dp(6), Ui.dp(6), Ui.dp(14));
                if (pos < shownIndices.size()) {
                    int realIdx = shownIndices.get(pos);
                    View card = buildTabCard(c, list.get(realIdx), priv, realIdx, realIdx == active, cardH);
                    if (!"robolectric".equals(android.os.Build.FINGERPRINT)) {
                        card.setAlpha(0f);
                        card.setScaleX(0.94f);
                        card.setScaleY(0.94f);
                        card.animate().alpha(1f).scaleX(1f).scaleY(1f)
                                .setStartDelay(Math.min(cardIdx * 24L, 160L))
                                .setDuration(240).setInterpolator(Ui.EMPHASIZED).start();
                    }
                    cardIdx++;
                    row.addView(card, lp);
                } else {
                    row.addView(new View(c), lp);
                }
            }
            rowsHost.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        chrome.invalidate();
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
            dragDownX = ev.getX();
            dragDownY = ev.getY();
            hSwiping = false;
        } else if (ev.getActionMasked() == MotionEvent.ACTION_MOVE && !chrome.hitsControl(ev.getX(), ev.getY())) {
            float dx = ev.getX() - dragDownX;
            float dy = ev.getY() - dragDownY;
            if (Math.abs(dx) > Ui.dpf(22) && Math.abs(dx) > Math.abs(dy) * 1.35f) {
                hSwiping = true;
                return true;
            }
        }
        return super.onInterceptTouchEvent(ev);
    }

    @Override public boolean onTouchEvent(MotionEvent ev) {
        if (hSwiping) {
            float dx = ev.getX() - dragDownX;
            int w = Math.max(1, getWidth());
            if (ev.getActionMasked() == MotionEvent.ACTION_MOVE) {
                scroll.setTranslationX(dx * 0.42f);
                scroll.setAlpha(Ui.clamp(1f - Math.abs(dx) / (w * 0.9f), 0.35f, 1f));
                return true;
            }
            if (ev.getActionMasked() == MotionEvent.ACTION_UP || ev.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                hSwiping = false;
                if (ev.getActionMasked() == MotionEvent.ACTION_UP && Math.abs(dx) > w * 0.22f) {
                    boolean wantPriv = dx > 0; // swipe right to go to Private (left pill), swipe left to Normal (right pill)
                    if (wantPriv != tabs.privateMode) listener.onSwitchPrivate(wantPriv);
                }
                if ("robolectric".equals(android.os.Build.FINGERPRINT)) {
                    scroll.setTranslationX(0f);
                    scroll.setAlpha(1f);
                } else {
                    scroll.animate().translationX(0f).alpha(1f).setDuration(240).setInterpolator(Ui.EMPHASIZED).start();
                }
                return true;
            }
        }
        return super.onTouchEvent(ev);
    }

    private View buildTabCard(Context c, TabManager.Tab t, boolean priv, int idx, boolean isCur, int cardHeightDp) {
        LinearLayout wrap = new LinearLayout(c);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(Gravity.CENTER_HORIZONTAL);

        FrameLayout card = new FrameLayout(c);
        GradientDrawable bg = Ui.roundStroke(Ui.card(), isCur ? Ui.activeAccent() : Ui.glassStroke(), isCur ? 2.2f : 0.8f, 22);
        card.setBackground(bg);
        card.setClipToOutline(true);
        card.setElevation(Ui.dpf(isCur ? 8 : 4));

        if (t.thumbnail != null && !t.thumbnail.isRecycled()) {
            ImageView iv = new ImageView(c);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImageBitmap(t.thumbnail);
            card.addView(iv, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            View miniStart = new View(c) {
                final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                final RectF rf = new RectF();
                @Override protected void onDraw(Canvas cv) {
                    int w = getWidth(), h = getHeight();
                    int c1 = priv ? 0xFF1F1D2C : (Ui.dark ? 0xFF111C35 : 0xFFE6F0FF);
                    int c2 = priv ? 0xFF13131B : (Ui.dark ? 0xFF0A0D14 : 0xFFF5F7FB);
                    p.setShader(new LinearGradient(0, 0, w * 0.4f, h, c1, c2, Shader.TileMode.CLAMP));
                    cv.drawRect(0, 0, w, h, p);
                    p.setShader(null);
                    int[] cols = {0xFF4285F4, 0xFF03C75A, 0xFFFF0033, 0xFF1A73E8, 0xFF24292F, 0xFF64748B, 0xFF00A495, 0xFF1D1D1F};
                    float padX = w * 0.14f, gap = w * 0.055f;
                    float sq = (w - padX * 2f - gap * 3f) / 4f;
                    float topY = h * 0.28f;
                    for (int i = 0; i < 8; i++) {
                        int r = i / 4, cc = i % 4;
                        float x = padX + cc * (sq + gap), y = topY + r * (sq + gap * 1.25f);
                        p.setColor(Ui.alpha(cols[i], priv ? 0.65f : 0.85f));
                        rf.set(x, y, x + sq, y + sq);
                        cv.drawRoundRect(rf, sq * 0.28f, sq * 0.28f, p);
                    }
                    p.setColor(priv ? 0x33FFFFFF : (Ui.dark ? 0x22FFFFFF : 0xCCFFFFFF));
                    rf.set(padX, topY + sq * 2.6f, w - padX, topY + sq * 3.35f);
                    cv.drawRoundRect(rf, Ui.dpf(8), Ui.dpf(8), p);
                }
            };
            card.addView(miniStart, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        // Subtle top frosted bar hint & close circle
        View closeBtn = new View(c) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas cv) {
                p.setColor(0x66000000);
                cv.drawCircle(getWidth() / 2f, getHeight() / 2f, getWidth() / 2f, p);
                Icons.draw(cv, Icons.CLOSE, getWidth() / 2f, getHeight() / 2f, Ui.dpf(10), 0xFFFFFFFF);
            }
        };
        LayoutParams clp = new LayoutParams(Ui.dp(24), Ui.dp(24), Gravity.TOP | Gravity.END);
        clp.topMargin = Ui.dp(9); clp.rightMargin = Ui.dp(9);
        closeBtn.setOnClickListener(v -> listener.onCloseTab(priv, idx));
        card.addView(closeBtn, clp);

        card.setOnClickListener(v -> listener.onSelectTab(priv, idx));
        Ui.press(card, 0.96f);
        wrap.addView(card, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(cardHeightDp)));

        // Bottom caption row: mini favicon + tab title (matches Video 1 v1_66s)
        LinearLayout capRow = new LinearLayout(c);
        capRow.setOrientation(LinearLayout.HORIZONTAL);
        capRow.setGravity(Gravity.CENTER);
        capRow.setPadding(Ui.dp(6), Ui.dp(7), Ui.dp(6), 0);

        View miniFav = new View(c) {
            @Override protected void onDraw(Canvas cv) {
                if (t.isStartPage()) {
                    Icons.draw(cv, Icons.TABS, getWidth() / 2f, getHeight() / 2f, Ui.dpf(12), Ui.text2());
                } else {
                    Icons.drawSiteBadge(cv, t.url, t.title, Ui.activeAccent(), getWidth(), getHeight());
                }
            }
        };
        capRow.addView(miniFav, new LinearLayout.LayoutParams(Ui.dp(15), Ui.dp(15)));

        TextView cap = Ui.text(c, t.title == null || t.title.isEmpty() ? "시작 페이지" : t.title, 12.5f,
                isCur ? Ui.semibold : Ui.regular, isCur ? Ui.text() : Ui.text2());
        cap.setMaxLines(1);
        cap.setEllipsize(TextUtils.TruncateAt.END);
        cap.setPadding(Ui.dp(5), 0, 0, 0);
        capRow.addView(cap);
        wrap.addView(capRow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return wrap;
    }

    /** Adaptive iOS 26 / iPadOS 26 Liquid Glass Overlay Chrome (Portrait & Wide layouts matching Videos 1 & 2). */
    private final class ChromeOverlay extends View {
        private final AuroraGlass.Surface barGlass = new AuroraGlass.Surface();
        private final AuroraGlass.Surface topGlass = new AuroraGlass.Surface();
        private final AuroraGlass.Surface lensGlass = new AuroraGlass.Surface();
        private final RenderNode activeNode = new RenderNode("tab-seg-active");

        private final RectF segRect = new RectF(), lensRect = new RectF();
        private final RectF addRect = new RectF(), doneRect = new RectF();
        private final RectF searchRect = new RectF(), moreRect = new RectF(), wideActionPill = new RectF();

        private final Ui.Spring segPos = new Ui.Spring(440f, 1.0f, 0.002f);
        private final Ui.Spring segLift = new Ui.Spring(540f, 1.0f, 0.002f);
        private final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int hitZone;
        private boolean wideSubSearch;

        ChromeOverlay(Context c) {
            super(c);
            tp.setTypeface(Ui.semibold);
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(Ui.sp(12.5f));

            barGlass.blurDp = Ui.barBlur();
            barGlass.refractDp = 17f; barGlass.edgeDp = 26f; barGlass.outerDp = 7f; barGlass.outerRefractDp = 12f;
            barGlass.chroma = 0f; barGlass.vibrance = 1.35f; barGlass.rim = 0.32f; barGlass.edgeDark = 0.32f; barGlass.shadowAlpha = 0.16f;

            topGlass.blurDp = Ui.barBlur();
            topGlass.refractDp = 17f; topGlass.edgeDp = 26f; topGlass.outerDp = 7f; topGlass.outerRefractDp = 12f;
            topGlass.chroma = 0f; topGlass.vibrance = 1.35f; topGlass.rim = 0.32f; topGlass.edgeDark = 0.32f; topGlass.shadowAlpha = 0.16f;

            lensGlass.blur = false;
            lensGlass.refractDp = 22f; lensGlass.edgeDp = 28f; lensGlass.outerDp = 8f; lensGlass.outerRefractDp = 14f;
            lensGlass.chroma = 0.9f; lensGlass.rim = 0.6f; lensGlass.shadowAlpha = 0.16f;
            segPos.onUpdate = this::invalidate;
            segLift.onUpdate = this::invalidate;
        }

        void syncMode(boolean priv) {
            if ("robolectric".equals(android.os.Build.FINGERPRINT)) {
                segPos.snap(priv ? 0f : 1f);
            } else {
                segPos.to(priv ? 0f : 1f); // Left = Private ("개인정보 보호"), Right = Normal ("N개의 탭")
            }
            invalidate();
        }

        boolean hitsControl(float x, float y) {
            layoutChrome();
            return segRect.contains(x, y) || doneRect.contains(x, y) || addRect.contains(x, y)
                    || searchRect.contains(x, y) || moreRect.contains(x, y) || wideActionPill.contains(x, y);
        }

        private void layoutChrome() {
            int W = getWidth(), H = getHeight();
            if (W <= 0 || H <= 0) return;
            boolean wide = (W / Ui.density) >= 600f;
            segRect.setEmpty(); addRect.setEmpty(); doneRect.setEmpty();
            searchRect.setEmpty(); moreRect.setEmpty(); wideActionPill.setEmpty();

            if (wide) {
                // Video 2 (v2_21s): Top centered [개인정보 보호 | N개의 탭] + top-right [+ | 🔍] + Blue [✓]
                float topY = Math.max(Ui.statusInset, Ui.dp(10)) + Ui.dpf(8);
                float barH = Ui.dpf(44);
                float doneSz = Ui.dpf(44);
                doneRect.set(W - Ui.dpf(18) - doneSz, topY, W - Ui.dpf(18), topY + doneSz);
                float pillW = Ui.dpf(86);
                wideActionPill.set(doneRect.left - Ui.dpf(10) - pillW, topY, doneRect.left - Ui.dpf(10), topY + barH);

                float segW = Math.min(Ui.dpf(236), wideActionPill.left - Ui.dpf(36));
                float segL = Ui.clamp((W - segW) / 2f, Ui.dpf(18), wideActionPill.left - Ui.dpf(12) - segW);
                segRect.set(segL, topY, segL + segW, topY + barH);
            } else {
                // Video 1 (v1_66s): Right vertical stack ([🔍]/[•••] top, [+]/[✓] bottom) + Bottom-center Segmented Pill
                float railR = W - Ui.dpf(10);
                float btnSz = Ui.dpf(44);
                float topY = Math.max(Ui.statusInset, Ui.dp(18)) + Ui.dpf(12);
                searchRect.set(railR - btnSz, topY, railR, topY + btnSz);
                moreRect.set(railR - btnSz, searchRect.bottom + Ui.dpf(10), railR, searchRect.bottom + Ui.dpf(10) + btnSz);

                float bottomY = H - Math.max(Ui.navInset, Ui.dp(12)) - Ui.dpf(14);
                doneRect.set(railR - btnSz, bottomY - btnSz, railR, bottomY);
                addRect.set(railR - btnSz, doneRect.top - Ui.dpf(10) - btnSz, railR, doneRect.top - Ui.dpf(10));

                float segH = Ui.dpf(44);
                float maxSegW = doneRect.left - Ui.dpf(26);
                float segW = Math.min(Ui.dpf(218), maxSegW);
                float segL = Ui.clamp((W - segW) / 2f, Ui.dpf(14), doneRect.left - Ui.dpf(12) - segW);
                segRect.set(segL, bottomY - segH, segL + segW, bottomY);
            }
        }

        @Override protected void onDraw(Canvas c) {
            if (getWidth() <= 0) return;
            layoutChrome();
            barGlass.blurDp = Ui.barBlur();
            barGlass.tint = Ui.barTint();
            barGlass.strokeColor = Ui.glassStroke();
            topGlass.blurDp = Ui.barBlur();
            topGlass.tint = Ui.barTint();
            topGlass.strokeColor = Ui.glassStroke();

            boolean wide = (getWidth() / Ui.density) >= 600f;
            if (wide) {
                barGlass.shapes(segRect, segRect.height() / 2f, wideActionPill, wideActionPill.height() / 2f, null, 0);
                barGlass.draw(c, this, backdrop);
                Icons.draw(c, Icons.PLUS, wideActionPill.left + wideActionPill.width() * 0.27f, wideActionPill.centerY(), Ui.dpf(17.5f), Ui.text());
                Icons.draw(c, Icons.SEARCH, wideActionPill.left + wideActionPill.width() * 0.73f, wideActionPill.centerY(), Ui.dpf(17.5f), Ui.text());
            } else {
                barGlass.shapes(segRect, segRect.height() / 2f, addRect, addRect.height() / 2f, null, 0);
                barGlass.draw(c, this, backdrop);
                topGlass.shapes(searchRect, searchRect.height() / 2f, moreRect, moreRect.height() / 2f, null, 0);
                topGlass.draw(c, this, backdrop);

                Icons.draw(c, Icons.SEARCH, searchRect.centerX(), searchRect.centerY(), Ui.dpf(17.5f), Ui.text());
                Icons.draw(c, Icons.MORE, moreRect.centerX(), moreRect.centerY(), Ui.dpf(17.5f), Ui.text());
                Icons.draw(c, Icons.PLUS, addRect.centerX(), addRect.centerY(), Ui.dpf(19f), Ui.text());
            }

            // Segmented Pill interior (Left = "개인정보 보호", Right = "N개의 탭")
            float halfW = segRect.width() / 2f;
            float l = segLift.value;
            float lw = Ui.lerp(halfW - Ui.dpf(6), halfW + Ui.dpf(6), l);
            float lh = Ui.lerp(segRect.height() - Ui.dpf(7), segRect.height() + Ui.dpf(4), l);
            float cx = Ui.lerp(segRect.left + halfW * 0.5f, segRect.left + halfW * 1.5f, segPos.value);
            lensRect.set(cx - lw / 2f, segRect.centerY() - lh / 2f, cx + lw / 2f, segRect.centerY() + lh / 2f);

            if (l > 0.02f && c.isHardwareAccelerated()) {
                activeNode.setPosition(0, 0, getWidth(), getHeight());
                RecordingCanvas rc = activeNode.beginRecording(getWidth(), getHeight());
                try { drawSegLabels(rc, Ui.text(), Ui.text()); } finally { activeNode.endRecording(); }
                lensGlass.extra = activeNode;
                lensGlass.shapes(lensRect, lensRect.height() / 2f, null, 0, null, 0);
                lensGlass.mag = 1f + 0.14f * l;
                lensGlass.magX = lensRect.centerX();
                lensGlass.magY = lensRect.centerY();
                lensGlass.tint = Ui.isDarkSurface() ? 0x0FFFFFFF : 0x0AFFFFFF;
                lensGlass.strokeColor = Ui.isDarkSurface() ? 0x40FFFFFF : 0x1A000000;
                drawSegLabels(c, Ui.text2(), Ui.text2());
                lensGlass.draw(c, this, backdrop);
            } else {
                fill.setColor(Ui.isDarkSurface() ? 0x36FFFFFF : 0xEBFFFFFF);
                c.drawRoundRect(lensRect, lensRect.height() / 2f, lensRect.height() / 2f, fill);
                drawSegLabels(c, tabs.privateMode ? Ui.text() : Ui.text2(),
                        tabs.privateMode ? Ui.text2() : Ui.text());
            }

            // Vibrant Apple Blue [✓] Done Circle (Videos 1 & 2)
            fill.setColor(0xFF007AFF);
            c.drawCircle(doneRect.centerX(), doneRect.centerY(), doneRect.width() / 2f, fill);
            Icons.draw(c, Icons.CHECK, doneRect.centerX(), doneRect.centerY(), Ui.dpf(19f), 0xFFFFFFFF);
        }

        private void drawSegLabels(Canvas c, int leftCol, int rightCol) {
            Paint.FontMetrics fm = tp.getFontMetrics();
            float ty = segRect.centerY() - (fm.ascent + fm.descent) / 2f;
            tp.setTypeface(tabs.privateMode ? Ui.semibold : Ui.medium);
            tp.setColor(leftCol);
            c.drawText("개인정보 보호", segRect.left + segRect.width() * 0.25f, ty, tp);
            tp.setTypeface(tabs.privateMode ? Ui.medium : Ui.semibold);
            tp.setColor(rightCol);
            c.drawText(tabs.normalTabs.size() + "개의 탭", segRect.left + segRect.width() * 0.75f, ty, tp);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX(), y = e.getY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    layoutChrome();
                    if (!doneRect.isEmpty() && doneRect.contains(x, y)) { hitZone = 2; return true; }
                    if (!addRect.isEmpty() && addRect.contains(x, y)) { hitZone = 1; return true; }
                    if (!searchRect.isEmpty() && searchRect.contains(x, y)) { hitZone = 4; return true; }
                    if (!moreRect.isEmpty() && moreRect.contains(x, y)) { hitZone = 5; return true; }
                    if (!wideActionPill.isEmpty() && wideActionPill.contains(x, y)) {
                        hitZone = 6;
                        wideSubSearch = x >= wideActionPill.centerX();
                        return true;
                    }
                    if (!segRect.isEmpty() && segRect.contains(x, y)) { hitZone = 3; segLift.to(1f); return true; }
                    hitZone = 0;
                    return false;
                case MotionEvent.ACTION_MOVE:
                    if (hitZone == 3) {
                        segPos.snap(Ui.clamp((x - segRect.left) / Math.max(1f, segRect.width()), 0f, 1f));
                        return true;
                    }
                    return hitZone != 0;
                case MotionEvent.ACTION_UP:
                    segLift.to(0f);
                    if (hitZone == 1) listener.onNewTab(tabs.privateMode);
                    else if (hitZone == 2) { toggleSearch(false); listener.onDone(); }
                    else if (hitZone == 4) toggleSearch(!searching);
                    else if (hitZone == 5) {
                        if (tabs.privateMode) listener.onCloseAllPrivate();
                        else listener.onNewTab(false);
                    } else if (hitZone == 6) {
                        if (wideSubSearch) toggleSearch(!searching);
                        else listener.onNewTab(tabs.privateMode);
                    } else if (hitZone == 3) {
                        boolean wantPriv = x < segRect.centerX();
                        segPos.to(wantPriv ? 0f : 1f);
                        listener.onSwitchPrivate(wantPriv);
                    }
                    hitZone = 0;
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    segLift.to(0f);
                    segPos.to(tabs.privateMode ? 0f : 1f);
                    hitZone = 0;
                    return true;
            }
            return false;
        }
    }
}
