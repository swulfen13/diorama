package com.diorama.app.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.diorama.app.scene.Timeline
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Text

/**
 * Timeline slider for the plan's moments, plus the nearest moment's date, title and text with source markers,
 * the narrator tour's Play/Stop button and, while the tour reads, its narration as a subtitle.
 */
@Composable
fun TimelinePanel(plan: ScenePlan, modifier: Modifier = Modifier) {
    val moments = plan.moments
    if (moments.size < 2) return
    val position by TimelineState.position.collectAsState()
    val index = Timeline.nearestMoment(moments.size, position)
    val current = moments[index]
    val tour by NarratorTour.status.collectAsState()
    val voiceStatus by FigureVoice.status.collectAsState()
    val voiceOn by FigureVoice.enabled.collectAsState()

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = current.date,
                style = PicoTheme.typography.labelMedium,
                color = PicoTheme.colorScheme.labelTertiary,
            )
            Text(
                text = stringResource(R.string.moment_counter, index + 1, moments.size),
                style = PicoTheme.typography.labelMedium,
                color = PicoTheme.colorScheme.labelTertiary,
            )
        }
        Text(
            text = current.title,
            style = PicoTheme.typography.titleMedium,
            color = PicoTheme.colorScheme.labelPrimary,
        )
        Text(
            text = Citations.cite(plan, current.text, current.sourceIds),
            style = PicoTheme.typography.bodyMedium,
            color = PicoTheme.colorScheme.labelSecondary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Slider(
                value = position,
                onValueChange = { TimelineState.position.value = it },
                modifier = Modifier.weight(1f),
                valueRange = 0f..(moments.size - 1).toFloat(),
                onValueChangeFinished = {
                    // Snap to the nearest moment when the hand lets go.
                    TimelineState.position.value = Timeline.nearestMoment(moments.size, TimelineState.position.value).toFloat()
                },
            )
            Button(onClick = { if (tour.playing) NarratorTour.stop("stop button") else NarratorTour.start(plan) }) {
                Text(text = stringResource(if (tour.playing) R.string.stop_tour else R.string.play_tour))
            }
            if (tour.playing && voiceStatus == VoiceStatus.READY) {
                Button(onClick = { FigureVoice.enabled.value = !voiceOn }) {
                    Text(text = stringResource(if (voiceOn) R.string.voice_on else R.string.voice_off))
                }
            }
        }
        tour.narration?.let { Subtitle(it) }
    }
}

/** The narrator's current text, shown like a film subtitle while the tour reads it. */
@Composable
private fun Subtitle(text: String) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = stringResource(R.string.narrator_label),
            style = PicoTheme.typography.labelMedium,
            color = PicoTheme.colorScheme.labelTertiary,
        )
        Text(
            text = rememberSpokenPart(text),
            style = PicoTheme.typography.bodyLargeMultiline,
            color = PicoTheme.colorScheme.labelPrimary,
        )
    }
}
