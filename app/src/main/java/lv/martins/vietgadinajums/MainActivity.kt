package lv.martins.vietgadinajums

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private lateinit var store: ReminderStore
    private lateinit var adapter: ReminderAdapter

    private val foregroundPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            askBackgroundLocation()
        }
    }

    private val backgroundPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) showBackgroundLocationDialog()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        store = ReminderStore(this)
        NotificationHelper.createChannel(this)

        adapter = ReminderAdapter(
            emptyList(),
            onToggle = { reminder, enabled ->
                val updated = reminder.copy(enabled = enabled)
                store.upsert(updated)
                if (enabled) GeofenceManager.register(this, updated)
                else GeofenceManager.remove(this, updated.id)
                refresh()
            },
            onDelete = { reminder ->
                GeofenceManager.remove(this, reminder.id)
                store.delete(reminder.id)
                refresh()
            },
            onClick = { reminder ->
                startActivity(
                    Intent(this, DetailActivity::class.java)
                        .putExtra("reminderId", reminder.id)
                )
            }
        )
        findViewById<RecyclerView>(R.id.recycler).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }
        findViewById<FloatingActionButton>(R.id.fabAdd).setOnClickListener {
            startActivity(Intent(this, EditReminderActivity::class.java))
        }
        requestPermissionsIfNeeded()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val list = store.loadAll().sortedByDescending { it.createdAt }
        adapter.update(list)
        findViewById<TextView>(R.id.emptyText).visibility =
            if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun requestPermissionsIfNeeded() {
        val missing = PermissionHelper.foregroundPermissions()
            .filter {
                checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED
            }
        if (missing.isNotEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Location")
                .setMessage(getString(R.string.location_permission_why))
                .setPositiveButton("OK") { _, _ ->
                    foregroundPermissionLauncher.launch(missing.toTypedArray())
                }
                .setNegativeButton(getString(R.string.cancel), null)
                .show()
        } else {
            askBackgroundLocation()
        }
    }

    /** Background location must be asked separately, after fine location. */
    private fun askBackgroundLocation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            !PermissionHelper.hasBackgroundLocation(this)
        ) {
            AlertDialog.Builder(this)
                .setTitle("Location in the background")
                .setMessage(getString(R.string.background_location_why))
                .setPositiveButton("OK") { _, _ ->
                    backgroundPermissionLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                }
                .setNegativeButton(getString(R.string.cancel), null)
                .show()
        }
    }

    private fun showBackgroundLocationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Location in the background")
            .setMessage(getString(R.string.background_location_why))
            .setPositiveButton(getString(R.string.open_settings)) { _, _ ->
                startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", packageName, null)
                    }
                )
            }
            .setNegativeButton(getString(R.string.cancel)) { _, _ ->
                Toast.makeText(this, getString(R.string.need_location_permission), Toast.LENGTH_LONG).show()
            }
            .show()
    }
}
