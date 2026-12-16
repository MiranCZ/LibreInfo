package io.github.mirancz.libreinfo.activity.settings.shortcut

import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.mirancz.libreinfo.R
import io.github.mirancz.libreinfo.activity.SearchKinds
import io.github.mirancz.libreinfo.activity.SearchOption
import io.github.mirancz.libreinfo.nav.NavResultEffect
import io.github.mirancz.libreinfo.nav.NavRoute
import io.github.mirancz.libreinfo.nav.NavState
import io.github.mirancz.libreinfo.ui.ScreenScaffold
import io.github.mirancz.libreinfo.ui.components.Container

@Composable
fun ShortcutSelectionScreen(key: String, state: NavState) {
    NavResultEffect<SearchOption.PickedStop>("stop_shortcut") {
        state.onReturnValue(key, Shortcut.StopDeparture(it.stop.id))
    }

    val fromStr = stringResource(R.string.from)
    val toStr = stringResource(R.string.to)

    // FIXME is saveable ok?
    var from: Short? by rememberSaveable { mutableStateOf(null) }

    NavResultEffect<SearchOption.PickedStop>("from_stop") {
        from = it.stop.id

        state.onNavigate(
            NavRoute.StopPicker(
                "to_stop",
                SearchKinds.of(SearchOption.PickedStop::class.java),
                toStr,
                false
            )
        )
    }
    NavResultEffect<SearchOption.PickedStop>("to_stop") { to ->
        from?.let { from ->
            state.onReturnValue(key, Shortcut.Connection(from, to.stop.id))
        }
    }


    ScreenScaffold(stringResource(R.string.shortcut_selection), onBack = state.onBack) {
        Column(
            Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SelectionEntry(
                R.string.departures,
                R.drawable.bus_light_full
            ) {
                state.onReturnValue(key, Shortcut.DepartureSelection)
            }
            SelectionEntry(
                R.string.connection,
                R.drawable.route
            ) {
                state.onNavigate(
                    NavRoute.StopPicker(
                        "from_stop",
                        SearchKinds.of(SearchOption.PickedStop::class.java),
                        fromStr,
                        false
                    )
                )
            }

            val stopSelectionTitle = stringResource(R.string.stop_selection)
            SelectionEntry(
                R.string.stop,
                R.drawable.stop
            ) {
                state.onNavigate(
                    NavRoute.StopPicker(
                        "stop_shortcut",
                        SearchKinds.of(SearchOption.PickedStop::class.java),
                        stopSelectionTitle,
                        false
                    )
                )
            }
        }
    }
}



@Composable
private fun SelectionEntry(text: Int, icon: Int, onClick: () -> Unit) {
    Container(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.width(8.dp))

            Text(stringResource(text))

            Spacer(Modifier.weight(1f))

            Icon(
                painter = painterResource(R.drawable.chevron_left),
                contentDescription = null,
                Modifier
                    .size(20.dp)
                    .rotate(180f),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}