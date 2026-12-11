package com.ald.sakuai.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.ald.sakuai.MainActivity
import com.ald.sakuai.R

/**
 * "Tanya Saku AI…" on the home screen. A tap opens the chat with the keyboard up.
 * Answering inside the widget would mean loading a 2–3 GB model in the background, which
 * Android often kills and which makes the phone heavy, so the widget only opens the app.
 */
class QuickAskWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        val open = Intent(context, MainActivity::class.java)
            .setAction(MainActivity.ACTION_QUICK_ASK)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val tap = PendingIntent.getActivity(
            context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val views = RemoteViews(context.packageName, R.layout.widget_quick_ask)
        views.setOnClickPendingIntent(R.id.widget_root, tap)
        widgetIds.forEach { manager.updateAppWidget(it, views) }
    }
}
