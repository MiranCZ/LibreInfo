package io.github.mirancz.libreinfo.settings

import io.github.mirancz.libreinfo.activity.SearchOption
import io.github.mirancz.libreinfo.model.types.Location
import io.github.mirancz.libreinfo.parsing.storage.manager.IdStorage
import kotlin.jvm.optionals.getOrNull

class ConnectionPreferences(name: String) : PreferenceFile(name) {





    fun savePreset(from: SearchOption, to: SearchOption) {
        val holder = get()

        holder.putString("complexFrom", getAsString(from))
        holder.putString("complexTo", getAsString(to))

        holder.flush()

        // if there is no location present save as simple as well
        if (from is SearchOption.PickedStop && to is SearchOption.PickedStop) {
            saveSimplePreset(from.stop.id, to.stop.id)
        }
    }

    private fun saveSimplePreset(fromId: Short, toId: Short) {
        val holder = get()

        holder.putInt("simpleFromId", fromId.toInt())
        holder.putInt("simpleToId", toId.toInt())

        holder.flush()
    }

    private fun getAsString(option: SearchOption): String {
        return when(option) {
            is SearchOption.PickedStop -> option.stop.id.toString()
            SearchOption.UserLocation -> "USER_LOCATION"
            is SearchOption.POI -> "${option.location.latitude},${option.location.longitude}@${option.name}"
        }
    }

    fun getSimplePreset(): Pair<Short?, Short?> {
        val holder = get()

        val from = holder.getInt("simpleFromId").getOrNull()?.toShort()
        val to = holder.getInt("simpleToId").getOrNull()?.toShort()

        return Pair(from, to)
    }

    fun getLocationPreset(storage: IdStorage): Pair<SearchOption?, SearchOption?> {
        val holder = get()

        val fromStr = holder.getString("complexFrom").getOrNull()
        val toStr = holder.getString("complexTo").getOrNull()

        val from = fromStr?.let { getFromString(it, storage) }
        val to = toStr?.let { getFromString(it, storage) }

        return Pair(from, to)
    }

    private fun getFromString(str: String, storage: IdStorage): SearchOption {
        if (str == "USER_LOCATION") return SearchOption.UserLocation
        if (str.contains("@")) {
            val args = str.split("@")
            val name = args[1];
            val locPart = args[0].split(",")

            return SearchOption.POI(Location(locPart[0].toDouble(), locPart[1].toDouble()), name)
        }

        return SearchOption.PickedStop(storage.stopStorage.getStop(str.toShort()))
    }

}