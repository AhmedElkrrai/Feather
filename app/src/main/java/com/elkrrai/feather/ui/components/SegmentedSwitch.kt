package com.elkrrai.feather.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import com.elkrrai.feather.ui.LocalPermanentMenu
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** A few options in one rounded switch, as wide as its space; the picked one is lit in blue. For a handful of equal views of one screen. */
@Composable
fun SegmentedSwitch(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** The switch's own background; a switch on a card takes a darker one to stand out from it. */
    container: Color = MaterialTheme.colorScheme.surfaceContainer,
    /** Which options can be picked. */
    enabled: (Int) -> Boolean = { true },
    /** The background and text of an option while it is picked; null for the usual blue. */
    lit: (Int) -> Pair<Color, Color>? = { null },
) {
    val scheme = MaterialTheme.colorScheme
    // on a tablet the options are bigger: larger text and a taller target
    val tablet = LocalPermanentMenu.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(container)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        options.forEachIndexed { index, label ->
            val on = index == selected
            val own = lit(index)
            Text(
                text = label,
                textAlign = TextAlign.Center,
                style = if (tablet) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                fontWeight = if (on) FontWeight.Medium else FontWeight.Normal,
                color = when {
                    on -> own?.second ?: scheme.primary
                    enabled(index) -> scheme.onSurfaceVariant
                    else -> scheme.onSurfaceVariant.copy(alpha = 0.4f)
                },
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (on) own?.first ?: scheme.primary.copy(alpha = 0.16f) else Color.Transparent)
                    .selectable(selected = on, enabled = enabled(index), role = Role.Tab, onClick = { onSelect(index) })
                    .padding(vertical = if (tablet) 16.dp else 8.dp),
            )
        }
    }
}
