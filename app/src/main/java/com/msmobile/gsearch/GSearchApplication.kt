package com.msmobile.gsearch

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.msmobile.gsearch.widget.SuspensionCheckReceiver
import com.msmobile.gsearch.widget.WidgetRefresh

/**
 * Listens for apps being suspended or released for as long as the process lives.
 *
 * The system sends these broadcasts to registered receivers only, so declaring one in the
 * manifest would do nothing. [SuspensionCheckReceiver] covers the time the process is not running.
 */
class GSearchApplication : Application() {

    private val suspensionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            WidgetRefresh.requestIfSuspensionChanged(context)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGES_SUSPENDED)
            addAction(Intent.ACTION_PACKAGES_UNSUSPENDED)
        }
        ContextCompat.registerReceiver(
            this,
            suspensionReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }
}
