package io.github.mirancz.libreinfo.activity.onboarding.page

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mirancz.libreinfo.R
import io.github.mirancz.libreinfo.activity.onboarding.OnboardingPageScope

@Composable
internal fun OnboardingPageScope.FinishPage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(40.dp))

        Image(
            painter = painterResource(R.drawable.app_icon_foreground),
            contentDescription = null,
            modifier = Modifier.size(160.dp)
        )


        Spacer(Modifier.height(72.dp))

        Text(
            stringResource(R.string.onboarding_finish_title),
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )

        Spacer(Modifier.height(12.dp))

        Text(
            stringResource(R.string.onboarding_finish_text),
            fontSize = 18.sp,
            textAlign = TextAlign.Center,
        )
    }
}




