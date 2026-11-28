package io.github.mirancz.libreinfo.parsing.types.stop

import io.github.mirancz.libreinfo.model.Stop
import io.github.mirancz.libreinfo.settings.Preferences

fun Stop.isFavourite(): Boolean {
    return Preferences.favouriteStops.isFavourite(this.id.toInt())
}

fun Stop.setFavourite(favourite: Boolean) {
    return Preferences.favouriteStops.setFavourite(this.id.toInt(), favourite)
}
