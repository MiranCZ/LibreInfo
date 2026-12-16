package io.github.mirancz.libreinfo.activity.connection

import android.content.Context
import android.location.LocationManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFrom
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoubleArrow
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.mirancz.libreinfo.R
import io.github.mirancz.libreinfo.activity.SearchKinds
import io.github.mirancz.libreinfo.activity.SearchOption
import io.github.mirancz.libreinfo.nav.NavResultEffect
import io.github.mirancz.libreinfo.nav.NavRoute
import io.github.mirancz.libreinfo.nav.NavState
import io.github.mirancz.libreinfo.parsing.storage.manager.AppContainer
import io.github.mirancz.libreinfo.settings.Preferences
import io.github.mirancz.libreinfo.ui.ScreenScaffold
import io.github.mirancz.libreinfo.ui.components.AppButton
import io.github.mirancz.libreinfo.ui.components.AppTextField
import io.github.mirancz.libreinfo.ui.components.ConfirmDialog
import io.github.mirancz.libreinfo.ui.components.Container
import io.github.mirancz.libreinfo.ui.components.Divider
import io.github.mirancz.libreinfo.ui.components.RadioButtonHorizontalSelection
import io.github.mirancz.libreinfo.ui.theme.extendedColors
import io.github.mirancz.libreinfo.util.PermissionHelper
import io.github.mirancz.libreinfo.util.location.LocationProviderFactory
import io.github.mirancz.libreinfo.util.request.RequestHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs

class ConnectionViewModel : ViewModel() {
    var from by mutableStateOf<SearchOption?>(null)
    var to by mutableStateOf<SearchOption?>(null)

    var fromSet by mutableStateOf(false)
    var toSet by mutableStateOf(false)

    var departureDateTime: LocalDateTime? by mutableStateOf(null)
    var isArrival: Boolean by mutableStateOf(false)
}

val WHEEL_ITEM_HEIGHT = 40.dp
val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("d.M.")
val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
const val FROM_STOP_KEY: String = "from"
const val TO_STOP_KEY: String = "to"


@Composable
fun ConnectionSearchScreen(state: NavState) {
    val vm: ConnectionViewModel = viewModel()
    val context = LocalContext.current

    var showTimePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            setupStopPlaceholders(context, vm)
        }
    }

    NavResultEffect<SearchOption>(FROM_STOP_KEY) {
        vm.fromSet = true
        vm.from = it
    }
    NavResultEffect<SearchOption.PickedStop>(TO_STOP_KEY) {
        vm.toSet = true
        vm.to = it
    }

    ScreenScaffold(stringResource(R.string.connection_search), onBack = state.onBack) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            StopsPicker(state, vm)

            Spacer(Modifier.height(8.dp))

            TimePicker(vm) { showTimePicker = true }

            Spacer(Modifier.height(16.dp))

            SearchButton(state, vm)

            Spacer(Modifier.height(24.dp))

            Favourites(state)
        }

        if (showTimePicker) {
            @Suppress("AssignedValueIsNeverRead")
            // linter is just lying here, setting `showTimePicker` DOES have side effects
            TimePickerDialog(
                initialDateTime = vm.departureDateTime ?: LocalDateTime.now(),
                onDismiss = {
                    showTimePicker = false
                },
                onConfirm = { dateTime, isArrival ->
                    vm.departureDateTime = dateTime
                    vm.isArrival = isArrival
                    showTimePicker = false
                }
            )
        }
    }
}

