package com.oneuibook.aurora;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.RemoteViews;

/**
 * Clear Liquid Glass home-screen widget for Aurora Browser.
 */
public final class AuroraWidget extends AppWidgetProvider {

    @Override public void onUpdate(Context context, AppWidgetManager mgr, int[] appWidgetIds) {
        RemoteViews rv = buildRemoteViews(context);
        for (int id : appWidgetIds) {
            mgr.updateAppWidget(id, rv);
        }
    }

    static void refreshAll(Context c) {
        if (c == null) return;
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(c);
            if (mgr == null) return;
            int[] ids = mgr.getAppWidgetIds(new ComponentName(c, AuroraWidget.class));
            if (ids != null && ids.length > 0) {
                mgr.updateAppWidget(ids, buildRemoteViews(c));
            }
        } catch (Throwable ignored) {}
    }

    static RemoteViews buildRemoteViews(Context c) {
        BrowserStore.load(c);
        RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_aurora);

        rv.setOnClickPendingIntent(R.id.aw_root, openExtraIntent(c, 300, null, null));
        rv.setOnClickPendingIntent(R.id.aw_search_pill, openExtraIntent(c, 301, "open_search", null));
        rv.setOnClickPendingIntent(R.id.aw_btn_private, openExtraIntent(c, 302, "open_private", null));
        rv.setOnClickPendingIntent(R.id.aw_btn_newtab, openExtraIntent(c, 303, "open_new_tab", null));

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
                rv.setOnClickPendingIntent(boxIds[i], openExtraIntent(c, 310 + i, null, bm.url));
            } else {
                rv.setViewVisibility(boxIds[i], View.INVISIBLE);
            }
        }

        String status = "추적기 차단 " + BrowserStore.blockedTrackers + "개 · 즐겨찾기 " + BrowserStore.bookmarks.size() + "개";
        rv.setTextViewText(R.id.aw_status, status);
        return rv;
    }

    private static PendingIntent openExtraIntent(Context c, int req, String flagExtra, String openUrl) {
        Intent i = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (flagExtra != null) i.putExtra(flagExtra, true);
        if (openUrl != null) i.putExtra("open_url", openUrl);
        return PendingIntent.getActivity(c, req, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
