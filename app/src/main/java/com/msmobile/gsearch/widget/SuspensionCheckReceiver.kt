package com.msmobile.gsearch.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock

/**
 * Periodically checks whether the apps behind the buttons are still (or no longer) suspended.
 *
 * Needed because the system's own suspension broadcasts only reach a running process — see
 * [com.msmobile.gsearch.GSearchApplication] — and a widget's process usually is not running.
 *
 * An alarm rather than a job: a non-wakeup alarm costs nothing while the device sleeps, and one
 * that came due meanwhile is delivered when it wakes, which is when the widget is looked at.
 */
class SuspensionCheckReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        WidgetRefresh.requestIfSuspensionChanged(context, onFinished = pending::finish)
    }

    companion object {

        /**
         * Safe to call repeatedly: it replaces the previous alarm. The first check is due at
         * once, because after a reboot the widget is redrawn from what it last knew.
         */
        fun schedule(context: Context) {
            context.getSystemService(AlarmManager::class.java).setInexactRepeating(
                AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime(),
                AlarmManager.INTERVAL_FIFTEEN_MINUTES,
                pendingIntent(context),
            )
        }

        fun cancel(context: Context) {
            context.getSystemService(AlarmManager::class.java).cancel(pendingIntent(context))
        }

        private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, SuspensionCheckReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