@Composable
fun Favourites(state: NavState) {
    val list = Preferences.favouriteConnections.connections
    val vm: ConnectionViewModel = viewModel()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (list.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {

//        Container {
//            Column {
//                Text("Oblíbené odjezdy", fontWeight = FontWeight.Bold)
//                Divider()
//            }
//        }
//
//        Spacer(Modifier.height(8.dp))


        for ((i, pair) in list.withIndex()) {
            // FIXME hardcoded 12.dp
            val top = if (i == 0) 12.dp else 4.dp
            val end = if (i == list.lastIndex) 12.dp else 4.dp

            val shape = RoundedCornerShape(top, top, end, end)

            Container(shape = shape, onClick = {
                vm.from = pair.first
                vm.to = pair.second

                scope.launch {
                    onSearch(state, context, vm)
                }
            }) {
                Column() {
                    SearchOptionText(pair.first)
                    Divider(Modifier.padding(vertical = 8.dp))


                    SearchOptionText(pair.second)
                }
            }
        }

        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun SearchOptionText(option: SearchOption) {
    val text = when (option) {
        is SearchOption.PickedStop -> option.stop.name
        is SearchOption.UserLocation -> stringResource(R.string.my_location)
        is SearchOption.POI -> TODO()
        else -> ""
    }

    val icon = when (option) {
        is SearchOption.PickedStop -> R.drawable.stop
        is SearchOption.UserLocation -> R.drawable.outline_my_location
        else -> R.drawable.stop
    }

    Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier
                .size(20.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(16.dp))

        Text(text)
    }

}

private suspend fun setupStopPlaceholders(
    context: Context,
    vm: ConnectionViewModel
) {
    val storage = AppContainer.storageProvider.getInstance()

    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val locationEnabled = LocationManagerCompat.isLocationEnabled(lm)
    val allowed = PermissionHelper.locationEnabled(context)

    if (allowed && locationEnabled) {
        val res = Preferences.connectionPreferences.getLocationPreset(storage)

        if (res.first != null && res.second != null) {
            if (!vm.fromSet) vm.from = res.first
            if (!vm.toSet) vm.to = res.second
        }
    } else {
        val res = Preferences.connectionPreferences.getSimplePreset()

        if (res.first != null && res.second != null) {
            val from = storage.stopStorage.getStop(res.first!!)
            val to = storage.stopStorage.getStop(res.second!!)

            if (!vm.fromSet) vm.from = SearchOption.PickedStop(from)
            if (!vm.toSet) vm.to = SearchOption.PickedStop(to)
        }
    }
}

@Composable
private fun TimePicker(vm: ConnectionViewModel, showDialog: () -> Unit) {
    Box {
        Container(onClick = {
            showDialog()
        }) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                )

                Spacer(Modifier.width(8.dp))

                val textId = if (vm.isArrival) R.string.arrival else R.string.departure

                Text(
                    stringResource(textId) + " ",
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.extendedColors.onSurfaceMedium,
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically
        ) {
            val departureDateTime = vm.departureDateTime
            val timeChosen = departureDateTime != null

            val text = if (timeChosen) {
                val date = departureDateTime.toLocalDate()
                val time = departureDateTime.toLocalTime()

                "${dateLabel(date)} ${time.format(TIME_FORMATTER)}"
            } else {
                stringResource(R.string.departure_now)
            }
            Text(
                text,
                fontWeight = FontWeight.Medium,
            )

            if (timeChosen) {
                IconButton(
                    onClick = {
                        vm.departureDateTime = null
                        vm.isArrival = false
                    },
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        modifier = Modifier
                            .size(20.dp)
                    )
                }
            } else {
                // slightly more to the end so it looks more normal
                Spacer(Modifier.width((20 + 16).dp))
            }
        }
    }
}

@Composable
private fun dateLabel(date: LocalDate): String {
    val today = LocalDate.now()
    return when (date) {
        today.minusDays(1) -> stringResource(R.string.date_yesterday)
        today -> stringResource(R.string.date_today)
        today.plusDays(1) -> stringResource(R.string.date_tomorrow)
        else -> date.format(DATE_FORMATTER)
    }
}

@Composable
private fun SearchButton(state: NavState, vm: ConnectionViewModel) {
    val from = vm.from
    val to = vm.to
    val context = LocalContext.current

    val scope = rememberCoroutineScope()

    val validStops = from != null && to != null && from != to

    AppButton(
        onClick = {
            if (validStops) {
                scope.launch {
                    onSearch(state, context, vm)
                }
            }
        },
        color = MaterialTheme.colorScheme.primary,
        enabled = validStops,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(stringResource(R.string.search))
    }
}

