package io.github.mirancz.libreinfo.activity.settings.shortcut

import android.content.Context
import io.github.mirancz.libreinfo.R
import io.github.mirancz.libreinfo.nav.NavRoute
import io.github.mirancz.libreinfo.parsing.storage.manager.IdStorage
import io.github.mirancz.libreinfo.util.request.RequestHelper
import kotlinx.serialization.Serializable
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@Serializable
sealed interface Shortcut {

    fun text(context: Context, storage: IdStorage): String
    fun icon(): Int

    fun route(storage: IdStorage): NavRoute

    @Serializable
    data object DepartureSelection : Shortcut {
        override fun text(context: Context, storage: IdStorage) = context.getString(R.string.departures)
        override fun icon() = R.drawable.bus_light_full
        override fun route(storage: IdStorage) = NavRoute.StopSearch(true)

    }

    @Serializable
    data class StopDeparture(val stopId: Short) : Shortcut {
        override fun text(context: Context, storage: IdStorage) = storage.stopStorage.getStop(stopId).name
        override fun icon() = R.drawable.stop
        override fun route(storage: IdStorage) = NavRoute.Departures(stopId)

    }

    @Serializable
    data class Connection(val fromId: Short, val toId: Short) : Shortcut {
        override fun text(context: Context, storage: IdStorage): String {
            return storage.stopStorage.getStop(fromId).name + " -> " + storage.stopStorage.getStop(toId).name
        }
        override fun icon() = R.drawable.route
        override fun route(storage: IdStorage): NavRoute {
            val from = storage.stopStorage.getStop(fromId)
            val to = storage.stopStorage.getStop(toId)



            return NavRoute.ConnectionResults(
                RequestHelper.ConnectionPoint.Stop(from),
                RequestHelper.ConnectionPoint.Stop(to),
                null,
                false
            )
        }

    }





}