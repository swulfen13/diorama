package com.diorama.app.content

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import android.util.Log
import com.diorama.app.R
import com.diorama.app.scene.ScenePlanResult
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.pico.spatial.ui.platform.containers.OpenStageResult
import com.pico.spatial.ui.platform.containers.StageStyle

/**
 * Main window content: title, the hologram toggle and the other windows, the island controls, the
 * question box, the timeline and the info card.
 */
@Composable
fun HomePage() {
    val navigator = LocalSpatialNavigator.current
    val context = LocalContext.current
    val openSources = { navigator.openWindowContainer(WindowIds.SOURCES, null, null) }
    val openDiorama = { navigator.openWindowContainer(WindowIds.DIORAMA, null, null) }
    val islandShown by IslandState.shown.collectAsState()

    // At start: the Sources window next to this one, and the diorama as a hologram island in the room.
    LaunchedEffect(Unit) {
        openSources()
        IslandState.wanted.value = true
    }

    // Opens or closes the island Stage to match IslandState.wanted. The volumetric window is the fallback
    // when the Stage cannot open, and comes back when the user leaves the island.
    LaunchedEffect(Unit) {
        IslandState.wanted.collect { wanted ->
            if (wanted) {
                // Scanned walls keep the island out of them (see RoomWalls); asked once, the island opens either way.
                if (!RoomWalls.granted(context)) (context as? Activity)?.let {
                    ActivityCompat.requestPermissions(it, arrayOf(RoomWalls.PERMISSION), 1)
                }
                when (val result = navigator.openStage(ISLAND_STAGE, style = StageStyle.Mixed)) {
                    OpenStageResult.Allowed -> navigator.closeWindowContainer(WindowIds.DIORAMA)
                    else -> {
                        Log.w("Island", "Island stage did not open: $result")
                        IslandState.wanted.value = false
                        openDiorama()
                    }
                }
            } else if (IslandState.shown.value) {
                if (IslandState.mainHidden.value) {
                    navigator.restoreWindowContainer(WindowIds.MAIN)
                    IslandState.mainHidden.value = false
                }
                navigator.closeStage()
                openDiorama()
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = PicoTheme.typography.titleLarge,
            color = PicoTheme.colorScheme.labelPrimary,
        )
        Text(
            text = stringResource(R.string.tagline),
            style = PicoTheme.typography.bodyLarge,
            color = PicoTheme.colorScheme.labelSecondary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { IslandState.wanted.value = !islandShown }) {
                Text(text = stringResource(if (islandShown) R.string.leave_island else R.string.enter_island))
            }
            if (!islandShown) {
                Button(onClick = openDiorama) {
                    Text(text = stringResource(R.string.show_diorama))
                }
            }
            Button(onClick = openSources) {
                Text(text = stringResource(R.string.show_sources))
            }
        }
        if (islandShown) IslandControls(Modifier.fillMaxWidth())
        QuestionPanel(Modifier.fillMaxWidth())
        (rememberScenePlan() as? ScenePlanResult.Valid)?.let { valid ->
            TimelinePanel(valid.plan, Modifier.fillMaxWidth().padding(top = 8.dp))
            InfoCard(valid.plan, Modifier.fillMaxWidth())
        }
    }
}
