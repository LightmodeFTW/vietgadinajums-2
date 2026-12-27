package lv.martins.vietgadinajums

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.switchmaterial.SwitchMaterial
import java.util.Locale

class ReminderAdapter(
    private var items: List<Reminder>,
    private val onToggle: (Reminder, Boolean) -> Unit,
    private val onDelete: (Reminder) -> Unit,
    private val onClick: (Reminder) -> Unit
) : RecyclerView.Adapter<ReminderAdapter.ViewHolder>() {

    class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val title: TextView = v.findViewById(R.id.textTitle)
        val detail: TextView = v.findViewById(R.id.textDetail)
        val enabled: SwitchMaterial = v.findViewById(R.id.switchEnabled)
        val delete: ImageButton = v.findViewById(R.id.buttonDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_reminder, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val r = items[position]
        holder.title.text = r.displayTitle()
        val place = when {
            r.placeLabel.isNotBlank() -> r.placeLabel
            r.hasLocation() -> String.format(Locale.US, "%.5f, %.5f", r.latitude, r.longitude)
            else -> "no place"
        }
        holder.detail.text = "${r.triggerLabel()} · ${if (r.persistent) "repeats" else "one-off"} · $place · ${r.radiusMeters} m"
        holder.enabled.setOnCheckedChangeListener(null)
        holder.enabled.isChecked = r.enabled
        holder.enabled.setOnCheckedChangeListener { _, checked -> onToggle(r, checked) }
        holder.delete.setOnClickListener { onDelete(r) }
        holder.itemView.setOnClickListener { onClick(r) }
    }

    override fun getItemCount(): Int = items.size

    fun update(newItems: List<Reminder>) {
        items = newItems
        notifyDataSetChanged()
    }
}
