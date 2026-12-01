package io.github.mirancz.libreinfo.settings

import io.github.mirancz.libreinfo.activity.SearchOption
import kotlinx.serialization.json.Json
import kotlin.jvm.optionals.getOrNull

class FavouriteConnections(name: String) : PreferenceFile(name) {

    val connections: MutableList<Pair<SearchOption, SearchOption>> by lazy { load() }

    private fun load(): MutableList<Pair<SearchOption, SearchOption>> {
        val holder = get()

        val encoded = holder.getString("favourites").getOrNull() ?: return ArrayList()

        return Json.decodeFromString(encoded)
    }

    fun isFavourite(from: SearchOption, to: SearchOption): Boolean {
        return connections.contains(Pair(from, to))
    }

    fun add(from: SearchOption, to: SearchOption) {
        connections.add(Pair(from, to))

        write()
    }


    fun remove(from: SearchOption, to: SearchOption) {
        connections.remove(Pair(from, to))

        write()
    }

    private fun write() {
        val holder = get()

        holder.putString("favourites", Json.encodeToString(connections)).flush()
    }

}