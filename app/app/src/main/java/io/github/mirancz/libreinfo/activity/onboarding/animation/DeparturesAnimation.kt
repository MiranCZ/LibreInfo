package io.github.mirancz.libreinfo.activity.onboarding.animation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import io.github.mirancz.libreinfo.R
import io.github.mirancz.libreinfo.activity.settings.DepartureClickAction
import kotlinx.coroutines.delay
import kotlin.random.Random

private val WireframeScope.DepartureCenter
    get() = DpOffset(ContentWidth /2 , TopBarHeight + 48.dp + 32.dp)

@Composable
fun DeparturesScene(
    showLowFloor: Boolean,
    clickAction: DepartureClickAction,
    playing: Boolean = true,
    modifier: Modifier = Modifier,
) {
    WireframeScene {
        var initial by remember { mutableStateOf(true) }
        val finger = rememberFingerState()

        // The detail opened by tapping a departure, null = just the list
        var screen by remember { mutableStateOf<DepartureClickAction?>(null) }

        LaunchedEffect(playing, showLowFloor, clickAction) {
            val loopTimes = if (initial) 2 else 1
            initial = false

            for (i in 0 until loopTimes) {
                screen = null
                finger.hide()
                finger.reset(FingerStart)
                if (!playing) return@LaunchedEffect
                delay(750)

                finger.show()
                delay(350)

                finger.moveTo(DepartureCenter, durationMillis = 550)
                finger.tap { screen = clickAction }
                finger.hide()

                delay(1250)
            }
            screen = null
        }

        Frame(modifier) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TopBar()
                repeat(4) { i -> DepartureEntry(wheelChair = (i != 2 && showLowFloor)) }
            }

            // Drawn over the list instead of replacing it, so the rows keep their state
            AnimatedContent(
                targetState = screen,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(tween(220), initialScale = 0.92f)) togetherWith
                            fadeOut(tween(160))
                },
                label = "detail",
            ) { target ->
                if (target == null) {
                    Spacer(Modifier.fillMaxSize())
                } else {
                    // Same color as the frame, to cover the list underneath
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        when (target) {
                            DepartureClickAction.MAP -> MapDetail()
                            DepartureClickAction.TRIP_DETAIL -> RouteDetail()
                        }
                    }
                }
            }

            Finger(finger)
        }
    }
}

@Composable
private fun WireframeScope.TopBar() {
    Row(
        Modifier
            .fillMaxWidth()
            .height(TopBarHeight),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaceholderBar(84.dp, 12.dp)
    }
}

@Composable
private fun WireframeScope.DepartureEntry(
    wheelChair: Boolean,
    trailing: @Composable () -> Unit = {}
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(
        Modifier
            .fillMaxWidth()
            .height(24.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(onSurface.copy(alpha = 0.05f))
            .padding(horizontal = RowPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(skeleton())
        )
        Spacer(Modifier.width(10.dp))

        val lineWidth = remember { (72 + Random.nextInt(-32, 32)).dp }
        PlaceholderBar(lineWidth, 7.dp)

//        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
//            PlaceholderBar(firstLineWidth, 7.dp)
//            PlaceholderBar(48.dp, 5.dp, onSurface.copy(alpha = 0.08f))
//        }
        Spacer(Modifier.weight(1f))

        AnimatedVisibility(
            wheelChair,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f, animationSpec = tween(220)),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.92f, animationSpec = tween(160)),
        ) {
            Icon(
                painterResource(R.drawable.wheelchair_regular),
                contentDescription = null,
                modifier = Modifier.size(12.dp),
            )
        }

        Spacer(Modifier.width(6.dp))

        PlaceholderBar(16.dp, 7.dp)

        trailing()
    }
}

@Composable
private fun WireframeScope.MapDetail() {
    val street = skeleton()
    val accent = MaterialTheme.colorScheme.primary
    Spacer(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(10.dp))
            .drawWithCache {
                val (w, h) = size
                val route = Path().apply {
                    moveTo(0f, h * 0.85f)
                    lineTo(w * 0.35f, h * 0.6f)
                    lineTo(w, h * 0.6f)
                }
                val measure = PathMeasure().apply { setPath(route, false) }
                val routeStroke = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                onDrawBehind {
                    drawRect(street.copy(alpha = 0.05f))
                    drawLine(street, Offset(0f, h * 0.35f), Offset(w, h * 0.6f), 4.dp.toPx())
                    drawLine(street, Offset(w * 0.3f, 0f), Offset(w * 0.4f, h), 4.dp.toPx())
                    drawLine(street, Offset(w * 0.75f, 0f), Offset(w * 0.7f, h), 4.dp.toPx())
                    drawPath(route, accent.copy(alpha = 0.4f), style = routeStroke)
                    drawCircle(accent, 5.dp.toPx(), measure.getPosition(measure.length * 0.5f))
                }
            }
    )
}

@Composable
private fun WireframeScope.RouteDetail() {
    val onSurface = MaterialTheme.colorScheme.onSurface

    Column(
        Modifier
            .fillMaxWidth()
            .height(ContentHeight)
            .clip(RoundedCornerShape(10.dp))
            .background(onSurface.copy(alpha = 0.05f))
            .padding(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(skeleton())
            )

            Spacer(Modifier.width(8.dp))

            PlaceholderBar(96.dp, 12.dp)
        }

        for (i in 0 until 5) {
            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 6.dp)) {
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(skeleton())
                )

                Spacer(Modifier.width(8.dp))

                val textWidth = remember { (64 + Random.nextInt(-16, 16)).dp }
                PlaceholderBar(textWidth, 8.dp)

                Spacer(Modifier.weight(1f))

                PlaceholderBar(16.dp, 8.dp)
            }
        }


        Spacer(Modifier.width(10.dp))
    }
}
