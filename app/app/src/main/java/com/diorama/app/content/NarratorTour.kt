package com.diorama.app.content

import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.diorama.app.scene.ScenePlan
import com.diorama.app.scene.ScenePlanResult
import com.diorama.app.scene.Tour
import com.diorama.app.scene.TourStop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** What the narrator tour is doing right now. */
data class TourStatus(
    val playing: Boolean = false,
    /** Index of the moment the tour is at (or moving to), -1 when idle. */
    val momentIndex: Int = -1,
    /** Narration shown as a subtitle while it is read, null between stops. */
    val narration: String? = null,
    /** Objects the tour lights up in the Diorama window. */
    val highlightIds: Set<String> = emptySet(),
)

/**
 * Guided tour: one button plays through every moment of the plan without input. Per moment it eases the
 * timeline there, reads the narration with the local [FigureVoice] engine (or waits a reading-time estimate
 * when there is none or the voice is off) while the focus objects light up in turn, then moves on.
 *
 * Stops on its own at the last moment, or early when the user moves the timeline (slider or dial), taps an
 * object, asks a new question, presses Stop or the plan changes. Schedule and timings live in [Tour].
 */
object NarratorTour {
    private const val TAG = "NarratorTour"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null

    /** The last timeline position the tour wrote; any other value means the user moved the timeline. */
    @Volatile private var written = Float.NaN

    private val _status = MutableStateFlow(TourStatus())
    val status: StateFlow<TourStatus> = _status.asStateFlow()

    /** Starts (or restarts) the tour through [plan]. Plans with fewer than two moments have no tour. */
    fun start(plan: ScenePlan) {
        stop("restart")
        val stops = Tour.stops(plan)
        if (stops.size < 2) return
        SelectionState.selectedId.value = null
        written = TimelineState.position.value
        val startedAt = SystemClock.elapsedRealtime()
        Log.i(TAG, "Tour started: '${plan.title}', ${stops.size} stops, estimated ${Tour.estimatedTotalMs(stops, written)} ms")
        _status.value = TourStatus(playing = true)
        job = scope.launch {
            val watcher = launch { watch(plan) }
            var from = written
            stops.forEachIndexed { i, stop ->
                _status.value = TourStatus(playing = true, momentIndex = stop.momentIndex)
                moveTimeline(from, stop.momentIndex.toFloat())
                from = stop.momentIndex.toFloat()
                Log.i(TAG, "Stop ${i + 1}/${stops.size}: moment ${stop.momentIndex + 1} at +${SystemClock.elapsedRealtime() - startedAt} ms")
                present(stop)
                _status.update { it.copy(narration = null, highlightIds = emptySet()) }
                delay(Tour.PAUSE_MS)
            }
            Log.i(TAG, "Tour finished after ${SystemClock.elapsedRealtime() - startedAt} ms at moment ${stops.last().momentIndex + 1}")
            _status.value = TourStatus()
            job = null
            watcher.cancel()
        }
    }

    /** Starts the tour through the current plan, if it is valid. */
    fun startCurrent(context: Context) {
        (PlanStore.current(context) as? ScenePlanResult.Valid)?.plan?.let(::start)
    }

    /** Stops a running tour; the timeline stays where it is. */
    fun stop(reason: String = "stop") {
        val running = job ?: return
        job = null
        running.cancel()
        _status.value = TourStatus()
        Log.i(TAG, "Tour stopped ($reason)")
    }

    /** Eases the timeline from [from] to [to] at about 30 fps. */
    private suspend fun moveTimeline(from: Float, to: Float) {
        val duration = Tour.moveMs(from, to)
        val start = SystemClock.uptimeMillis()
        while (true) {
            val elapsed = SystemClock.uptimeMillis() - start
            setTimeline(Tour.positionAt(from, to, elapsed, duration))
            if (elapsed >= duration) break
            delay(Tour.FRAME_MS)
        }
    }

    private fun setTimeline(t: Float) {
        written = t
        TimelineState.position.value = t
    }

    /** Shows the subtitle, reads the narration and lights the focus objects in turn until both are done. */
    private suspend fun present(stop: TourStop) = coroutineScope {
        _status.update { it.copy(narration = stop.narration) }
        val start = SystemClock.uptimeMillis()
        val highlighter = launch {
            while (true) {
                val ids = Tour.highlightAt(stop, SystemClock.uptimeMillis() - start)
                _status.update { it.copy(highlightIds = ids) }
                delay(Tour.HIGHLIGHT_MS / 5)
            }
        }
        val reading = Tour.readingTimeMs(stop.narration)
        val spoken = withTimeoutOrNull(reading * 3 + 5_000L) {
            FigureVoice.narrate(stop.narration, "tour-${stop.momentIndex}")
        } == true
        // No engine, voice off or interrupted: keep the subtitle up for the reading-time estimate.
        val minimum = if (spoken) stop.focus.size * Tour.HIGHLIGHT_MS else Tour.dwellMs(stop)
        val left = minimum - (SystemClock.uptimeMillis() - start)
        if (left > 0) delay(left)
        highlighter.cancel()
    }

    /** Stops the tour when the user takes over: timeline moved, object tapped, or a different plan. */
    private suspend fun watch(plan: ScenePlan) = coroutineScope {
        launch {
            TimelineState.position.first { it != written }
            stop("timeline moved by the user")
        }
        launch {
            SelectionState.selectedId.first { it != null }
            stop("object tapped")
        }
        launch {
            PlanStore.plan.first { it != null && (it as? ScenePlanResult.Valid)?.plan != plan }
            stop("plan changed")
        }
    }
}
