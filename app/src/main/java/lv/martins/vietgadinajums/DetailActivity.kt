package lv.martins.vietgadinajums

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

/**
 * Shows the full reminder — opened by tapping its notification.
 * Title at the top, the whole body below, place / radius / trigger info,
 * and Edit / Delete buttons.
 */
class DetailActivity : AppCompatActivity() {

    private lateinit var store: ReminderStore
    private var reminder: Reminder? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)
        store = ReminderStore(this)

        val id = intent.getStringExtra("reminderId")
        reminder = id?.let { store.find(it) }
        val r = reminder
        if (r == null) {
            Toast.makeText(this, getString(R.string.reminder_gone), Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        findViewById<TextView>(R.id.textTitle).text = r.displayTitle()
        findViewById<TextView>(R.id.textBody).text = r.body
        val place = when {
            r.placeLabel.isNotBlank() -> r.placeLabel
            r.hasLocation() -> String.format(Locale.US, "%.5f, %.5f", r.latitude, r.longitude)
            else -> "—"
        }
        findViewById<TextView>(R.id.textInfo).text =
            "${r.triggerLabel()} · ${if (r.persistent) getString(R.string.repeats) else getString(R.string.one_off)}\n" +
            getString(R.string.place, place, r.radiusMeters)

        findViewById<Button>(R.id.buttonEdit).setOnClickListener {
            startActivity(
                Intent(this, EditReminderActivity::class.java)
                    .putExtra("reminderId", r.id)
            )
            finish()
        }
        findViewById<Button>(R.id.buttonDelete).setOnClickListener {
            GeofenceManager.remove(this, r.id)
            store.delete(r.id)
            finish()
        }
        findViewById<Button>(R.id.buttonClose).setOnClickListener { finish() }
    }
}
