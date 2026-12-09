package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ClipboardEntry(
  val id: String,
  val text: String,
  val timestampMillis: Long,
  val isPinned: Boolean = false,
)

/**
 * Persists recent and pinned clipboard text clips locally on-device using JSON serialization.
 * Pinned entries always stay at the top; unpinned entries are capped at MAX_UNPINNED_ENTRIES.
 */
class ClipboardHistoryRepository private constructor(context: Context) {

  private val appContext = context.applicationContext
  private val prefs: SharedPreferences =
    appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _entries = MutableStateFlow(readEntries())
  val entries: StateFlow<List<ClipboardEntry>> = _entries.asStateFlow()

  private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
    if (key == KEY_ENTRIES_JSON) {
      _entries.value = readEntries()
    }
  }

  init {
    prefs.registerOnSharedPreferenceChangeListener(listener)
  }

  fun addClip(rawText: String, timestampMillis: Long = System.currentTimeMillis()) {
    if (rawText.isBlank()) return
    val boundedText = rawText.take(MAX_CLIP_LENGTH)
    val current = _entries.value.toMutableList()
    val existingIndex = current.indexOfFirst { it.text == boundedText }
    val updatedEntry = if (existingIndex >= 0) {
      val existing = current.removeAt(existingIndex)
      existing.copy(timestampMillis = timestampMillis)
    } else {
      ClipboardEntry(
        id = UUID.randomUUID().toString(),
        text = boundedText,
        timestampMillis = timestampMillis,
        isPinned = false,
      )
    }
    current.add(updatedEntry)
    saveNormalized(current)
  }

  fun togglePin(id: String) {
    val current = _entries.value.map { entry ->
      if (entry.id == id) entry.copy(isPinned = !entry.isPinned) else entry
    }
    saveNormalized(current)
  }

  fun deleteEntry(id: String) {
    val current = _entries.value.filterNot { it.id == id }
    saveNormalized(current)
  }

  fun clearUnpinned() {
    val pinnedOnly = _entries.value.filter { it.isPinned }
    saveNormalized(pinnedOnly)
  }

  fun clearAll() {
    saveNormalized(emptyList())
  }

  private fun saveNormalized(list: List<ClipboardEntry>) {
    val normalized = normalizeEntries(list)
    val array = JSONArray()
    normalized.forEach { item ->
      array.put(
        JSONObject().apply {
          put("id", item.id)
          put("text", item.text)
          put("ts", item.timestampMillis)
          put("pinned", item.isPinned)
        }
      )
    }
    prefs.edit().putString(KEY_ENTRIES_JSON, array.toString()).apply()
    _entries.value = normalized
  }

  private fun readEntries(): List<ClipboardEntry> {
    val raw = prefs.getString(KEY_ENTRIES_JSON, null).orEmpty()
    if (raw.isBlank()) return emptyList()
    return try {
      val array = JSONArray(raw)
      val parsed = buildList {
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val text = obj.optString("text", "")
          if (text.isBlank()) continue
          add(
            ClipboardEntry(
              id = obj.optString("id", UUID.randomUUID().toString()),
              text = text,
              timestampMillis = obj.optLong("ts", System.currentTimeMillis()),
              isPinned = obj.optBoolean("pinned", false),
            )
          )
        }
      }
      normalizeEntries(parsed)
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun normalizeEntries(list: List<ClipboardEntry>): List<ClipboardEntry> {
    val pinned = list.filter { it.isPinned }
      .sortedByDescending { it.timestampMillis }
    val unpinned = list.filterNot { it.isPinned }
      .sortedByDescending { it.timestampMillis }
      .take(MAX_UNPINNED_ENTRIES)
    return pinned + unpinned
  }

  companion object {
    private const val PREFS_NAME = "teclado_clipboard_prefs"
    private const val KEY_ENTRIES_JSON = "clipboard_entries_json"
    private const val MAX_UNPINNED_ENTRIES = 25
    private const val MAX_CLIP_LENGTH = 2000

    @Volatile
    private var INSTANCE: ClipboardHistoryRepository? = null

    fun getInstance(context: Context): ClipboardHistoryRepository {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: ClipboardHistoryRepository(context).also { INSTANCE = it }
      }
    }
  }
}
