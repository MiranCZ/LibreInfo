package io.github.mirancz.libreinfo.settings

import android.content.Context

object Preferences {
    val settings = PreferenceFile("settings")
    val favouriteStops = FavouriteStops("favStops")
    val favouriteConnections = FavouriteConnections("favConnections")
    val connectionPreferences = ConnectionPreferences("connectionPreferences")
    val shortcuts = ShortcutPreferences("shortcuts")

    private val all = listOf(settings, favouriteStops, favouriteConnections, connectionPreferences, shortcuts)

    @JvmStatic
    fun init(context: Context) = all.forEach { it.init(context) }
}