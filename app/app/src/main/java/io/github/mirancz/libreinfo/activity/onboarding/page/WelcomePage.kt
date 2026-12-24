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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mirancz.libreinfo.R
import io.github.mirancz.libreinfo.activity.onboarding.OnboardingPageScope

@Composable
internal fun OnboardingPageScope.WelcomePage() {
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

        Text(
            "LibreInfo",
            color = Color.White,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(36.dp))

        Text(
            stringResource(R.string.onboarding_welcome_title),
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )

        Spacer(Modifier.height(12.dp))

        Text(
            stringResource(R.string.onboarding_welcome_text),
            fontSize = 18.sp,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(24.dp))

        DiscordText()
    }
}

@Composable
private fun DiscordText() {
    val linkText = stringResource(R.string.onboarding_welcome_discord_link)
    val sentence = stringResource(R.string.onboarding_welcome_discord, linkText)
    val linkStart = sentence.indexOf(linkText)

    val linkStyle = TextLinkStyles(
        SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline
        )
    )

    Text(
        buildAnnotatedString {
            if (linkStart < 0) {
                append(sentence)
                return@buildAnnotatedString
            }

            append(sentence.substring(0, linkStart))
            withLink(LinkAnnotation.Url("https://discord.gg/Rzn4D9BQHr", linkStyle)) {
                append(
                    linkText
                )
            }
            append(sentence.substring(linkStart + linkText.length))
        },
        fontSize = 18.sp,
        textAlign = TextAlign.Center,
    )
}