package io.github.mirancz.libreinfo

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import io.github.mirancz.libreinfo.activity.MainActivity
import io.github.mirancz.libreinfo.activity.settings.shortcut.Shortcut
import io.github.mirancz.libreinfo.nav.NavRoute
import io.github.mirancz.libreinfo.parsing.storage.manager.IdStorage
import io.github.mirancz.libreinfo.settings.Preferences
import kotlinx.serialization.json.Json

object ShortcutManager {


    fun syncShortcuts(context: Context, storage: IdStorage) {
        ShortcutManagerCompat.removeAllDynamicShortcuts(context)

        for ((i, shortcut) in Preferences.shortcuts.shortcuts.withIndex()) {
            addShortcut(context, storage, shortcut, i)
        }
    }

    private fun addShortcut(context: Context, storage: IdStorage, shortcut: Shortcut, rank: Int) {
        // TODO set icon color, size, and maybe background
        val dynamicShortcut = ShortcutInfoCompat.Builder(context, "id_${rank}")
            .setShortLabel(shortcut.text(context, storage))
            .setIcon(IconCompat.createWithResource(context, shortcut.icon()))
            .setIntent(
                Intent(Intent.ACTION_VIEW).apply {
                    setClass(context, MainActivity::class.java)

                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP

                    putRoute(shortcut.route(storage))
                }
            )
            .setRank(rank)
            .build()

        ShortcutManagerCompat.pushDynamicShortcut(context, dynamicShortcut)
    }

    private fun Intent.putRoute(route: NavRoute): Intent {
        putExtra("route", Json.encodeToString(route))

        return this
    }

    fun Intent.getRouteOrNull(): NavRoute? {
        val str = getStringExtra("route") ?: return null

        return Json.decodeFromString(str)
    }

}