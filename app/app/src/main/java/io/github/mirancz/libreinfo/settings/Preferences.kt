package io.github.mirancz.libreinfo.settings

import android.content.Context

object Preferences {
    val settings = PreferenceFile("settings")
    val favouriteStops = FavouriteStops("favStops")
    val favouriteConnections = FavouriteConnections("favConnections")
    val connectionPreferences = ConnectionPreferences("connectionPreferences")

    private val all = listOf(settings, favouriteStops, favouriteConnections, connectionPreferences)

    @JvmStatic
    fun init(context: Context) = all.forEach { it.init(context) }
}