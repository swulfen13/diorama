package com.diorama.app.content

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.diorama.app.R
import com.diorama.app.scene.Citations
import com.diorama.app.scene.IslandLayout
import com.diorama.app.scene.ScenePlan
import com.diorama.app.scene.Speech
import com.diorama.app.scene.Timeline
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.IconButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Slider
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.foundation.tooltip
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter

/** Hologram cyan, the island's accent (rim, light, leader line). */
val HoloCyan = Color(0xFF5BE6FF)

/** Deeper cyan for accent text and the Play button, readable on light and dark glass. */
val HoloTeal = Color(0xFF0E93BA)

/**
 * The console in front of the hologram island, on frosted glass: the current moment's date and title in
 * large type (the narrator's words while the tour plays), the timeline slider with Play, and a few small
 * icon buttons (smaller, bigger, walk in, main window, leave). It replaces the main window while the island
 * is open; turning works by dragging the island itself. The handle at the bottom moves the console by hand
 * ([onMove], meters in Stage space), and it folds to a small bar with date and Play.
 */
@Composable
fun IslandConsole(plan: ScenePlan, onToggleMenu: () -> Unit, onLeave: () -> Unit, onMove: (Float, Float, Float) -> Unit) {
    val moments = plan.moments
    val position by TimelineState.position.collectAsState()
    val tour by NarratorTour.status.collectAsState()
    val zoom by IslandState.zoom.collectAsState()
    val collapsed by IslandState.consoleCollapsed.collectAsState()
    val walkedIn = zoom >= IslandLayout.WALK_IN_ZOOM
    if (moments.size < 2) return
    val index = Timeline.nearestMoment(moments.size, position)
    val current = moments[index]
    val playLabel = stringResource(if (tour.playing) R.string.stop_tour else R.string.play_tour)
    val onPlay = { if (tour.playing) NarratorTour.stop("island console") else NarratorTour.start(plan) }

    if (collapsed) {
        Column(modifier = Modifier.width(440.dp).padding(start = 24.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ConsoleIcon(if (tour.playing) R.drawable.ic_pause else R.drawable.ic_play, playLabel, accent = true, onClick = onPlay)
                Column(Modifier.weight(1f)) {
                    Text(text = current.date.uppercase(), style = PicoTheme.typography.labelMedium, color = HoloTeal)
                    Text(
                        text = stringResource(R.string.moment_counter, index + 1, moments.size),
                        style = PicoTheme.typography.labelMedium,
                        color = PicoTheme.colorScheme.labelTertiary,
                    )
                }
                VoiceToggle()
                ConsoleIcon(R.drawable.ic_expand, stringResource(R.string.console_unfold), small = true) {
                    IslandState.consoleCollapsed.value = false
                }
            }
            DragHandle(onMove)
        }
        return
    }

    Column(
        modifier = Modifier.width(820.dp).padding(start = 36.dp, end = 36.dp, top = 26.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        run {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Dot()
                Text(
                    text = current.date.uppercase(),
                    style = PicoTheme.typography.labelLarge,
                    color = HoloTeal,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.moment_counter, index + 1, moments.size),
                    style = PicoTheme.typography.labelLarge,
                    color = PicoTheme.colorScheme.labelTertiary,
                )
                Spacer(Modifier.width(8.dp))
                VoiceToggle()
                VolumeSlider()
                ConsoleIcon(R.drawable.ic_minimize, stringResource(R.string.console_fold), small = true) {
                    IslandState.consoleCollapsed.value = true
                }
            }
            Text(text = current.title, style = PicoTheme.typography.titleLarge, color = PicoTheme.colorScheme.labelPrimary)
            tour.narration?.let {
                Text(text = rememberSpokenPart(it), style = PicoTheme.typography.bodyLargeMultiline, color = PicoTheme.colorScheme.labelSecondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ConsoleIcon(
                    icon = if (tour.playing) R.drawable.ic_pause else R.drawable.ic_play,
                    label = playLabel,
                    onClick = onPlay,
                    accent = true,
                )
                Slider(
                    value = position,
                    onValueChange = { TimelineState.position.value = it },
                    modifier = Modifier.weight(1f),
                    valueRange = 0f..(moments.size - 1).toFloat(),
                    onValueChangeFinished = {
                        TimelineState.position.value = Timeline.nearestMoment(moments.size, TimelineState.position.value).toFloat()
                    },
                )
                ConsoleIcon(R.drawable.ic_zoom_out, stringResource(R.string.island_smaller), enabled = zoom > IslandLayout.MIN_ZOOM, small = true) {
                    IslandState.zoomBy(1f / IslandLayout.ZOOM_STEP)
                }
                ConsoleIcon(R.drawable.ic_zoom_in, stringResource(R.string.island_bigger), enabled = zoom < IslandLayout.MAX_ZOOM, small = true) {
                    IslandState.zoomBy(IslandLayout.ZOOM_STEP)
                }
                ConsoleIcon(
                    icon = if (walkedIn) R.drawable.ic_float else R.drawable.ic_walk,
                    label = stringResource(if (walkedIn) R.string.island_float else R.string.island_walk_in),
                    small = true,
                    onClick = IslandState::toggleWalkIn,
                )
                ConsoleIcon(R.drawable.ic_menu, stringResource(R.string.island_menu), small = true, onClick = onToggleMenu)
                ConsoleIcon(R.drawable.ic_exit, stringResource(R.string.leave_island), small = true, onClick = onLeave)
            }
            DragHandle(onMove)
        }
    }
}

