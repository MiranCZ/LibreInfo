package io.github.mirancz.libreinfo.activity.connection

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.valentinilk.shimmer.Shimmer
import io.github.mirancz.libreinfo.util.load.toAppError
import io.github.mirancz.libreinfo.util.load.toLoadState
import io.github.mirancz.libreinfo.R
import io.github.mirancz.libreinfo.activity.ConnectionPagingSource
import io.github.mirancz.libreinfo.activity.SearchOption
import io.github.mirancz.libreinfo.nav.NavRoute
import io.github.mirancz.libreinfo.nav.NavState
import io.github.mirancz.libreinfo.settings.Preferences
import io.github.mirancz.libreinfo.ui.ScreenScaffold
import io.github.mirancz.libreinfo.ui.components.AsyncContent
import io.github.mirancz.libreinfo.ui.components.LineIcon
import io.github.mirancz.libreinfo.ui.components.Container
import io.github.mirancz.libreinfo.ui.components.Divider
import io.github.mirancz.libreinfo.ui.components.ErrorWidget
import io.github.mirancz.libreinfo.ui.components.LikeAction
import io.github.mirancz.libreinfo.ui.components.NothingHere
import io.github.mirancz.libreinfo.ui.components.ShimmerBox
import io.github.mirancz.libreinfo.ui.components.ShimmerLineIcon
import io.github.mirancz.libreinfo.ui.components.ShimmerText
import io.github.mirancz.libreinfo.ui.components.rememberActivityShimmer
import io.github.mirancz.libreinfo.util.request.RequestHelper
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import androidx.paging.LoadState as PagingLoadState

internal class ConnectionResultsViewModel(
    application: Context,
    fromStopId: RequestHelper.ConnectionPoint,
    toStopId: RequestHelper.ConnectionPoint,
    departureTime: String,
    isArrival: Boolean,
) : ViewModel() {
    val connections = Pager(PagingConfig(pageSize = 10, prefetchDistance = 4, enablePlaceholders = false)) {
        ConnectionPagingSource(application, fromStopId, toStopId, departureTime, isArrival)
    }.flow.cachedIn(viewModelScope)
}

@Composable
fun ConnectionsResultScreen(state: NavState, fromStop: RequestHelper.ConnectionPoint, toStop: RequestHelper.ConnectionPoint, departureTime: String?, isArrival: Boolean) {
    val context = LocalContext.current

    val departureTime = departureTime ?: LocalDateTime.now()
        .atZone(ZoneId.systemDefault())
        .toInstant()
        .truncatedTo(ChronoUnit.SECONDS)
        .toString()

    val vm = viewModel {
        ConnectionResultsViewModel(context, fromStop, toStop, departureTime, isArrival)
    }
    val connections = vm.connections.collectAsLazyPagingItems()

    ScreenScaffold(stringResource(R.string.connection_results), onBack = state.onBack, actions = {
        LikeAction(Preferences.favouriteConnections.isFavourite(
            fromStop.toSearchOption(),
            toStop.toSearchOption()
        )) {
            if (it) {
                Preferences.favouriteConnections.add(
                    fromStop.toSearchOption(),
                    toStop.toSearchOption()
                )
            } else {
                Preferences.favouriteConnections.remove(
                    fromStop.toSearchOption(),
                    toStop.toSearchOption()
                )
            }
        }
    }) {
        AsyncContent(
            connections.loadState.refresh.toLoadState(),
            onRetry = connections::retry,
            loading = { ConnectionsShimmer() },
        ) {
            if (connections.itemCount == 0) {
                NothingHere()
            } else {
                ConnectionList(state, connections)
            }
        }
    }
}

@Composable
private fun ConnectionList(state: NavState, connections: LazyPagingItems<ConnectionUi>) {
    val listState = rememberClosestConnectionListState(connections)

    LazyColumn(state = listState) {
        pageLoadItem("prepend", connections.loadState.prepend, onRetry = connections::retry)

        items(connections.itemCount, key = connections.itemKey { it.key }) { index ->
            connections[index]?.let { ConnectionCard(state,it) }
        }

        pageLoadItem("append", connections.loadState.append, onRetry = connections::retry)
    }
}

/**
 * Creates the list state already positioned at the connection closest to the searched time, with
 * the one before it peeking out above.
 *
 * Starting there, rather than scrolling there after the first frame, matters for paging: every
 * item that gets laid out counts as viewed, so a first frame at the top of the list would load
 * the previous page straight away.
 */
@Composable
private fun rememberClosestConnectionListState(connections: LazyPagingItems<ConnectionUi>): LazyListState {
    // itemSnapshotList, unlike connections[i], doesn't count as viewing the items
    val closestIndex = connections.itemSnapshotList.indexOfFirst { it?.isClosest == true }
    val peekOffset = with(LocalDensity.current) { 48.dp.roundToPx() }

    // the initial position only applies when the state is first created (not after rotation)
    return rememberLazyListState(
        initialFirstVisibleItemIndex = closestIndex.coerceAtLeast(0),
        initialFirstVisibleItemScrollOffset = -peekOffset,
    )
}

/** Shows a spinner while a page before/after the loaded ones is loading, or its error. */
private fun LazyListScope.pageLoadItem(key: String, state: PagingLoadState, onRetry: () -> Unit) {
    when (state) {
        is PagingLoadState.Loading -> item(key) { PageLoadingIndicator() }
        is PagingLoadState.Error -> item(key) {
            ErrorWidget(state.error.toAppError(), Modifier.padding(16.dp), onRetry)
        }
        is PagingLoadState.NotLoading -> {}
    }
}

