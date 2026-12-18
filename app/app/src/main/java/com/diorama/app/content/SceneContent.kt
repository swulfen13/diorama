package com.diorama.app.content

import android.content.Context
import androidx.compose.runtime.Composable
import android.util.Log
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.diorama.app.BuildConfig
import com.diorama.app.plan.BundledPlans
import com.diorama.app.plan.PlanOrigin
import com.diorama.app.plan.PlanRepository
import com.diorama.app.scene.ScenePlan
import com.diorama.app.scene.ScenePlanParser
import com.diorama.app.scene.ScenePlanResult
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Window container IDs. "Main" must match pico.spatial.windowcontainer.id in the manifest. */
object WindowIds {
    const val MAIN = "Main"
    const val SOURCES = "Sources"
    const val DIORAMA = "Diorama"
}

/** Status of the question box in the main window. */
sealed interface AskStatus {
    data object Idle : AskStatus
    data class Loading(val question: String) : AskStatus
    data class Answered(val question: String, val origin: PlanOrigin) : AskStatus
}

/**
 * The current scene plan, shared by all windows of the app process. Starts with the default bundled
 * plan; [ask] replaces it. Every change resets the timeline to the first moment and clears the selection.
 */
object PlanStore {
    private const val TAG = "PlanStore"

    private val _plan = MutableStateFlow<ScenePlanResult?>(null)
    val plan: StateFlow<ScenePlanResult?> = _plan.asStateFlow()

    private val _status = MutableStateFlow<AskStatus>(AskStatus.Idle)
    val status: StateFlow<AskStatus> = _status.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var askJob: Job? = null

    /** Current plan, loading the default bundled plan on first use. */
    fun current(context: Context): ScenePlanResult {
        _plan.value?.let { return it }
        val loaded = readAsset(context.applicationContext, BundledPlans.DEFAULT.asset)
            .let { text -> text?.let(ScenePlanParser::parse) }
            ?: ScenePlanResult.Invalid(listOf("Could not read ${BundledPlans.DEFAULT.asset}"))
        _plan.compareAndSet(null, loaded)
        return _plan.value ?: loaded
    }

    /** Answers [question] in the background (proxy or bundled fallback) and switches to the new plan. */
    fun ask(context: Context, question: String) {
        val q = question.trim()
        if (q.isEmpty()) return
        val app = context.applicationContext
        NarratorTour.stop("new question")
        askJob?.cancel()
        _status.value = AskStatus.Loading(q)
        askJob = scope.launch {
            val repository = PlanRepository(
                proxyUrl = BuildConfig.PROXY_URL,
                readAsset = { path -> readAsset(app, path) ?: throw IOException("Missing asset $path") },
                log = { Log.w(TAG, it) },
            )
            val answer = withContext(Dispatchers.IO) { repository.answer(q) }
            Log.i(TAG, "'$q' -> '${answer.plan.title}' (${answer.origin})")
            setPlan(answer.plan)
            _status.value = AskStatus.Answered(q, answer.origin)
        }
    }

    private fun setPlan(plan: ScenePlan) {
        if ((_plan.value as? ScenePlanResult.Valid)?.plan == plan) return
        SelectionState.selectedId.value = null
        TimelineState.position.value = 0f
        _plan.value = ScenePlanResult.Valid(plan)
    }

    private fun readAsset(context: Context, path: String): String? = try {
        context.assets.open(path).bufferedReader().use { it.readText() }
    } catch (e: IOException) {
        Log.e(TAG, "Could not read $path", e)
        null
    }
}

/** The current plan; recomposes when a question switches to a new plan. */
@Composable
fun rememberScenePlan(): ScenePlanResult {
    val context = LocalContext.current.applicationContext
    val initial = remember(context) { PlanStore.current(context) }
    val plan by PlanStore.plan.collectAsState()
    return plan ?: initial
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
