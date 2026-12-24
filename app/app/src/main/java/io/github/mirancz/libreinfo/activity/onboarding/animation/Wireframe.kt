package io.github.mirancz.libreinfo.activity.onboarding.animation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Entry point for the onboarding animations. The wireframe helpers are members of
 * [WireframeScope], so they are only reachable inside [content] (or from a
 * `WireframeScope.` extension) and can't be imported by the rest of the app.
 */
@Composable
internal fun WireframeScene(content: @Composable WireframeScope.() -> Unit) =
    WireframeScopeImpl.content()

private object WireframeScopeImpl : WireframeScope()

@Suppress("PropertyName")
@Stable
internal sealed class WireframeScope {

    /* =================================================================
     * LAYOUT SIZES
     * The finger targets are worked out from these sizes, so if you
     * change the layout, the finger still lands in the right place.
     * All positions are in dp from the top-left of the frame's content area.
     * ================================================================= */

    private val FrameWidth = 220.dp
    private val FrameHeight = 176.dp
    private val FramePadding = 14.dp
    val ContentWidth = FrameWidth - FramePadding * 2      // 192dp
    val ContentHeight = FrameHeight - FramePadding * 2    // 148dp

    val TopBarHeight = 22.dp
    val IconSize = 22.dp
    val RowHeight = 32.dp
    val RowGap = 8.dp
    val RowPadding = 10.dp

    private val PopupWidth = 176.dp
    private val PopupHeight = 76.dp
    private val PopupPadding = 12.dp
    private val ButtonWidth = 56.dp
    private val ButtonHeight = 20.dp

    val FingerStart = DpOffset(ContentWidth * 0.6f, ContentHeight - 16.dp)

    /** Center of the [ConfirmPopup] button, when the popup is centered in the [Frame]. */
    val PopupButtonCenter = DpOffset(
        x = (ContentWidth + PopupWidth) / 2 - PopupPadding - ButtonWidth / 2,
        y = (ContentHeight + PopupHeight) / 2 - PopupPadding - ButtonHeight / 2,
    )

    /* =================================================================
     * FRAME + SKELETON PIECES
     * ================================================================= */

    /** Fixed size on purpose: the finger coordinates depend on it. */
    @Composable
    fun Frame(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
        Surface(
            modifier = modifier.requiredSize(FrameWidth, FrameHeight),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
        ) {
            Box(Modifier.fillMaxSize().padding(FramePadding), content = content)
        }
    }

    @Composable
    fun skeleton() = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

    @Composable
    fun PlaceholderBar(width: Dp, height: Dp, color: Color = skeleton()) {
        Box(Modifier.width(width).height(height).clip(CircleShape).background(color))
    }

    @Composable
    fun ListRow(firstLineWidth: Dp, trailing: @Composable () -> Unit = {}) {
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
            Box(Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).background(skeleton()))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PlaceholderBar(firstLineWidth, 7.dp)
                PlaceholderBar(48.dp, 5.dp, onSurface.copy(alpha = 0.08f))
            }
            trailing()
        }
    }

    @Composable
    fun ConfirmPopup(confirmed: Boolean) {
        val accent = MaterialTheme.colorScheme.primary
        val buttonColor by animateColorAsState(
            targetValue = if (confirmed) accent else accent.copy(alpha = 0.35f),
            animationSpec = tween(180),
            label = "button",
        )
        Surface(
            modifier = Modifier.size(PopupWidth, PopupHeight),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
            shadowElevation = 6.dp,
        ) {
            Box(Modifier.fillMaxSize().padding(PopupPadding)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlaceholderBar(90.dp, 9.dp, accent.copy(alpha = 0.7f))
                    PlaceholderBar(132.dp, 6.dp)
                }
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(ButtonWidth, ButtonHeight)
                        .clip(CircleShape)
                        .background(buttonColor)
                )
            }
        }
    }

    /* =================================================================
     * THE FAKE FINGER
     * ================================================================= */

    @Composable
    fun rememberFingerState(start: DpOffset = FingerStart): FingerState =
        remember { FingerState(start) }

    /** Call this last inside [Frame] so it's drawn on top of everything. */
    @Composable
    fun Finger(state: FingerState) {
        val cs = MaterialTheme.colorScheme
        // The animated values are only read inside graphicsLayer, so each frame
        // just redraws instead of recomposing.
        Box(
            Modifier
                .graphicsLayer {
                    centerOn(state)
                    scaleX = state.rippleScale.value
                    scaleY = state.rippleScale.value
                    alpha = state.rippleAlpha.value * state.alpha.value
                }
                .size(22.dp)
                .clip(CircleShape)
                .background(cs.primary)
        )
        Box(
            Modifier
                .graphicsLayer {
                    centerOn(state)
                    scaleX = state.scale.value
                    scaleY = state.scale.value
                    alpha = state.alpha.value
                }
                .size(16.dp)
                .clip(CircleShape)
                .background(cs.onSurface)
                .border(2.dp, cs.surface, CircleShape)
        )
    }
}

@Stable
internal class FingerState(start: DpOffset) {
    internal val x = Animatable(start.x.value)
    internal val y = Animatable(start.y.value)
    internal val alpha = Animatable(0f)
    internal val scale = Animatable(1f)
    internal val rippleScale = Animatable(0.4f)
    internal val rippleAlpha = Animatable(0f)

    suspend fun show(durationMillis: Int = 200) {
        alpha.animateTo(1f, tween(durationMillis))
    }

    suspend fun hide(durationMillis: Int = 250) {
        alpha.animateTo(0f, tween(durationMillis))
    }

    /** Moves to [target] (dp, from the top-left of the content area). */
    suspend fun moveTo(target: DpOffset, durationMillis: Int = 500) {
        coroutineScope {
            val spec = tween<Float>(durationMillis, easing = FastOutSlowInEasing)
            launch { x.animateTo(target.x.value, spec) }
            launch { y.animateTo(target.y.value, spec) }
        }
    }

    /** Press in, run [onPress] at the moment of contact, ripple out, release. */
    suspend fun tap(onPress: () -> Unit = {}) {
        coroutineScope {
            scale.animateTo(0.82f, tween(110))
            onPress()
            launch {
                rippleScale.snapTo(0.4f)
                rippleAlpha.snapTo(0.45f)
                launch { rippleScale.animateTo(1.8f, tween(350)) }
                rippleAlpha.animateTo(0f, tween(350))
            }
            scale.animateTo(1f, tween(130))
        }
    }

    /** Jumps back to [position], hidden. Call this while the finger is invisible. */
    suspend fun reset(position: DpOffset) {
        x.snapTo(position.x.value)
        y.snapTo(position.y.value)
        alpha.snapTo(0f)
        scale.snapTo(1f)
        rippleAlpha.snapTo(0f)
    }
}

/** dp → px, so the finger lands in the same place on every screen density. */
private fun GraphicsLayerScope.centerOn(state: FingerState) {
    translationX = state.x.value.dp.toPx() - size.width / 2f
    translationY = state.y.value.dp.toPx() - size.height / 2f
}