@Composable
private fun PageLoadingIndicator() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ConnectionCard(state: NavState, connection: ConnectionUi) {
    Container(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(Modifier.fillMaxWidth()) {
            ConnectionHeader(connection)
            Spacer(Modifier.height(10.dp))
            for (leg in connection.legs) {
                when (leg) {
                    is WalkLegUi -> WalkLeg(leg)
                    is VehicleLegUi -> VehicleLeg(state, leg)
                }
            }
        }
    }
}

@Composable
private fun ConnectionHeader(connection: ConnectionUi) {
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.Top) {

            val countdown = if (connection.countdownMin < 0) {
                stringResource(R.string.connection_before, formatMinutes(-connection.countdownMin))
            } else if (connection.countdownMin == 0) {
                stringResource(R.string.connection_now)
            } else {
                stringResource(R.string.connection_in, formatMinutes(connection.countdownMin))
            }

            Text(
                countdown,
                fontWeight = if (connection.countdownMin < 0) FontWeight.Normal else FontWeight.Bold,
                fontSize = 16.sp
            )

            Spacer(Modifier.weight(1f))

            Text(
                formatMinutes(connection.durationMin),
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp
            )

        }

        Spacer(Modifier.height(4.dp))

        Divider()
    }
}

@Composable
private fun VehicleLeg(state: NavState, leg: VehicleLegUi) {
    val lineColor = Color(leg.alias.backgroundColor)
    val bg = MaterialTheme.colorScheme.surfaceContainer

    val openTripDetail = {
        state.onNavigate(NavRoute.TripDetail(null, leg.boardStopInternalId.toShort(), leg.tripId))
    }

    Column(Modifier.clickable(onClick = openTripDetail)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LineIcon(line = leg.alias, padding = 0.dp, scale = 0.85f)

            Text(
                leg.headsign,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(start = 6.dp)
            )
        }


        // FIXME hardcoded size but whatever
        @Composable
        fun lineIconSize(scale: Float = 1f): Dp =
            with(LocalDensity.current) { 31.sp.toDp() * scale }

        val lineX = lineIconSize(0.85f) / 2

        TimelineRow(lineColor, bg, Dot.FILLED, lineX, connectTop = true, connectBottom = true) {
            StopText(leg.boardTime, leg.boardStop)
        }
        TimelineRow(lineColor, bg, Dot.HOLLOW, lineX, connectTop = true, connectBottom = false) {
            StopText(leg.alightTime, leg.alightStop)
        }
    }
}

@Composable
private fun WalkLeg(leg: WalkLegUi) {
    val label = when (leg.kind) {
        WalkKind.TO_STOP -> stringResource(R.string.connection_walk_to_stop)
        WalkKind.TRANSFER -> stringResource(R.string.connection_walk_transfer)
        WalkKind.TO_DESTINATION -> stringResource(R.string.connection_walk_to_destination)
    }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        WalkGlyph()

        val text = if (leg.distance >= 0) {
            "$label ${formatMinutes(leg.durationMin)} (${leg.distance} m)"
        } else {
            "$label ${formatMinutes(leg.durationMin)}"
        }
        Text(
            text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun RowScope.StopText(time: String, stop: String) {
    Text(
        time,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        modifier = Modifier.padding(end = 8.dp)
    )
    Text(
        stop,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        modifier = Modifier.weight(1f)
    )
}

private enum class Dot { FILLED, HOLLOW, NONE }

@Composable
private fun TimelineRow(
    connectorColor: Color,
    bg: Color,
    dot: Dot,
    centerX: Dp,
    connectTop: Boolean,
    connectBottom: Boolean,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                val cx = centerX.toPx()
                val cy = size.height / 2
                val stroke = 3.dp.toPx()
                if (connectTop) {
                    drawLine(connectorColor, Offset(cx, 0f), Offset(cx, cy), stroke)
                }
                if (connectBottom) {
                    drawLine(connectorColor, Offset(cx, cy), Offset(cx, size.height), stroke)
                }
                val radius = 6.dp.toPx()
                when (dot) {
                    Dot.FILLED -> drawCircle(connectorColor, radius, Offset(cx, cy))
                    Dot.HOLLOW -> {
                        drawCircle(bg, radius, Offset(cx, cy))
                        drawCircle(
                            connectorColor,
                            radius,
                            Offset(cx, cy),
                            style = Stroke(2.5.dp.toPx())
                        )
                    }

                    Dot.NONE -> {}
                }
            }
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(24.dp))
        content()
    }
}

@Composable
private fun WalkGlyph() {
    Icon(
        painter = painterResource(R.drawable.person_walking_solid),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(22.dp)
    )
}

@Composable
private fun ConnectionsShimmer() {
    val shimmer = rememberActivityShimmer()
    Column {
        repeat(5) {
            ConnectionCardShimmer(shimmer)
        }
    }
}

@Composable
private fun ConnectionCardShimmer(shimmer: Shimmer) {
    Container(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ShimmerText(shimmer, widthFraction = 0.4f, variance = 0.1f, height = 22.dp)
                Spacer(Modifier.weight(1f))
                ShimmerText(shimmer, widthFraction = 0.2f, variance = 0.1f, height = 14.dp)
            }
            Spacer(Modifier.height(12.dp))
            repeat(2) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShimmerLineIcon(shimmer)
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 8.dp)
                    ) {
                        ShimmerText(
                            shimmer,
                            widthFraction = 0.55f,
                            variance = 0.15f,
                            height = 15.dp
                        )
                        Spacer(Modifier.height(3.dp))
                        ShimmerText(
                            shimmer,
                            widthFraction = 0.7f,
                            variance = 0.15f,
                            height = 12.dp
                        )
                    }
                    ShimmerBox(
                        Modifier
                            .width(40.dp)
                            .height(14.dp), shimmer
                    )
                }
            }
        }
    }
}
