package lv.martins.vietgadinajums

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.MotionEvent
import android.widget.Button
import android.widget.CheckBox
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.material.slider.Slider
import com.google.android.material.textfield.TextInputEditText
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.cos
import kotlin.math.sin

/**
 * Create / edit a reminder. Title and body are separate fields:
 * the title is what shows in the notification, the body is the full text.
 *
 * Three ways in:
 *  - from the list / + button: type title + body yourself;
 *  - tap a reminder in the list, then Edit in its detail screen;
 *  - from Google Keep: Keep -> Share -> "Vietgādinājums" (ACTION_SEND).
 *    Keep has no public API, so Share is the integration. The note's title
 *    field arrives in EXTRA_SUBJECT and goes into the title field;
 *    the note text arrives in EXTRA_TEXT and goes into the body field.
 *    If there is no title field, the title is the first ~50 characters
 *    of the first line of the text — the body still keeps the full text.
 *
 * Map: OpenStreetMap (OSMDroid, no API key). Tap to place the marker,
 * slider sets the radius, the circle is drawn on the map. Address search
 * uses Nominatim and needs internet; tapping the map works offline
 * (with cached tiles).
 */
class EditReminderActivity : AppCompatActivity() {

    private lateinit var store: ReminderStore
    private lateinit var map: MapView
    private lateinit var editTitle: TextInputEditText
    private lateinit var editBody: TextInputEditText
    private lateinit var editPlace: TextInputEditText
    private lateinit var editSearch: TextInputEditText
    private lateinit var textRadius: TextView
    private lateinit var sliderRadius: Slider
    private lateinit var radioTrigger: RadioGroup
    private lateinit var checkRepeat: CheckBox

    private var editingId: String? = null
    private var picked: GeoPoint? = null
    private var marker: Marker? = null
    private var circle: Polygon? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // OSMDroid setup (offline cache + user agent, no API key).
        Configuration.getInstance().load(
            this, getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
        )
        Configuration.getInstance().userAgentValue = packageName

        setContentView(R.layout.activity_edit)
        store = ReminderStore(this)
        editTitle = findViewById(R.id.editTitle)
        editBody = findViewById(R.id.editBody)
        editPlace = findViewById(R.id.editPlace)
        editSearch = findViewById(R.id.editSearch)
        textRadius = findViewById(R.id.textRadius)
        sliderRadius = findViewById(R.id.sliderRadius)
        radioTrigger = findViewById(R.id.radioTrigger)
        checkRepeat = findViewById(R.id.checkRepeat)
        map = findViewById(R.id.map)

        setupMap()
        updateRadiusLabel()

        sliderRadius.addOnChangeListener { _, _, _ ->
            updateRadiusLabel()
            redrawCircle()
        }

        findViewById<Button>(R.id.buttonMyLocation).setOnClickListener { useMyLocation() }
        findViewById<Button>(R.id.buttonSearch).setOnClickListener { searchAddress() }
        findViewById<Button>(R.id.buttonSave).setOnClickListener { save() }

