package io.github.mirancz.libreinfo.activity.onboarding.animation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.mirancz.libreinfo.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** [nearestRank] is the row's position once the list is sorted by distance. */
private class WireframeStop(val nameWidth: Dp, val distance: String, val nearestRank: Int)

// In "alphabetical" order. The widths differ a lot so the eye can follow each row as it moves
private val Stops = listOf(
    WireframeStop(nameWidth = 92.dp, distance = "850 m", nearestRank = 1),
    WireframeStop(nameWidth = 48.dp, distance = "1,2 km", nearestRank = 2),
    WireframeStop(nameWidth = 72.dp, distance = "120 m", nearestRank = 0),
)

@Composable
fun LocationScene(
    granted: Boolean,
    playing: Boolean = true,
    modifier: Modifier = Modifier,
) = WireframeScene {
    var initial by remember { mutableStateOf(true) }

    var located by remember { mutableStateOf(false) }
    var sorted by remember { mutableStateOf(false) }
    // 0 = ring at the dot, 1 = fully expanded and invisible
    val pulse = remember { Animatable(1f) }

    LaunchedEffect(playing, granted) {
        located = false
        sorted = false
        pulse.snapTo(1f)
        if (!playing) return@LaunchedEffect

        val loopTimes = if (initial) 2 else 1
        val showSorted = initial || granted

        initial = false

        for (i in 0 until loopTimes) {
            delay(700)

            if (!showSorted) break

            located = true
            launch {
                repeat(2) {
                    pulse.snapTo(0f)
                    pulse.animateTo(1f, tween(750, easing = LinearOutSlowInEasing))
                }
            }
            delay(650)

            sorted = true
            if (granted) return@LaunchedEffect
            delay(2200)

            located = false
            sorted = false
            delay(500)
        }
    }

    // The frame has a fixed dp size, so its text must not grow with the system font size.
    // It is only decoration, hence also hidden from screen readers.
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f)) {
        Frame(modifier.clearAndSetSemantics {}) {
            Column(verticalArrangement = Arrangement.spacedBy(RowGap)) {
                TopBar(located, pulse = { pulse.value })

                Box(Modifier
                    .fillMaxWidth()
                    .height((RowHeight + RowGap) * Stops.size - RowGap)) {
                    Stops.forEachIndexed { index, stop ->
                        StopRow(stop, if (sorted) stop.nearestRank else index, located, sorted)
                    }
                }
            }
        }
    }
}

@Composable
private fun WireframeScope.TopBar(located: Boolean, pulse: () -> Float) {
    val dotColor by animateColorAsState(
        targetValue = if (located) MaterialTheme.colorScheme.primary else skeleton(),
        animationSpec = tween(200),
        label = "dot",
    )

    Row(
        Modifier
            .fillMaxWidth()
            .height(TopBarHeight),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .width(120.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(skeleton())
            )


        }

        Icon(
            painterResource(R.drawable.location_dot),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = dotColor
        )
    }
}

@Composable
private fun WireframeScope.StopRow(
    stop: WireframeStop,
    position: Int,
    showDistance: Boolean,
    sorted: Boolean,
) {
    val nearest = stop.nearestRank == 0
    val accent = MaterialTheme.colorScheme.primary

    val y by animateDpAsState(
        targetValue = (RowHeight + RowGap) * position,
        animationSpec = tween(450, easing = FastOutSlowInEasing),
        label = "y",
    )
    val highlight by animateColorAsState(
        targetValue = accent.copy(alpha = if (nearest && sorted) 0.16f else 0f),
        animationSpec = tween(300),
        label = "highlight",
    )

    Box(
        Modifier
            // The nearest stop passes over the others on its way up
            .zIndex(if (nearest) 1f else 0f)
            .offset { IntOffset(0, y.roundToPx()) }
            .clip(RoundedCornerShape(10.dp))
            // Same color as the frame: the rows are translucent and would show through each other
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .background(highlight)
    ) {
        val onSurface = MaterialTheme.colorScheme.onSurface
        Row(
            Modifier
                .fillMaxWidth()
                .height(RowHeight)
                .clip(RoundedCornerShape(10.dp))
                .background(onSurface.copy(alpha = 0.05f))
                .padding(horizontal = RowPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {

            Icon(
                painterResource(R.drawable.stop),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (nearest && showDistance) accent else skeleton()
            )
            Spacer(Modifier.width(10.dp))
            PlaceholderBar(stop.nameWidth, 8.5.dp)
            Spacer(Modifier.weight(1f))

            AnimatedVisibility(
                showDistance,
                enter = fadeIn(tween(250)),
                exit = fadeOut(tween(200))
            ) {
                Text(
                    stop.distance,
                    color = if (nearest) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

