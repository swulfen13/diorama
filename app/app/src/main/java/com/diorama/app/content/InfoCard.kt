package com.diorama.app.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.diorama.app.R
import com.diorama.app.scene.Citations
import com.diorama.app.scene.ScenePlan
import com.diorama.app.scene.Speech
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text

/** Explains the object tapped in the Diorama window. Shows a hint while nothing is selected. */
@Composable
fun InfoCard(plan: ScenePlan, modifier: Modifier = Modifier) {
    val selectedId by SelectionState.selectedId.collectAsState()
    val obj = plan.objects.firstOrNull { it.id == selectedId }
    val line by FigureVoice.line.collectAsState()
    val voiceStatus by FigureVoice.status.collectAsState()
    val voiceOn by FigureVoice.enabled.collectAsState()

    if (obj == null) {
        Text(
            text = stringResource(R.string.tap_hint),
            style = PicoTheme.typography.bodySmall,
            color = PicoTheme.colorScheme.labelTertiary,
            modifier = modifier,
        )
        return
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = obj.label,
                style = PicoTheme.typography.titleSmall,
                color = PicoTheme.colorScheme.labelPrimary,
            )
            Text(
                text = obj.info?.let { Citations.cite(plan, it, obj.sourceIds) } ?: stringResource(R.string.no_info),
                style = PicoTheme.typography.bodyMedium,
                color = PicoTheme.colorScheme.labelSecondary,
            )
            line?.takeIf { it.objectId == obj.id }?.let { SpokenLineText(it.speaker, it.text, voiceStatus) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.End) {
            Button(onClick = { SelectionState.selectedId.value = null }) {
                Text(text = stringResource(R.string.close))
            }
            if (Speech.speaks(obj) && voiceStatus == VoiceStatus.READY) {
                Button(onClick = { FigureVoice.enabled.value = !voiceOn }) {
                    Text(text = stringResource(if (voiceOn) R.string.voice_on else R.string.voice_off))
                }
            }
        }
    }
}

/** The figure's first-person line as a quote with the speaker's name, framed as an imagined voice. */
@Composable
private fun SpokenLineText(speaker: String, text: String, voiceStatus: VoiceStatus) {
    Column(modifier = Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = stringResource(R.string.quoted_line, text),
            style = PicoTheme.typography.bodyLargeMultiline,
            color = PicoTheme.colorScheme.labelPrimary,
        )
        Text(
            text = "– $speaker · " + stringResource(R.string.imagined_voice),
            style = PicoTheme.typography.labelMedium,
            color = PicoTheme.colorScheme.labelTertiary,
        )
        if (voiceStatus == VoiceStatus.UNAVAILABLE) {
            Text(
                text = stringResource(R.string.voice_unavailable),
                style = PicoTheme.typography.labelSmall,
                color = PicoTheme.colorScheme.labelTertiary,
            )
        }
    }
}
