package io.github.mirancz.libreinfo.settings

import io.github.mirancz.libreinfo.activity.settings.shortcut.Shortcut
import kotlinx.serialization.json.Json
import java.util.Collections
import kotlin.jvm.optionals.getOrNull

class ShortcutPreferences(name: String) : PreferenceFile(name) {

    val shortcuts: MutableList<Shortcut> by lazy { load() }

    private fun load(): MutableList<Shortcut> {
        val preference = get()

        val str = preference.getString("shortcuts").getOrNull() ?: return ArrayList()

        return Json.decodeFromString(str)
    }

    fun add(shortcut: Shortcut, rank: Int? = null) {
        if (rank == null) {
            shortcuts.add(shortcut)
        } else {
            shortcuts.add(rank, shortcut)
        }

        write()
    }

    fun remove(shortcut: Shortcut) {
        shortcuts.remove(shortcut)

        write()
    }

    fun move(from: Int, to: Int) {
        shortcuts.add(to, shortcuts.removeAt(from))
        write()
    }

    private fun write() {
        val preference = get()

        preference.putString("shortcuts", Json.encodeToString(shortcuts)).flush()
    }


}