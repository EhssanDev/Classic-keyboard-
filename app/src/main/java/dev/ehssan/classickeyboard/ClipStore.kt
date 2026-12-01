package dev.ehssan.classickeyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ClipItem(val text: String, val time: Long, val pinned: Boolean)

/**
 * Small on-device clipboard history. Pinned items never age out;
 * unpinned items are capped so the list stays usable from the keyboard.
 */
object ClipStore {
    private const val PREFS = "ck_clips"
    private const val KEY_ITEMS = "items"
    private const val MAX_UNPINNED = 30

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun list(ctx: Context): List<ClipItem> {
        val raw = prefs(ctx).getString(KEY_ITEMS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ClipItem(o.getString("t"), o.optLong("ts", 0L), o.optBoolean("p", false))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun save(ctx: Context, items: List<ClipItem>) {
        val arr = JSONArray()
        for (it in items) {
            val o = JSONObject()
            o.put("t", it.text)
            o.put("ts", it.time)
            o.put("p", it.pinned)
            arr.put(o)
        }
        prefs(ctx).edit().putString(KEY_ITEMS, arr.toString()).apply()
    }

    /** Adds (or bumps to top) a newly-copied string. */
    fun add(ctx: Context, text: String) {
        if (text.isBlank()) return
        val current = list(ctx).toMutableList()
        current.removeAll { it.text == text && !it.pinned }
        current.add(0, ClipItem(text, System.currentTimeMillis(), false))

        val pinned = current.filter { it.pinned }
        var unpinned = current.filter { !it.pinned }
        if (unpinned.size > MAX_UNPINNED) {
            unpinned = unpinned.take(MAX_UNPINNED)
        }
        // keep pinned items first in original relative order, then unpinned by recency
        save(ctx, pinned + unpinned)
    }

    fun togglePin(ctx: Context, item: ClipItem) {
        val current = list(ctx).toMutableList()
        val idx = current.indexOfFirst { it.text == item.text && it.time == item.time }
        if (idx >= 0) {
            val cur = current[idx]
            current[idx] = cur.copy(pinned = !cur.pinned)
            save(ctx, current)
        }
    }

    fun remove(ctx: Context, item: ClipItem) {
        val current = list(ctx).toMutableList()
        current.removeAll { it.text == item.text && it.time == item.time }
        save(ctx, current)
    }

    fun clear(ctx: Context) {
        // pinned items survive a "clear"; only the casual history is wiped
        val keep = list(ctx).filter { it.pinned }
        save(ctx, keep)
    }

    fun clearAll(ctx: Context) {
        save(ctx, emptyList())
    }
}
