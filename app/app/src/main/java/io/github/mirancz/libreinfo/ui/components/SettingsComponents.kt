package io.github.mirancz.libreinfo.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mirancz.libreinfo.R
import kotlin.reflect.KMutableProperty0

@Composable
fun SettingSwitch(label: String, state: KMutableProperty0<Boolean>, enabled: Boolean = true, onChange: (Boolean)->Unit = {}) {
    var checked by remember { mutableStateOf(state.get()) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            /*.padding(horizontal = 16.dp, vertical = 12.dp)*/,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 16.sp, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.3f))
        AppSwitch(checked = checked, enabled = enabled, onCheckedChange = {
            checked = it
            state.set(it)
            onChange(it)
        })
    }
}