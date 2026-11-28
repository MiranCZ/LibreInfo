package io.github.mirancz.libreinfo.settings

import android.content.Context

object Preferences {
    val settings = PreferenceFile("settings")
    val favouriteStops = FavouriteStops("favStops")

    private val all = listOf(settings, favouriteStops)

    @JvmStatic
    fun init(context: Context) = all.forEach { it.init(context) }
}