package lv.martins.vietgadinajums

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Geofences do not survive a reboot — re-register the enabled ones.
 * (Android may still need location permission granted; if it was revoked,
 * the reminders stay saved and simply won't fire until it is granted again.)
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            GeofenceManager.registerAllEnabled(context)
        }
    }
}
