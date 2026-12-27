package lv.martins.vietgadinajums

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices

/**
 * Registers / removes geofences with Play Services. The geofence itself
 * lives on the phone (Android/Play Services watches it), so it works
 * offline — no internet, no cloud, no account.
 */
object GeofenceManager {
    const val ACTION_GEOFENCE = "lv.martins.vietgadinajums.GEOFENCE_EVENT"

    private fun client(context: Context): GeofencingClient =
        LocationServices.getGeofencingClient(context.applicationContext)

    private fun pendingIntent(context: Context, reminderId: String): PendingIntent {
        val intent = Intent(context, GeofenceReceiver::class.java).apply {
            action = ACTION_GEOFENCE
            putExtra("reminderId", reminderId)
        }
        // Geofence PendingIntents MUST be mutable on Android 12+.
        return PendingIntent.getBroadcast(
            context, reminderId.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    fun transitionType(trigger: String): Int = when (trigger) {
        "exit" -> Geofence.GEOFENCE_TRANSITION_EXIT
        "enter_or_exit" -> Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT
        else -> Geofence.GEOFENCE_TRANSITION_ENTER
    }

    /** Register one reminder. Silently does nothing without location permission. */
    fun register(context: Context, reminder: Reminder) {
        if (!reminder.enabled || !reminder.hasLocation()) return
        if (!PermissionHelper.hasFineLocation(context)) return
        val geofence = Geofence.Builder()
            .setRequestId(reminder.id)
            .setCircularRegion(reminder.latitude, reminder.longitude, reminder.radiusMeters.toFloat())
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(transitionType(reminder.trigger))
            .build()
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(0)
            .addGeofence(geofence)
            .build()
        try {
            client(context).addGeofences(request, pendingIntent(context, reminder.id))
        } catch (e: SecurityException) {
            // Permission was revoked — the reminder stays saved, it just won't fire.
        }
    }

    fun remove(context: Context, reminderId: String) {
        try {
            client(context).removeGeofences(listOf(reminderId))
        } catch (e: SecurityException) {
            // Nothing to do.
        }
    }

    /** Re-register every enabled reminder (used after a reboot). */
    fun registerAllEnabled(context: Context) {
        ReminderStore(context).loadAll()
            .filter { it.enabled }
            .forEach { register(context, it) }
    }
}
