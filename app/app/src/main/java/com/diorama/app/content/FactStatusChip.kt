package com.diorama.app.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.diorama.app.R
import com.diorama.app.scene.FactStatus
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text

/**
 * Chip colors per status: four clearly different light hues with dark text (contrast > 7:1), and the
 * status is always written out, so it never depends on color alone.
 */
private val FactStatus.chipColor: Color
    get() = when (this) {
        FactStatus.ESTABLISHED -> Color(0xFF8FD9A0) // green
        FactStatus.DISPUTED -> Color(0xFFFFC266) // amber
        FactStatus.THEORY -> Color(0xFF9CC8FF) // blue
        FactStatus.LEGEND -> Color(0xFFE0A8F0) // violet
    }

private val ChipText = Color(0xFF14161A)

val FactStatus.labelRes: Int
    get() = when (this) {
        FactStatus.ESTABLISHED -> R.string.status_established
        FactStatus.DISPUTED -> R.string.status_disputed
        FactStatus.THEORY -> R.string.status_theory
        FactStatus.LEGEND -> R.string.status_legend
    }

val FactStatus.explanationRes: Int
    get() = when (this) {
        FactStatus.ESTABLISHED -> R.string.status_established_explained
        FactStatus.DISPUTED -> R.string.status_disputed_explained
        FactStatus.THEORY -> R.string.status_theory_explained
        FactStatus.LEGEND -> R.string.status_legend_explained
    }

/** Small colored label such as "Theory". */
@Composable
fun FactStatusChip(status: FactStatus, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(status.labelRes),
        style = PicoTheme.typography.labelSmall,
        color = ChipText,
        modifier = modifier
            .background(status.chipColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}