/** Speaker button: voices on or off (crossed out when off or turned all the way down). */
@Composable
private fun VoiceToggle() {
    val on by FigureVoice.enabled.collectAsState()
    val volume by FigureVoice.volume.collectAsState()
    val audible = on && volume > 0f
    ConsoleIcon(
        icon = if (audible) R.drawable.ic_volume else R.drawable.ic_volume_off,
        label = stringResource(if (on) R.string.voice_on else R.string.voice_off),
        small = true,
    ) {
        if (on && volume == 0f) FigureVoice.volume.value = 0.7f else FigureVoice.enabled.value = !on
    }
}

/** Short slider for the loudness of narrator and figures. */
@Composable
private fun VolumeSlider() {
    val volume by FigureVoice.volume.collectAsState()
    val on by FigureVoice.enabled.collectAsState()
    Slider(
        value = volume,
        onValueChange = {
            FigureVoice.volume.value = it
            if (it > 0f && !on) FigureVoice.enabled.value = true
        },
        modifier = Modifier.width(150.dp).tooltip(text = stringResource(R.string.voice_volume)),
        valueRange = 0f..1f,
    )
}

/**
 * Grab bar at the bottom of the console, like the bar under a window: pinch it and move the hand to put the
 * console somewhere else. Drag amounts come in pixels and are turned into meters ([onMove]: right, up, toward the user).
 */
@Composable
private fun DragHandle(onMove: (Float, Float, Float) -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lengths = LocalPhysicalLengthConverter.current
    fun meters(px: Float) = with(density) { lengths.dpToLength(px.toDp(), LengthUnit.Meters) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .tooltip(text = stringResource(R.string.console_move))
            .pointerInput(Unit) {
                detectSpatialDragGesture(
                    context,
                    onDragStart = { _, _ -> },
                    onDragEnd = { _ -> },
                    onDragCancel = { _ -> },
                ) { drag -> onMove(meters(drag.dragAmount.x), -meters(drag.dragAmount.y), meters(drag.dragAmount.z)) }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.width(140.dp).height(7.dp).background(PicoTheme.colorScheme.labelTertiary, CircleShape))
    }
}

/**
 * Info panel for the object tapped on the island, on frosted glass beside the island: a small cyan kicker,
 * the object's name, what is known about it with source markers, and the figure's imagined line if it speaks.
 * A thin glowing line in the scene connects it to the object.
 */
@Composable
fun IslandInfoPanel(plan: ScenePlan) {
    val selectedId by SelectionState.selectedId.collectAsState()
    val obj = plan.objects.firstOrNull { it.id == selectedId } ?: return
    val line by FigureVoice.line.collectAsState()
    val voiceStatus by FigureVoice.status.collectAsState()
    val voiceOn by FigureVoice.enabled.collectAsState()
    val spoken = line?.takeIf { it.objectId == obj.id }

    Column(
        modifier = Modifier.width(360.dp).padding(start = 24.dp, end = 12.dp, top = 12.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Dot()
            Text(
                text = stringResource(if (Speech.speaks(obj)) R.string.kicker_person else R.string.kicker_object).uppercase(),
                style = PicoTheme.typography.labelMedium,
                color = HoloTeal,
                modifier = Modifier.padding(start = 8.dp),
            )
            Spacer(Modifier.weight(1f))
            if (spoken != null && voiceStatus == VoiceStatus.READY) {
                ConsoleIcon(
                    icon = if (voiceOn) R.drawable.ic_volume else R.drawable.ic_volume_off,
                    label = stringResource(if (voiceOn) R.string.voice_on else R.string.voice_off),
                    onClick = { FigureVoice.enabled.value = !voiceOn },
                )
            }
            ConsoleIcon(R.drawable.ic_close, stringResource(R.string.close)) { SelectionState.selectedId.value = null }
        }
        Text(text = obj.label, style = PicoTheme.typography.titleMedium, color = PicoTheme.colorScheme.labelPrimary)
        Text(
            text = obj.info?.let { Citations.cite(plan, it, obj.sourceIds) } ?: stringResource(R.string.no_info),
            style = PicoTheme.typography.bodyMedium,
            color = PicoTheme.colorScheme.labelSecondary,
        )
        spoken?.let {
            Row(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Accent bar beside the quote.
                Box(Modifier.width(3.dp).height(52.dp).background(HoloCyan, CircleShape))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.quoted_line, it.text),
                        style = PicoTheme.typography.bodyMedium,
                        color = PicoTheme.colorScheme.labelPrimary,
                    )
                    Text(
                        text = "– ${it.speaker} · " + stringResource(R.string.imagined_voice),
                        style = PicoTheme.typography.labelSmall,
                        color = PicoTheme.colorScheme.labelTertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun Dot() {
    Box(Modifier.size(8.dp).background(HoloCyan, CircleShape))
}

/** Round icon button with a tooltip naming the action; [accent] fills it with the hologram color (Play). */
@Composable
private fun ConsoleIcon(
    icon: Int,
    label: String,
    enabled: Boolean = true,
    accent: Boolean = false,
    small: Boolean = false,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        size = if (small) IconButtonDefaults.Small else IconButtonDefaults.Regular,
        colors = if (accent) IconButtonDefaults.iconButtonColors(HoloTeal, Color.White) else IconButtonDefaults.iconButtonColors(),
        modifier = Modifier.tooltip(text = label),
    ) {
        Icon(painter = painterResource(id = icon), contentDescription = label)
    }
}
