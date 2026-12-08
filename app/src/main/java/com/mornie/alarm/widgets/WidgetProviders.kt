package com.mornie.alarm.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.mornie.alarm.MornieApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Shared behaviour for every Mornie widget. A widget never owns its data, so all
 * lifecycle callbacks simply redraw from Room; only the per-widget configuration
 * row is deleted when the launcher removes a widget.
 */
abstract class MornieWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        MornieWidgetUpdater.updateAll(context)
    }

    override fun onEnabled(context: Context) {
        MornieWidgetUpdater.updateAll(context)
    }

    override fun onDisabled(context: Context) {
        MornieWidgetUpdater.updateAll(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val app = context.applicationContext as? MornieApp ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                appWidgetIds.forEach { app.container.db.widgetDao().delete(it) }
                MornieWidgetUpdater.refresh(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        // A configuration activity can finish without a provider update callback on
        // some launchers; this keeps the freshly configured widget in sync.
        if (intent.action == ACTION_REFRESH) {
            MornieWidgetUpdater.updateAll(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.mornie.alarm.action.WIDGET_REFRESH"
    }
}

class NextAlarmWidgetReceiver : MornieWidgetProvider()

class WorldClockWidgetReceiver : MornieWidgetProvider()

class HabitWidgetReceiver : MornieWidgetProvider()

class TimerWidgetReceiver : MornieWidgetProvider()
