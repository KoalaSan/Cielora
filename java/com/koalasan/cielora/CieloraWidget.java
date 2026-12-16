package com.koalasan.cielora;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;

public class CieloraWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) {
            RemoteViews v = new RemoteViews(c.getPackageName(), android.R.layout.simple_list_item_2);
            v.setTextViewText(android.R.id.text1, "Cielora · Madrid");
            v.setTextViewText(android.R.id.text2, "☀  18°  ·  Datos AEMET");
            m.updateAppWidget(id, v);
        }
    }
}
