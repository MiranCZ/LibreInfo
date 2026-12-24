package io.github.mirancz.libreinfo.activity.onboarding.page

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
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
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.mirancz.libreinfo.R
import io.github.mirancz.libreinfo.activity.onboarding.OnboardingPageScope
import io.github.mirancz.libreinfo.activity.onboarding.animation.LocationScene
import io.github.mirancz.libreinfo.settings.AppSettings
import io.github.mirancz.libreinfo.settings.AppSettings.Location.distanceSort
import io.github.mirancz.libreinfo.ui.components.Container
import io.github.mirancz.libreinfo.ui.components.PrimaryTextButton
import io.github.mirancz.libreinfo.ui.components.SettingSwitch
import io.github.mirancz.libreinfo.util.PermissionHelper

@Composable
internal fun OnboardingPageScope.LocationPage() {
    val context = LocalContext.current
    val activity = LocalActivity.current!!

    var granted by remember { mutableStateOf(PermissionHelper.locationEnabled(context)) }

    // user might have changed the state in settings
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        granted = PermissionHelper.locationEnabled(context)
    }

    var distanceSort by remember { mutableStateOf(distanceSort) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results: Map<String, Boolean> ->
        val requestedBefore = AppSettings.Location.locationPermissionsRequested
        granted = results.values.any { it }

        AppSettings.edit {
            AppSettings.Location.locationPermissionsRequested = true

            // granting from this page is an answer to the sorting question above it, so the
            // switch below turns on with it rather than leaving the permission unused
            if (granted && !distanceSort) {
                distanceSort = true
                AppSettings.Location.distanceSort = true
            }
        }

        if (granted) return@rememberLauncherForActivityResult

        val showRationale = ActivityCompat.shouldShowRequestPermissionRationale(
            activity, Manifest.permission.ACCESS_COARSE_LOCATION
        )

        // no rationale on a repeat ask means the system dialog is done appearing, and the app
        // settings page is the only place left to grant it
        if (showRationale || !requestedBefore) return@rememberLauncherForActivityResult

        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(32.dp))

            LocationScene(granted = granted && distanceSort)

            Spacer(Modifier.height(48.dp))

            Text(
                stringResource(R.string.onboarding_location_title),
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )

            Spacer(Modifier.height(12.dp))

            Text(
                stringResource(R.string.onboarding_location_text),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(32.dp))

        Container() {
            Column {
                Crossfade(granted) { isGranted ->
                    if (isGranted) {
                        SettingSwitch(
                            stringResource(R.string.sort_stops_by_distance),
                            AppSettings.Location::distanceSort
                        ) {
                            distanceSort = it
                        }
                    } else {
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "Povolte přístup k poloze pro nejpohodlnější používání aplikace",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Poloha se odesílá na server pouze když z ní hledáte spojení",
                                fontSize = 16.sp
                            )

                            Spacer(Modifier.height(8.dp))

                            PrimaryTextButton(stringResource(R.string.allow_location), Modifier.fillMaxWidth(), onClick = {
                                launcher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                )
                            })
                        }
                    }
                }
            }
        }

    }
}
