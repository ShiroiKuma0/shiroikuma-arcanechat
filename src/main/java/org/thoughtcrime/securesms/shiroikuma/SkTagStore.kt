package org.thoughtcrime.securesms.shiroikuma

import android.content.Context
import androidx.preference.PreferenceManager
import java.io.File

/**
 * shiroikuma fork: the tag list, an Org file that all of 白い熊's apps share ([SkTagList] reads it); its path is a setting
 * of the UI page. This app only reads it. Without it the search works, but other words do not find a tag.
 */
object SkTagStore {
    /** Stored, and part of the UI export: never rename. */
    const val KEY = "sk_tag_list_path"

    private var kept: List<SkTag> = emptyList()
    private var keptOf = ""

    private fun prefs(context: Context) = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)

    @JvmStatic
    fun path(context: Context): String = prefs(context).getString(KEY, "").orEmpty()

    @JvmStatic
    fun store(context: Context, path: String) = prefs(context).edit().putString(KEY, path).apply()

    /** The tags of the list, read again when the file has changed; empty without one. Not for the main thread. */
    @Synchronized
    fun tags(context: Context): List<SkTag> {
        val path = path(context)
        if (path.isEmpty()) return emptyList()
        val file = File(path)
        val state = "$path|${file.length()}|${file.lastModified()}"
        if (state != keptOf) {
            kept = runCatching { SkTagList.parse(file.readText()) }.getOrDefault(emptyList())
            keptOf = state
        }
        return kept
    }
}
