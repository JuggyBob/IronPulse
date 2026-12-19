/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * New standalone code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles the midnight refresh, boot, timezone changes and package replacement.
 *
 * There is no polling loop: one alarm is scheduled for the next local midnight and the receiver
 * schedules the following one after it has updated the widgets.
 */
class WidgetUpdateReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "WidgetUpdateReceiver"
        /**
         * Send this broadcast after the app language changes. The receiver re-renders all three
         * widgets for every action it receives, so one refresh call covers RemoteViews text and
         * re-schedules the midnight alarm without touching any other app behaviour.
         */
        const val ACTION_LOCALE_CHANGED = "com.example.widget.LOCALE_CHANGED"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                runCatching { WorkoutWidgetUpdater.updateAll(appContext) }
                    .onFailure { Log.w(TAG, "widget update failed", it) }
            } finally {
                runCatching { WidgetMidnightScheduler.schedule(appContext) }
                    .onFailure { Log.w(TAG, "midnight widget schedule failed", it) }
                pending.finish()
            }
        }
    }
}
