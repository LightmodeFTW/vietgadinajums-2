package lv.martins.vietgadinajums

import org.json.JSONObject
import java.util.UUID

/**
 * One location reminder. Title and body are separate fields:
 * the title is what shows in the notification, the body is the full text.
 * Stored as JSON in internal storage (ReminderStore).
 * No account, no cloud, no database needed.
 */
data class Reminder(
    val id: String = UUID.randomUUID().toString(),
    var title: String = "",
    var body: String = "",
    var latitude: Double = Double.NaN,
    var longitude: Double = Double.NaN,
    var placeLabel: String = "",
    var radiusMeters: Int = 150,
    /** "enter", "exit" or "enter_or_exit" */
    var trigger: String = "enter",
    /** true = fire every time; false = one-off, removed after it fires */
    var persistent: Boolean = false,
    var enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun hasLocation(): Boolean = !latitude.isNaN() && !longitude.isNaN()

    /** Notification title — never empty. */
    fun displayTitle(): String = title.trim().ifEmpty { "Reminder" }

    /** First line of the body, for the collapsed notification. */
    fun bodyFirstLine(): String =
        body.lineSequence().firstOrNull()?.trim().orEmpty()

    fun triggerLabel(): String = when (trigger) {
        "exit" -> "When I leave"
        "enter_or_exit" -> "When I arrive or leave"
        else -> "When I arrive"
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("body", body)
        put("latitude", latitude)
        put("longitude", longitude)
        put("placeLabel", placeLabel)
        put("radiusMeters", radiusMeters)
        put("trigger", trigger)
        put("persistent", persistent)
        put("enabled", enabled)
        put("createdAt", createdAt)
    }

    companion object {
        /**
         * Title for shared text that came with no title field:
         * first ~50 characters of the first line.
         */
        fun titleFromText(text: String): String {
            val first = text.lineSequence().firstOrNull()?.trim().orEmpty()
            if (first.isEmpty()) return ""
            return if (first.length > 50) first.substring(0, 50).trimEnd() + "…" else first
        }

        fun fromJson(o: JSONObject): Reminder {
            // v1 files stored one "text" field; split it into title/body.
            val legacyText = o.optString("text", "")
            val title = o.optString("title", "").ifEmpty {
                if (legacyText.isNotEmpty()) titleFromText(legacyText) else ""
            }
            val body = o.optString("body", "").ifEmpty { legacyText }
            return Reminder(
                id = o.optString("id", UUID.randomUUID().toString()),
                title = title,
                body = body,
                latitude = o.optDouble("latitude", Double.NaN),
                longitude = o.optDouble("longitude", Double.NaN),
                placeLabel = o.optString("placeLabel", ""),
                radiusMeters = o.optInt("radiusMeters", 150),
                trigger = o.optString("trigger", "enter"),
                persistent = o.optBoolean("persistent", false),
                enabled = o.optBoolean("enabled", true),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }
    }
}
