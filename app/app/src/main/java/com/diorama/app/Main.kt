package com.diorama.app

import androidx.compose.ui.unit.dp
import com.diorama.app.content.DioramaPage
import com.diorama.app.content.HomePage
import com.diorama.app.content.SourcesPage
import com.diorama.app.content.WindowIds
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.Form
import com.pico.spatial.ui.foundation.dsl.Placement
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.WindowContainer
import com.pico.spatial.ui.foundation.dsl.WindowContainerSize

fun mainApp(scope: SpatialAppScope) =
    with(scope) {
        // Main window (id "Main", configured in AndroidManifest.xml).
        DefaultWindowContainer {
            PicoTheme {
                HomePage()
            }
        }

        // Sources window, opened to the right of the main window.
        WindowContainer(
            id = WindowIds.SOURCES,
            defaultSize = WindowContainerSize(width = 480.dp, height = 640.dp, depth = 0.dp),
            placement = {
                val main = containers.firstOrNull { it.id == WindowIds.MAIN }
                if (main != null) Placement.right(main, offset = 24.dp) else Placement.none()
            },
        ) {
            PicoTheme {
                SourcesPage()
            }
        }

        // Diorama window: volumetric 3D scene, opened to the left of the main window.
        WindowContainer(
            id = WindowIds.DIORAMA,
            form = Form.Volumetric,
            defaultSize = WindowContainerSize(width = 640.dp, height = 480.dp, depth = 640.dp),
            placement = {
                val main = containers.firstOrNull { it.id == WindowIds.MAIN }
                if (main != null) Placement.left(main, offset = 24.dp) else Placement.none()
            },
        ) {
            PicoTheme {
                DioramaPage()
            }
        }
    }
