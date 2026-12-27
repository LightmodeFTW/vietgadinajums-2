package lv.martins.vietgadinajums

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent

/**
 * Fired by Play Services when a geofence is entered / exited.
 * Shows the sticky notification, then for a one-off reminder removes
 * the geofence and marks the reminder disabled.
 */
class GeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) return
        val transition = event.geofenceTransition
        if (transition != Geofence.GEOFENCE_TRANSITION_ENTER &&
            transition != Geofence.GEOFENCE_TRANSITION_EXIT
        ) return

        val store = ReminderStore(context)
        for (geofence in event.triggeringGeofences.orEmpty()) {
            val reminder = store.find(geofence.requestId) ?: continue
            if (!reminder.enabled) continue
            // Respect the trigger setting (e.g. an "enter" reminder ignores exits).
            val wanted = GeofenceManager.transitionType(reminder.trigger)
            if (transition and wanted == 0) continue

            NotificationHelper.showReminder(context, reminder)

            if (!reminder.persistent) {
                GeofenceManager.remove(context, reminder.id)
                store.upsert(reminder.copy(enabled = false))
            }
        }
    }
}
