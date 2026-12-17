package com.diorama.app.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import com.pico.spatial.ui.foundation.content.SpatialModelView
import com.pico.spatial.ui.foundation.content.Source
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator

/** Main window content: title, tagline, one 3D model and a button for the Sources window. */
@Composable
fun HomePage() {
    val navigator = LocalSpatialNavigator.current
    val openSources = { navigator.openWindowContainer(WindowIds.SOURCES, null, null) }

    // Show the Sources window next to the main window when the app starts.
    LaunchedEffect(Unit) { openSources() }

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
        SpatialModelView(
            source = Source.assets(SceneContent.model.assetPath),
            modifier = Modifier.size(240.dp),
        )
        Button(onClick = openSources) {
            Text(text = stringResource(R.string.show_sources))
        }
    }
}
