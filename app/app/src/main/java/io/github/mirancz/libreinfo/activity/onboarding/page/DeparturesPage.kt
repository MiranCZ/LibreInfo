package io.github.mirancz.libreinfo.activity.onboarding.page

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mirancz.libreinfo.R
import io.github.mirancz.libreinfo.activity.onboarding.OnboardingPageScope
import io.github.mirancz.libreinfo.activity.onboarding.animation.DeparturesScene
import io.github.mirancz.libreinfo.activity.settings.DepartureClickAction
import io.github.mirancz.libreinfo.settings.AppSettings
import io.github.mirancz.libreinfo.ui.components.Container
import io.github.mirancz.libreinfo.ui.components.Divider
import io.github.mirancz.libreinfo.ui.components.RadioButtonHorizontalSelection
import io.github.mirancz.libreinfo.ui.components.SettingSwitch

@Composable
internal fun OnboardingPageScope.DeparturesPage() {
    var showLowFloor by remember { mutableStateOf(AppSettings.Departures.showLowFloor) }
    var clickAction by remember { mutableStateOf(AppSettings.Departures.clickAction) }

    val clickActions = listOf(DepartureClickAction.TRIP_DETAIL, DepartureClickAction.MAP)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(32.dp))

            DeparturesScene(showLowFloor, clickAction)

            Spacer(Modifier.height(48.dp))

            Text(
                stringResource(R.string.onboarding_departures_title),
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )

            Spacer(Modifier.height(12.dp))

            Text(
                stringResource(R.string.onboarding_departures_text),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(32.dp))

        Container() {
            Column {
                Text(stringResource(R.string.click_action_description), fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                RadioButtonHorizontalSelection(
                    initialValueIndex = clickActions.indexOf(clickAction),
                    options = listOf(stringResource(R.string.click_action_trip), stringResource(R.string.click_action_map)),
                ) {
                    clickAction = clickActions[it]
                    AppSettings.Departures.clickAction = clickActions[it]
                }

                Spacer(Modifier.height(8.dp))
                Divider()

                SettingSwitch(stringResource(R.string.show_lowfloor), AppSettings.Departures::showLowFloor) {
                    showLowFloor = it
                }
            }
        }
    }
}
