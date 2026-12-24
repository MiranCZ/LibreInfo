package io.github.mirancz.libreinfo.activity.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mirancz.libreinfo.R
import io.github.mirancz.libreinfo.activity.onboarding.OnboardingSection.DEPARTURES
import io.github.mirancz.libreinfo.activity.onboarding.OnboardingSection.LOCATION
import io.github.mirancz.libreinfo.activity.onboarding.OnboardingSection.UPDATES
import io.github.mirancz.libreinfo.activity.onboarding.OnboardingSection.WELCOME
import io.github.mirancz.libreinfo.activity.onboarding.page.DeparturesPage
import io.github.mirancz.libreinfo.activity.onboarding.page.FinishPage
import io.github.mirancz.libreinfo.activity.onboarding.page.LocationPage
import io.github.mirancz.libreinfo.activity.onboarding.page.UpdatesPage
import io.github.mirancz.libreinfo.activity.onboarding.page.WelcomePage
import io.github.mirancz.libreinfo.nav.NavState
import io.github.mirancz.libreinfo.settings.AppSettings
import io.github.mirancz.libreinfo.ui.ScreenScaffold
import io.github.mirancz.libreinfo.ui.components.AppButton
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.floor

enum class OnboardingSection(val key: String) {
    WELCOME("welcome"),
    UPDATES("updates"),
    LOCATION("location"),
    DEPARTURES("departures");

    companion object {
        fun pending() = entries.filter { it.key !in AppSettings.Onboarding.finishedSections }
    }
}

internal class OnboardingPage(
    val background: Color? = null,
    val section: OnboardingSection?,
    val content: @Composable OnboardingPageScope.() -> Unit
)

@Stable
internal sealed class OnboardingPageScope

private object OnboardingPageScopeImpl : OnboardingPageScope()

@Composable
fun OnboardingScreen(state: NavState) {
    ScreenScaffold(stringResource(R.string.onboarding), onBack = null) {
        OnboardingPager(state,
            OnboardingPage(background = MaterialTheme.colorScheme.primary, section = WELCOME) {
                WelcomePage()
            },
            OnboardingPage(section = LOCATION) {
                LocationPage()
            },
            OnboardingPage(section = DEPARTURES) {
                DeparturesPage()
            },
            OnboardingPage(section = UPDATES) {
                UpdatesPage()
            },
            OnboardingPage(background = MaterialTheme.colorScheme.primary, section = null) {
                FinishPage()
            }
        )
    }
}

@Composable
private fun OnboardingPager(nav: NavState, vararg pages: OnboardingPage) {
    // read once: the finish handler marks every section as seen, which would otherwise empty
    // the pager out from under the closing animation
    val shown = remember { OnboardingSection.pending().map { it.key }.toSet() }
    val pages = pages.filter { it.section == null || it.section.key in shown }

    val state = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    // the pager owns the position so that swiping and the buttons cannot disagree about it
    val currentPage = state.currentPage
    val goTo: (Int) -> Unit = { page -> scope.launch { state.animateScrollToPage(page) } }

//    BackHandler {
//        if (currentPage > 0) goTo(currentPage - 1)
//    }

    Box(Modifier.fillMaxSize()) {
        PageBackground(pages.map { it.background }, state)

        Column(
            modifier = Modifier.fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // the colored pages put their own artwork behind this row, so it needs light content
            val onBackground by animateColorAsState(
                if (pages[currentPage].background != null) Color.White
                else Color.White,// colorResource(R.color.secondary_color_light_tone),
                label = "topBarColor"
            )

            PagerTopBar(
                currentPage,
                pages.size,
                onBackground,
                onBack = { goTo(currentPage - 1) },
                onSkip = { goTo(pages.lastIndex) }
            )

            HorizontalPager(
                state,
                modifier = Modifier.weight(1f)
            ) { pageNumber ->
                val offset = (state.currentPage - pageNumber) + state.currentPageOffsetFraction

                Box(
                    Modifier
                        .fillMaxSize()
                        // content trails its own page and fades as it leaves, so the step
                        // between pages reads as depth instead of a flat slide
                        .graphicsLayer {
                            translationX = offset * size.width * 0.2f
                            alpha = 1f - offset.absoluteValue.coerceIn(0f, 1f)
                        }
                ) {
                    pages[pageNumber].content(OnboardingPageScopeImpl)
                }
            }

            Spacer(Modifier.height(8.dp))

            PagerIndicator(pages.size, currentPage)

            Spacer(Modifier.height(16.dp))

            AppButton(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(),
                onClick = {
                    if (currentPage + 1 < pages.size) goTo(currentPage + 1)
                    else finishOnboarding(nav)
                },
                color = MaterialTheme.colorScheme.primary,// colorResource(R.color.light_blue),
                enabled = true,
                border = null
            ) {
                Crossfade(currentPage + 1 < pages.size, label = "nextLabel") { hasNext ->
                    Text(
                        stringResource(if (hasNext) R.string.onboarding_next else R.string.onboarding_finish),
                        color = Color.White,
                        fontSize = 20.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * Draws the backgrounds of the two pages the pager currently sits between, cross-faded by how
 * far it has travelled, so a color follows its page in and out instead of being pinned to a
 * fixed index.
 */
@Composable
private fun PageBackground(colors: List<Color?>, state: PagerState) {
    val position = (state.currentPage + state.currentPageOffsetFraction)
        .coerceIn(0f, colors.lastIndex.toFloat())
    val from = floor(position).toInt()
    val to = (from + 1).coerceAtMost(colors.lastIndex)

    val fraction = position - from

    PageGradient(colors[from], 1f - fraction)
    PageGradient(colors[to], fraction)
}

private fun finishOnboarding(state: NavState) {
    AppSettings.edit {
        AppSettings.Onboarding.finishedFirst = true
        AppSettings.Onboarding.finishedSections = OnboardingSection.entries.map { it.key }
    }

    state.onBack()
}

@Composable
private fun PageGradient(color: Color?, alpha: Float) {
    if (color == null || alpha <= 0f) return

    Box(
        Modifier
            .fillMaxSize()
            .alpha(alpha)
            .background(
                Brush.verticalGradient(
                    0f to color,
                    0.37f to color.copy(alpha = 0.75f),
                    0.65f to color.copy(alpha = 0f)
                )
            )
    )
}


@Composable
private fun PagerTopBar(
    currentPage: Int,
    pageCount: Int,
    contentColor: Color,
    onBack: () -> Unit,
    onSkip: () -> Unit
) {
    Row(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(currentPage > 0, enter = fadeIn(), exit = fadeOut()) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.chevron_left),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = contentColor
                )
            }
        }

        Spacer(Modifier.weight(1f))

        AnimatedVisibility(currentPage + 1 < pageCount, enter = fadeIn(), exit = fadeOut()) {
            AppButton(onClick = onSkip, color = Color.Transparent, border = null) {
                Text(stringResource(R.string.onboarding_skip), color = contentColor)
            }
        }
    }
}

@Composable
fun PagerIndicator(pageCount: Int, currentPageIndex: Int, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val idle =
        MaterialTheme.colorScheme.onSurfaceVariant// colorResource(R.color.secondary_color_tone).copy(alpha = 0.3f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val active = index == currentPageIndex
            val width by animateDpAsState(if (active) 24.dp else 8.dp, label = "indicatorWidth")
            val color by animateColorAsState(if (active) accent else idle, label = "indicatorColor")

            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .clip(CircleShape)
                    .background(color)
                    .size(width = width, height = 8.dp)
            )
        }
    }
}



