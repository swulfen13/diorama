package com.diorama.app.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.diorama.app.R
import com.diorama.app.scene.IslandLayout
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text

/**
 * Controls for the hologram island in the main window: smaller, bigger, turn, walk in and reset. The
 * same as the island's own gestures (drag to turn, pinch with both hands to zoom), for controller users.
 */
@Composable
fun IslandControls(modifier: Modifier = Modifier) {
    val zoom by IslandState.zoom.collectAsState()
    val walkedIn = zoom >= IslandLayout.WALK_IN_ZOOM
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.island_hint),
            style = PicoTheme.typography.bodySmall,
            color = PicoTheme.colorScheme.labelSecondary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { IslandState.zoomBy(1f / IslandLayout.ZOOM_STEP) }, enabled = zoom > IslandLayout.MIN_ZOOM) {
                Text(text = stringResource(R.string.island_smaller))
            }
            Button(onClick = { IslandState.zoomBy(IslandLayout.ZOOM_STEP) }, enabled = zoom < IslandLayout.MAX_ZOOM) {
                Text(text = stringResource(R.string.island_bigger))
            }
            Button(onClick = { IslandState.turnBy(IslandLayout.TURN_STEP) }) {
                Text(text = stringResource(R.string.island_turn))
            }
            Button(onClick = IslandState::toggleWalkIn) {
                Text(text = stringResource(if (walkedIn) R.string.island_float else R.string.island_walk_in))
            }
            Button(onClick = IslandState::reset) {
                Text(text = stringResource(R.string.island_reset))
            }
        }
    }
}