@Composable
private fun StopsPicker(state: NavState, vm: ConnectionViewModel) {
    val title = stringResource(R.string.stop_selection)

    Container(
        innerPadding = 8.dp,
    ) {
        Box {
            Column(Modifier.fillMaxWidth()) {
                StopField(
                    item = vm.from,
                    wasSet = vm.fromSet,
                    placeholder = stringResource(R.string.from),
                    pos = StopFieldPos.Top,
                    onClick = {
                        state.onNavigate(
                            NavRoute.StopPicker(
                                FROM_STOP_KEY,
                                SearchKinds(stops = true, locations = true, pois = false),
                                title
                            )
                        )
                    }
                )
                Divider()
                StopField(
                    item = vm.to,
                    wasSet = vm.toSet,
                    placeholder = stringResource(R.string.to),
                    pos = StopFieldPos.Bottom,
                    onClick = {
                        state.onNavigate(
                            NavRoute.StopPicker(
                                TO_STOP_KEY,
                                SearchKinds.of(SearchOption.PickedStop::class.java),
                                title,
                                false
                            )
                        )
                    }
                )
            }

            var rotation by remember { mutableFloatStateOf(0f) }
            val animatedRotation by animateFloatAsState(
                targetValue = rotation,
                animationSpec = tween(durationMillis = 300),
                label = "iconRotation"
            )
            IconButton(
                onClick = {
                    rotation += 180f
                    val from = vm.from
                    vm.from = vm.to
                    vm.to = from

                    vm.fromSet = true
                    vm.toSet = true
                },
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(horizontal = 6.dp)
                    .background(MaterialTheme.extendedColors.surfaceHighlight, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.SwapVert,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(32.dp)
                        .rotate(animatedRotation)
                )
            }
        }

    }
}


@Composable
private fun StopField(
    item: SearchOption?,
    wasSet: Boolean,
    placeholder: String,
    pos: StopFieldPos,
    onClick: () -> Unit
) {
    val text = when (item) {
        is SearchOption.PickedStop -> item.stop.name
        is SearchOption.UserLocation -> stringResource(R.string.my_location)
        is SearchOption.POI -> TODO()
        else -> ""
    }

    val icon = when (item) {
        is SearchOption.PickedStop -> R.drawable.stop
        is SearchOption.UserLocation -> R.drawable.outline_my_location
        else -> R.drawable.stop
    }

    Box {
        AppTextField(
            value = if (wasSet) text else "",
            placeHolder = if (!wasSet && text != "") text else placeholder,
            readOnly = true,
            leadingIcon = {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier
                        .size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            },
        )

        val shape = when (pos) {
            StopFieldPos.Top -> RoundedCornerShape(8.dp).copy(
                bottomEnd = CornerSize(0),
                bottomStart = CornerSize(0)
            )

            StopFieldPos.Bottom -> RoundedCornerShape(8.dp).copy(
                topEnd = CornerSize(0),
                topStart = CornerSize(0)
            )
        }

        Box(
            Modifier
                .matchParentSize()
                .clip(shape)
                .clickable(onClick = onClick)
        )
    }
}

@Composable
private fun TimePickerDialog(
    initialDateTime: LocalDateTime,
    onConfirm: (LocalDateTime, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val today = remember { LocalDate.now() }
    val dates = remember { (-1..14).map { today.plusDays(it.toLong()) } }
    val dateLabels = dates.map { dateLabel(it) }

    var dateIndex by remember {
        mutableStateOf(
            dates.indexOf(initialDateTime.toLocalDate()).coerceAtLeast(0)
        )
    }
    var hour by remember { mutableStateOf(initialDateTime.hour) }

    // should probably be `ceilDiv` but then the hour would need to be moved in certain cases
    var minuteIndex by remember { mutableStateOf(initialDateTime.minute / 5) }

    var isArrival by remember { mutableStateOf(false) }


    ConfirmDialog(
        stringResource(R.string.connection_date_time),
        stringResource(R.string.cancel),
        stringResource(R.string.confirm),
        onDismiss,
        onConfirm = {
            onConfirm(
                LocalDateTime.of(dates[dateIndex], LocalTime.of(hour, minuteIndex * 5)),
                isArrival
            )
        },
    ) {
        Column {
            RadioButtonHorizontalSelection(
                Modifier.fillMaxWidth(),
                initialValueIndex = if (isArrival) 0 else 1,
                options = listOf(
                    stringResource(R.string.arrival),
                    stringResource(R.string.departure)
                )
            ) { i ->
                isArrival = (i == 0)
            }

            Box(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .height(WHEEL_ITEM_HEIGHT)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.extendedColors.surfaceHighlight.copy(alpha = 0.6f))
                )

                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WheelPicker(
                        dateLabels,
                        startIndex = 1,
                        modifier = Modifier.weight(2f)
                    ) { dateIndex = it }

                    WheelPicker(
                        (0..<24).toList(),
                        Modifier.weight(1f),
                        infinite = true,
                        startIndex = initialDateTime.hour,
                        formatter = { "%02d".format(it) }
                    ) { hour = it }
                    Text(
                        ":",
                        color = MaterialTheme.extendedColors.onSurfaceMedium,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium
                    )


                    WheelPicker(
                        (0..<60 step 5).toList(),
                        Modifier.weight(1f),
                        infinite = true,
                        startIndex = initialDateTime.minute / 5,
                        formatter = { "%02d".format(it) }
                    ) { minuteIndex = it }
                }
            }
        }
    }
}

