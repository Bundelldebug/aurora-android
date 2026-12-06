package com.oneuibook.aurora;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.view.View;
import android.widget.RemoteViews;

/**
 * Style-aware multi-size home-screen widgets (4x2 Full, 4x1 SearchBar, 2x2 Compact) for Aurora Browser.
 */
public class AuroraWidget extends AppWidgetProvider {

    public static final class SearchBar extends AuroraWidget {
        @Override int mode() { return 1; }
    }

    public static final class Compact extends AuroraWidget {
        @Override int mode() { return 2; }
    }

    int mode() { return 0; }

    @Override public void onUpdate(Context context, AppWidgetManager mgr, int[] appWidgetIds) {
        RemoteViews rv = buildRemoteViews(context, mode());
        for (int id : appWidgetIds) {
            mgr.updateAppWidget(id, rv);
        }
    }

    static void refreshAll(Context c) {
        if (c == null) return;
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(c);
            if (mgr == null) return;
            updateProvider(c, mgr, AuroraWidget.class, 0);
            updateProvider(c, mgr, SearchBar.class, 1);
            updateProvider(c, mgr, Compact.class, 2);
        } catch (Throwable ignored) {}
    }

    private static void updateProvider(Context c, AppWidgetManager mgr, Class<?> cls, int mode) {
        int[] ids = mgr.getAppWidgetIds(new ComponentName(c, cls));
        if (ids != null && ids.length > 0) {
            mgr.updateAppWidget(ids, buildRemoteViews(c, mode));
        }
    }

    static RemoteViews buildRemoteViews(Context c) { return buildRemoteViews(c, 0); }

    static RemoteViews buildRemoteViews(Context c, int mode) {
        BrowserStore.load(c);
        int layout = mode == 1 ? R.layout.widget_aurora_search
                : (mode == 2 ? R.layout.widget_aurora_compact : R.layout.widget_aurora);
        RemoteViews rv = new RemoteViews(c.getPackageName(), layout);
        applyStyle(c, rv, mode);

        rv.setOnClickPendingIntent(R.id.aw_root, openExtraIntent(c, 300 + mode * 10, null, null));
        rv.setOnClickPendingIntent(R.id.aw_search_pill, openExtraIntent(c, 301 + mode * 10, "open_search", null));
        rv.setOnClickPendingIntent(R.id.aw_btn_private, openExtraIntent(c, 302 + mode * 10, "open_private", null));
        rv.setOnClickPendingIntent(R.id.aw_btn_newtab, openExtraIntent(c, 303 + mode * 10, "open_new_tab", null));

        if (mode == 0) {
            int[] boxIds = {R.id.aw_fav_0, R.id.aw_fav_1, R.id.aw_fav_2, R.id.aw_fav_3};
            int[] icIds = {R.id.aw_fav_ic_0, R.id.aw_fav_ic_1, R.id.aw_fav_ic_2, R.id.aw_fav_ic_3};
            int[] lblIds = {R.id.aw_fav_lbl_0, R.id.aw_fav_lbl_1, R.id.aw_fav_lbl_2, R.id.aw_fav_lbl_3};

            int n = Math.min(4, BrowserStore.bookmarks.size());
            for (int i = 0; i < 4; i++) {
                if (i < n) {
                    BrowserStore.Bookmark bm = BrowserStore.bookmarks.get(i);
                    rv.setViewVisibility(boxIds[i], View.VISIBLE);
                    String t = (bm.title != null && !bm.title.trim().isEmpty())
                            ? bm.title.trim()
                            : BrowserStore.domainOf(bm.url);
                    String mono = t.isEmpty() ? "A" : t.substring(0, 1).toUpperCase();
                    rv.setTextViewText(icIds[i], mono);
                    rv.setTextViewText(lblIds[i], t);
                    rv.setOnClickPendingIntent(boxIds[i], openExtraIntent(c, 340 + i, null, bm.url));
                } else {
                    rv.setViewVisibility(boxIds[i], View.INVISIBLE);
                }
            }
            String status = "추적기 차단 " + BrowserStore.blockedTrackers + "개 · 즐겨찾기 " + BrowserStore.bookmarks.size() + "개";
            rv.setTextViewText(R.id.aw_status, status);
        } else if (mode == 2) {
            rv.setTextViewText(R.id.aw_status, "차단 " + BrowserStore.blockedTrackers + "개 · 즐겨찾기 " + BrowserStore.bookmarks.size());
        } else {
            rv.setTextViewText(R.id.aw_status, c.getString(R.string.search_hint));
        }

        return rv;
    }

    private static void applyStyle(Context c, RemoteViews rv, int mode) {
        SharedPreferences p = Ui.prefs(c);
        String style = p.getString("ui_style", p.getBoolean("liquid_glass", true) ? "a" : "g");
        boolean isE = "google".equals(style);
        boolean isG = "g".equals(style);
        String theme = p.getString("theme_mode", "system");
        boolean dark;
        if ("dark".equals(theme)) dark = true;
        else if ("light".equals(theme)) dark = false;
        else if (isE) dark = true;
        else dark = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;

        int bgRes = isE ? (dark ? R.drawable.widget_bg_android_dark : R.drawable.widget_bg_android_light)
                : (isG ? (dark ? R.drawable.widget_bg_oneui_dark : R.drawable.widget_bg_oneui_light)
                : R.drawable.widget_glass_bg);
        rv.setInt(R.id.aw_root, "setBackgroundResource", bgRes);

        if (isE || isG) {
            int fg = dark ? 0xFFE3E7EE : 0xFF1A1C1E;
            int fg2 = dark ? 0xFFA2ABB8 : 0xFF5F6368;
            rv.setTextColor(R.id.aw_status, mode == 0 ? fg2 : fg);
            if (mode == 0) {
                int[] icIds = {R.id.aw_fav_ic_0, R.id.aw_fav_ic_1, R.id.aw_fav_ic_2, R.id.aw_fav_ic_3};
                int[] lblIds = {R.id.aw_fav_lbl_0, R.id.aw_fav_lbl_1, R.id.aw_fav_lbl_2, R.id.aw_fav_lbl_3};
                for (int id : icIds) rv.setTextColor(id, fg);
                for (int id : lblIds) rv.setTextColor(id, fg2);
            }
        }
    }

    private static PendingIntent openExtraIntent(Context c, int req, String flagExtra, String openUrl) {
        Intent i = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (flagExtra != null) i.putExtra(flagExtra, true);
        if (openUrl != null) i.putExtra("open_url", openUrl);
        return PendingIntent.getActivity(c, req, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