        // Editing an existing reminder?
        editingId = intent.getStringExtra("reminderId")
        val existing = editingId?.let { store.find(it) }
        if (existing != null) {
            editTitle.setText(existing.title)
            editBody.setText(existing.body)
            editPlace.setText(existing.placeLabel)
            sliderRadius.value = existing.radiusMeters.toFloat()
            checkRepeat.isChecked = existing.persistent
            when (existing.trigger) {
                "exit" -> radioTrigger.check(R.id.radioExit)
                "enter_or_exit" -> radioTrigger.check(R.id.radioBoth)
                else -> radioTrigger.check(R.id.radioEnter)
            }
            if (existing.hasLocation()) placeMarker(GeoPoint(existing.latitude, existing.longitude))
            updateRadiusLabel()
        } else if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            // Shared in from Keep (or another app).
            // Title field -> title field, text -> body field. No title field?
            // Then the first ~50 chars of the first line become the title.
            val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty()
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
            val title = if (subject.isNotEmpty()) subject else Reminder.titleFromText(shared)
            editTitle.setText(title)
            editBody.setText(shared)
        }
    }

    private fun setupMap() {
        map.setTileSource(TileSourceFactory.MAPNIK)
        map.setMultiTouchControls(true)
        // Riga as the default view.
        map.controller.setZoom(13.0)
        map.controller.setCenter(GeoPoint(56.9496, 24.1052))
        // Let the map receive touches instead of the ScrollView scrolling.
        map.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                v.parent.requestDisallowInterceptTouchEvent(true)
            }
            false
        }
        val events = MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                placeMarker(p)
                return true
            }

            override fun longPressHelper(p: GeoPoint): Boolean = false
        })
        map.overlays.add(events)
    }

    private fun placeMarker(p: GeoPoint) {
        picked = p
        marker?.let { map.overlays.remove(it) }
        marker = Marker(map).apply {
            position = p
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            title = "Reminder place"
        }
        map.overlays.add(marker)
        redrawCircle()
        map.controller.animateTo(p)
        map.invalidate()
    }

    private fun redrawCircle() {
        val p = picked ?: return
        circle?.let { map.overlays.remove(it) }
        val radius = sliderRadius.value.toDouble()
        val points = ArrayList<GeoPoint>()
        for (deg in 0..360 step 5) {
            val rad = Math.toRadians(deg.toDouble())
            // Small-radius approximation — fine for 50–1000 m.
            val dLat = radius / 111_320.0 * sin(rad)
            val dLng = radius / (111_320.0 * cos(Math.toRadians(p.latitude))) * cos(rad)
            points.add(GeoPoint(p.latitude + dLat, p.longitude + dLng))
        }
        circle = Polygon().apply {
            setPoints(points)
            fillColor = Color.argb(60, 102, 20, 184)
            strokeColor = Color.argb(255, 102, 20, 184)
            strokeWidth = 2f
        }
        map.overlays.add(circle)
        map.invalidate()
    }

    private fun updateRadiusLabel() {
        textRadius.text = getString(R.string.radius, sliderRadius.value.toInt())
    }

    @SuppressLint("MissingPermission")
    private fun useMyLocation() {
        if (!PermissionHelper.hasFineLocation(this)) {
            Toast.makeText(this, getString(R.string.need_location_permission), Toast.LENGTH_LONG).show()
            return
        }
        LocationServices.getFusedLocationProviderClient(this)
            .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null) {
                    placeMarker(GeoPoint(location.latitude, location.longitude))
                } else {
                    Toast.makeText(this, "Could not get current location", Toast.LENGTH_SHORT).show()
                }
            }
    }

    /** Address search via Nominatim (OpenStreetMap). Needs internet. */
    private fun searchAddress() {
        val query = editSearch.text?.toString()?.trim().orEmpty()
        if (query.isEmpty()) {
            Toast.makeText(this, getString(R.string.search_empty), Toast.LENGTH_SHORT).show()
            return
        }
        Thread {
            try {
                val url = URL(
                    "https://nominatim.openstreetmap.org/search?format=json&limit=1&q=" +
                        URLEncoder.encode(query, "UTF-8")
                )
                val conn = url.openConnection() as HttpURLConnection
                conn.setRequestProperty("User-Agent", packageName)
                conn.connectTimeout = 10_000
                conn.readTimeout = 10_000
                val text = conn.inputStream.bufferedReader().readText()
                val arr = org.json.JSONArray(text)
                if (arr.length() == 0) {
                    runOnUiThread {
                        Toast.makeText(this, getString(R.string.search_no_results), Toast.LENGTH_SHORT).show()
                    }
                    return@Thread
                }
                val first = arr.getJSONObject(0)
                val lat = first.getDouble("lat")
                val lon = first.getDouble("lon")
                val label = first.optString("display_name", query)
                runOnUiThread {
                    placeMarker(GeoPoint(lat, lon))
                    map.controller.setZoom(15.0)
                    editPlace.setText(label)
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, getString(R.string.search_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun save() {
        val title = editTitle.text?.toString()?.trim().orEmpty()
        val body = editBody.text?.toString()?.trim().orEmpty()
        val point = picked
        if (title.isEmpty() || body.isEmpty() || point == null) {
            Toast.makeText(this, getString(R.string.need_title_body_place), Toast.LENGTH_LONG).show()
            return
        }
        val trigger = when (radioTrigger.checkedRadioButtonId) {
            R.id.radioExit -> "exit"
            R.id.radioBoth -> "enter_or_exit"
            else -> "enter"
        }
        val reminder = Reminder(
            id = editingId ?: java.util.UUID.randomUUID().toString(),
            title = title,
            body = body,
            latitude = point.latitude,
            longitude = point.longitude,
            placeLabel = editPlace.text?.toString()?.trim().orEmpty(),
            radiusMeters = sliderRadius.value.toInt(),
            trigger = trigger,
            persistent = checkRepeat.isChecked,
            enabled = true
        )
        store.upsert(reminder)
        GeofenceManager.register(this, reminder)
        if (!PermissionHelper.hasBackgroundLocation(this)) {
            Toast.makeText(this, getString(R.string.background_location_why), Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(this, getString(R.string.saved), Toast.LENGTH_SHORT).show()
        }
        finish()
    }

    override fun onResume() {
        super.onResume()
        map.onResume()
    }

    override fun onPause() {
        super.onPause()
        map.onPause()
    }
}
