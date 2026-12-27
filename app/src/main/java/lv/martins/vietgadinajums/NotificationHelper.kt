package lv.martins.vietgadinajums

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/**
 * The notification the user asked for: it shows at the top and STAYS
 * until he swipes it away himself.
 *
 * - Title = the reminder's title field. Body = the full body text.
 * - BigTextStyle: collapsed it shows the start of the body, pull it down
 *   and the full (long) text is shown.
 * - Tap opens DetailActivity, which shows the whole body.
 * - setAutoCancel(false) + NOT ongoing: it does not disappear by itself,
 *   but the user CAN swipe it away (ongoing notifications cannot be swiped).
 * - High-importance channel so it pops at the top.
 */
object NotificationHelper {
    const val CHANNEL_ID = "location_reminders"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Location reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Reminders when you arrive at / leave a place"
        }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    fun showReminder(context: Context, reminder: Reminder) {
        createChannel(context)
        val openIntent = Intent(context, DetailActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("reminderId", reminder.id)
        }
        val pending = PendingIntent.getActivity(
            context, reminder.id.hashCode(), openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(reminder.displayTitle())
            .setContentText(reminder.bodyFirstLine().ifEmpty { "Tap to open" })
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(reminder.body)
                    .setBigContentTitle(reminder.displayTitle())
            )
            .setContentIntent(pending)
            .setAutoCancel(false)   // stays until the user swipes it away
            .setOngoing(false)      // ...and swiping IS allowed
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        NotificationManagerCompat.from(context).notify(reminder.id.hashCode(), notification)
    }
}
