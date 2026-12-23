package com.himalayan450.garage;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.os.Bundle;

public class BoardWidget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        Backup.maybe(c);
        for (int id : ids) WidgetRender.render(c, m, id, BoardWidget.class);
        WeatherFetch.maybe(c, goAsync());
    }

    @Override
    public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle o) {
        WidgetRender.render(c, m, id, BoardWidget.class);
    }
}
