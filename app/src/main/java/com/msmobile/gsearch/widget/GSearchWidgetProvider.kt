package com.msmobile.gsearch.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.util.Log
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * Home screen search bar.
 *
 * Kept as a receiver named exactly what it was named when it inflated RemoteViews. The
 * class name is the widget's identity as far as the launcher is concerned, so renaming it
 * during the Glance migration — or adding a second receiver alongside — would have
 * orphaned every widget already on a home screen. The rendering moved to
 * [GSearchGlanceWidget]; the manifest entry did not change at all.
 */
class GSearchWidgetProvider : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = GSearchGlanceWidget()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        // Also how the alarm comes back after a reboot, which clears it.
        SuspensionCheckReceiver.schedule(context)
        placementChanges.tryEmit(Unit)
    }

    /** The last widget is gone, so there is nothing left to keep up to date. */
    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        SuspensionCheckReceiver.cancel(context)
    }

    /** Erases the configuration along with the widget, which nothing could reach any more. */
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        WidgetConfigStore(context).delete(appWidgetIds)
        placementChanges.tryEmit(Unit)
    }

    /**
     * Preferences are included in backups but widget ids are not stable across them, so each
     * configuration has to follow its widget to the new id. Glance's mirrored state is backed
     * up under the old ids too, hence the refresh.
     */
    override fun onRestored(context: Context, oldWidgetIds: IntArray, newWidgetIds: IntArray) {
        super.onRestored(context, oldWidgetIds, newWidgetIds)
        WidgetConfigStore(context).move(oldWidgetIds, newWidgetIds)
        WidgetRefresh.request(context)
    }

    companion object {

        /**
         * Emits when a widget may have been added or removed, for a settings screen that is open
         * at the time. Some launchers place a widget only after the screen is back in front, so
         * coming back to it is not enough of a signal.
         */
        val placementChanges = MutableSharedFlow<Unit>(
            extraBufferCapacity = 1,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

        /**
         * Call after changing configuration to re-render every instance.
         *
         * Goes through Glance's own update rather than broadcasting APPWIDGET_UPDATE the
         * way the RemoteViews version did. The broadcast is not reliable here: with rapid
         * edits the widget was measured still showing a superseded configuration after the
         * preferences had already been written, because each broadcast kicks off an async
         * recomposition that the next edit can outrun.
         *
         * Glance's update is not enough by itself either, because it leaves the drawing to a
         * WorkManager job. When the system interrupts that job, WorkManager waits 30 seconds or
         * more before retrying, and until then Glance takes the job for a running one and only
         * queues updates for it: Done was tapped time after time on a Galaxy Tab without the
         * widget changing. So each widget is also drawn right here, without the job. The update
         * still has to be sent, or a session that is open would later redraw the old look.
         */
        suspend fun refreshAll(context: Context) {
            val widget = GSearchGlanceWidget()
            GSearchGlanceWidget.pushConfig(context)
            widget.updateAll(context)
            GlanceAppWidgetManager(context).getGlanceIds(GSearchGlanceWidget::class.java)
                .forEach { id -> drawNow(context, widget, id) }
        }

        private suspend fun drawNow(context: Context, widget: GlanceAppWidget, id: GlanceId) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
            runCatching {
                // Without the options the bar would not know how many cells it has.
                val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                appWidgetManager.updateAppWidget(
                    appWidgetId,
                    widget.compose(context, id, options),
                )
            }.onFailure { error ->
                // A failed composition also surfaces as a CancellationException, so only a real
                // cancellation may end the caller, which serves every later refresh too.
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Could not draw widget $appWidgetId", error)
            }
        }

        private const val TAG = "GSearchWidgetProvider"
    }
}
