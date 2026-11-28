package io.github.mirancz.libreinfo.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement.Absolute.spacedBy
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun RadioButtonHorizontalSelection(
    modifier: Modifier = Modifier,
    initialValueIndex: Int = 0,
    options: List<String>,
    onSelected: (Int) -> Unit
) {
    var selected by remember { mutableIntStateOf(initialValueIndex) }

    LaunchedEffect(Unit) {
        onSelected(initialValueIndex)
    }

    Row(
        modifier.selectableGroup(),
        horizontalArrangement = spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for ((i, e) in options.withIndex()) {
            SelectableOption(e, selected == i, onClick = {
                selected = i
                onSelected(selected)
            }, Modifier.weight(1f))
        }
    }

}

@Composable
private fun SelectableOption(
    text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme

    val containerColor by animateColorAsState(
        targetValue = if (selected) scheme.primary else scheme.surfaceVariant,
        animationSpec = spring(),
        label = "containerColor"
    )

    val contentColor by animateColorAsState(
        targetValue = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
        animationSpec = spring(),
        label = "contentColor"
    )

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .selectable(
                selected = selected, onClick = onClick, role = Role.RadioButton
            ),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        contentColor = contentColor
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}