package io.github.mirancz.libreinfo.activity.onboarding.animation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mirancz.libreinfo.activity.settings.DepartureClickAction
import io.github.mirancz.libreinfo.ui.components.Divider
import kotlinx.coroutines.delay
import kotlin.random.Random

private val WireframeScope.DepartureCenter
    get() = DpOffset(ContentWidth /2 , TopBarHeight + 48.dp + 32.dp)

@Composable
fun UpdatesScene(
    showPopup: Boolean,
    modifier: Modifier = Modifier,
) {
    var renderPopup by remember { mutableStateOf(false) }
    var waited by remember { mutableStateOf(false) }

    WireframeScene {
        val finger = rememberFingerState()

        LaunchedEffect(Unit) {
            delay(500)
            if (showPopup) {
                renderPopup = true
            }
            waited = true
        }

        LaunchedEffect(showPopup) {
            if (waited) {
                renderPopup = showPopup
            }
        }

        // The frame has a fixed dp size, so its text must not grow with the system font size.
        // It is only decoration, hence also hidden from screen readers.
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f)) {
            Frame(modifier) {
                Column() {
                    TopBar()
                    Spacer(Modifier.height(6.dp))

                    repeat(4) { MenuEntry() }
                }

                // Drawn over the list instead of replacing it, so the rows keep their state
                AnimatedVisibility(
                    visible = renderPopup,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it * 3 / 2 } +
                            fadeIn(tween(200)),
                    exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it * 3 / 2 } +
                            fadeOut(tween(160)),
                    label = "update_popup",
                ) {
                    UpdatePopup()
                }

                Finger(finger)
            }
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
        Text("LibreInfo", fontSize = 12.sp)
    }
}

@Composable
private fun WireframeScope.MenuEntry() {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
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

        }

        Spacer(Modifier.height(4.dp))
        Divider()
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun WireframeScope.UpdatePopup() {
    val onSurface = MaterialTheme.colorScheme.onSurface

    Column(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .fillMaxWidth()
            .background(
                // so the background is not *actually* transparent
                onSurface.copy(alpha = 0.05f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
            )
            .padding(8.dp),
    ) {
        PlaceholderBar(72.dp, 6.dp)
        Spacer(Modifier.height(4.dp))

        PlaceholderBar(120.dp, 4.dp)
        Spacer(Modifier.height(2.dp))
        PlaceholderBar(64.dp, 4.dp)

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {

            Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(skeleton()))
            Spacer(Modifier.width(16.dp))
            Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))

        }
    }
}