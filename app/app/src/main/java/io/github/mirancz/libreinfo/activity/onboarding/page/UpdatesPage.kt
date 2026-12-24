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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mirancz.libreinfo.BuildConfig
import io.github.mirancz.libreinfo.R
import io.github.mirancz.libreinfo.activity.onboarding.OnboardingPageScope
import io.github.mirancz.libreinfo.activity.onboarding.animation.UpdatesScene
import io.github.mirancz.libreinfo.settings.AppSettings
import io.github.mirancz.libreinfo.settings.AppSettings.Updates.checkUpdates
import io.github.mirancz.libreinfo.ui.components.Container
import io.github.mirancz.libreinfo.ui.components.Divider
import io.github.mirancz.libreinfo.ui.components.SettingSwitch

@Composable
internal fun OnboardingPageScope.UpdatesPage() {
    val context = LocalContext.current

    var showPopup by remember { mutableStateOf(checkUpdates) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(32.dp))

            UpdatesScene(showPopup)

            Spacer(Modifier.height(48.dp))

            Text(
                stringResource(R.string.onboarding_updates_title),
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )

            Spacer(Modifier.height(12.dp))

            Text(
                stringResource(R.string.onboarding_updates_text),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(32.dp))

        Container() {
            Column {
                SettingSwitch(stringResource(R.string.onboarding_check_updates), AppSettings.Updates::checkUpdates) {
                    showPopup = it
                }

                Spacer(Modifier.height(4.dp))
                Divider()
                Spacer(Modifier.height(4.dp))

                if (BuildConfig.AUTO_UPDATE_ENABLED) {
                    SettingSwitch(stringResource(R.string.auto_download_updates), AppSettings.Updates::autoUpdateEnabled, enabled = showPopup) {}

                    Divider()
                    Spacer(Modifier.height(4.dp))
                }

                SettingSwitch(stringResource(R.string.onboarding_show_updates), AppSettings.Onboarding::showUpdates) {}
            }
        }
    }
}