package com.diorama.app.content

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.diorama.app.scene.ScenePlanParser
import com.diorama.app.scene.ScenePlanResult
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow

/** Window container IDs. "Main" must match pico.spatial.windowcontainer.id in the manifest. */
object WindowIds {
    const val MAIN = "Main"
    const val SOURCES = "Sources"
    const val DIORAMA = "Diorama"
}

/** Provides the current scene plan. For now: the bundled example plan. */
object ScenePlans {
    const val CURRENT_ASSET = "scenes/mary_celeste.json"

    @Volatile private var cached: ScenePlanResult? = null

    fun current(context: Context): ScenePlanResult =
        cached ?: load(context, CURRENT_ASSET).also { cached = it }

    private fun load(context: Context, assetPath: String): ScenePlanResult = try {
        val text = context.assets.open(assetPath).bufferedReader().use { it.readText() }
        ScenePlanParser.parse(text)
    } catch (e: IOException) {
        ScenePlanResult.Invalid(listOf("Could not read $assetPath: ${e.message}"))
    }
}

/** The current plan, shared by all windows of the app process. */
@Composable
fun rememberScenePlan(): ScenePlanResult {
    val context = LocalContext.current.applicationContext
    return remember(context) { ScenePlans.current(context) }
}

/**
 * Current timeline position, shared by the main window (slider) and the Diorama window (scene).
 * 0 = first moment, moments.size - 1 = last moment; fractional values lie between two moments.
 */
object TimelineState {
    val position = MutableStateFlow(0f)
}

/** Id of the object tapped in the Diorama window, or null. Shown as an info card in the main window. */
object SelectionState {
    val selectedId = MutableStateFlow<String?>(null)

    /** Tapping the selected object again deselects it. */
    fun toggle(id: String) {
        selectedId.value = if (selectedId.value == id) null else id
    }
}
