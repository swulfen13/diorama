package com.diorama.app.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.diorama.app.R
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator

/** Main window content: title, tagline and buttons that open the Diorama and Sources windows. */
@Composable
fun HomePage() {
    val navigator = LocalSpatialNavigator.current
    val openSources = { navigator.openWindowContainer(WindowIds.SOURCES, null, null) }
    val openDiorama = { navigator.openWindowContainer(WindowIds.DIORAMA, null, null) }

    // Show the Diorama and Sources windows next to the main window when the app starts.
    LaunchedEffect(Unit) {
        openDiorama()
        openSources()
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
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
            Button(onClick = openDiorama) {
                Text(text = stringResource(R.string.show_diorama))
            }
            Button(onClick = openSources) {
                Text(text = stringResource(R.string.show_sources))
            }
        }
    }
}
