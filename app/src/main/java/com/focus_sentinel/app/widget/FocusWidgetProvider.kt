package com.focus_sentinel.app.widget

import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.focus_sentinel.app.service.MonitoringService

class FocusWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            val intent = Intent(context, FocusSessionActivity::class.java)
            val pending = android.app.PendingIntent.getActivity(context, 0, intent,
                android.app.PendingIntent.FLAG_IMMUTABLE)
            val views = android.widget.RemoteViews(context.packageName, R.layout.focus_widget)
            views.setOnClickPendingIntent(R.id.widget_start, pending)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
