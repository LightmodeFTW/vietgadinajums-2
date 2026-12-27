package lv.martins.vietgadinajums

import android.content.Context
import org.json.JSONArray

/**
 * Tiny JSON-file store in internal storage. No Room, no extra dependency,
 * nothing to migrate — the file is just a JSON array of reminders.
 */
class ReminderStore(context: Context) {
    private val file = context.getFileStreamPath(FILE_NAME)
    private val appContext = context.applicationContext

    @Synchronized
    fun loadAll(): MutableList<Reminder> {
        if (!file.exists()) return mutableListOf()
        return try {
            val text = file.readText()
            if (text.isBlank()) return mutableListOf()
            val arr = JSONArray(text)
            MutableList(arr.length()) { i -> Reminder.fromJson(arr.getJSONObject(i)) }
        } catch (e: Exception) {
            mutableListOf()
        }
    }

    @Synchronized
    fun saveAll(list: List<Reminder>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        appContext.openFileOutput(FILE_NAME, Context.MODE_PRIVATE).use {
            it.write(arr.toString().toByteArray(Charsets.UTF_8))
        }
    }

    @Synchronized
    fun upsert(reminder: Reminder) {
        val list = loadAll()
        val idx = list.indexOfFirst { it.id == reminder.id }
        if (idx >= 0) list[idx] = reminder else list.add(reminder)
        saveAll(list)
    }

    @Synchronized
    fun delete(id: String) {
        saveAll(loadAll().filter { it.id != id })
    }

    @Synchronized
    fun find(id: String): Reminder? = loadAll().firstOrNull { it.id == id }

    companion object {
        private const val FILE_NAME = "reminders.json"
    }
}