@Composable
private fun <T> WheelPicker(
    values: List<T>,
    modifier: Modifier = Modifier,
    infinite: Boolean = false,
    startIndex: Int = 0,
    formatter: (T) -> String = { it.toString() },
    onSelected: (Int) -> Unit = {},
) {
    val initialListIndex = if (infinite) {
        Int.MAX_VALUE / 2 - (Int.MAX_VALUE / 2 % values.size) + startIndex
    } else startIndex

    val listState = rememberLazyListState(initialListIndex)
    val flingBehavior = rememberSnapFlingBehavior(listState)

    // whichever item is closest to center
    val centerIndex by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
            info.visibleItemsInfo
                .minByOrNull { abs(it.offset + it.size / 2f - center) }
                ?.index ?: initialListIndex
        }
    }

    val fadeBrush = Brush.verticalGradient(
        0f to Color.Transparent,
        0.4f to Color.Black,
        0.6f to Color.Black,
        1f to Color.Transparent
    )

    LaunchedEffect(centerIndex) {
        onSelected(centerIndex % values.size)
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = WHEEL_ITEM_HEIGHT * 2),
        modifier = modifier
            .height(WHEEL_ITEM_HEIGHT * 5)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(brush = fadeBrush, blendMode = BlendMode.DstIn)
            }
    ) {
        items(count = if (infinite) Int.MAX_VALUE else values.size) {
            val index = it % values.size

            val selected = it == centerIndex

            val color =
                if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(WHEEL_ITEM_HEIGHT),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    formatter(values[index]),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 24.sp,
                    color = color
                )
            }
        }
    }

}

private suspend fun onSearch(state: NavState, context: Context, vm: ConnectionViewModel) {
    val from = vm.from
    val to = vm.to

    if (from == null || to == null) return

    val departureTime = vm.departureDateTime ?: LocalDateTime.now()

    val time = departureTime
        .atZone(ZoneId.systemDefault())
        .toInstant()
        .truncatedTo(ChronoUnit.SECONDS)
        .toString()

    savePreferences(from, to)

    val locationGetter = suspend {
        if (PermissionHelper.locationEnabled(context)) {
            LocationProviderFactory.create(context).getLastKnownLocation()
        } else {
            null
        }
    }

    val fromCon = when (from) {
        is SearchOption.PickedStop -> RequestHelper.ConnectionPoint.Stop(from.stop)
        is SearchOption.UserLocation -> {
            // TODO warn or  sth
            val loc = locationGetter() ?: return

            RequestHelper.ConnectionPoint.UserLocation(loc.latitude, loc.longitude)
        }

        is SearchOption.POI -> RequestHelper.ConnectionPoint.Location(
            from.location.latitude,
            from.location.longitude
        )
    }

    val toCon = when (to) {
        is SearchOption.PickedStop -> RequestHelper.ConnectionPoint.Stop(to.stop)
        is SearchOption.UserLocation -> {
            // TODO warn or  sth
            val loc = locationGetter() ?: return

            RequestHelper.ConnectionPoint.UserLocation(loc.latitude, loc.longitude)
        }

        is SearchOption.POI -> RequestHelper.ConnectionPoint.Location(
            to.location.latitude,
            to.location.longitude
        )
    }


    state.onNavigate(NavRoute.ConnectionResults(fromCon, toCon, time, vm.isArrival))
}

fun savePreferences(from: SearchOption, to: SearchOption) {
    val preference = Preferences.connectionPreferences

    preference.savePreset(from, to);
}


private enum class StopFieldPos {
    Top, Bottom
}
