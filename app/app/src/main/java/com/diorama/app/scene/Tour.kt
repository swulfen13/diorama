package com.diorama.app.scene

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow

/**
 * One stop of the narrator tour: the moment to show, what the narrator says, and the highlight steps.
 * Each entry of [focus] is one step: the visible objects of one focus id (an object, or every member of
 * a group), highlighted together.
 */
data class TourStop(val momentIndex: Int, val narration: String, val focus: List<Set<String>>)

/**
 * Narrator tour schedule, independent of the 3D engine, coroutines and text-to-speech.
 *
 * For every moment the tour (1) eases the timeline from where it is to the moment ([moveMs], [positionAt]),
 * (2) reads the narration while the focus objects light up one after another ([highlightAt]) and
 * (3) pauses briefly. Without a speech engine the narration lasts [readingTimeMs].
 */
object Tour {
    /** Duration of the ease from one moment to the next. */
    const val MOVE_MS = 3000L

    /** Timeline frames while moving (about 30 fps). */
    const val FRAME_MS = 33L

    /** Reading-time estimate per character when no speech engine reads the narration aloud. */
    const val MS_PER_CHAR = 60L

    /** Shortest narration, so a short text still stays on screen long enough to read. */
    const val MIN_NARRATION_MS = 4000L

    /** How long each focus step stays lit. */
    const val HIGHLIGHT_MS = 2500L

    /** Pause after each stop before moving on. */
    const val PAUSE_MS = 600L

    /** Stops for every moment of [plan], in order. Empty for a plan without moments. */
    fun stops(plan: ScenePlan): List<TourStop> {
        if (plan.moments.isEmpty()) return emptyList()
        val resolved = Timeline.resolve(plan)
        val membersOf = plan.objects.groupBy { it.group }.filterKeys { it != null }
        return plan.moments.mapIndexed { i, moment ->
            val states = resolved[i]
            val focus = moment.focus.distinct().map { key ->
                val ids = membersOf[key]?.map { it.id } ?: listOf(key)
                ids.filter { states[it]?.visible == true }.toSet()
            }.filter { it.isNotEmpty() }
            TourStop(i, narrationOf(moment), focus)
        }
    }

    /** The moment's narration, or "title. text" when it has none. */
    fun narrationOf(moment: Moment): String {
        moment.narration?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        val title = moment.title.trim()
        val text = moment.text.trim()
        return when {
            text.isEmpty() -> title
            title.isEmpty() -> text
            title.last() in ".!?" -> "$title $text"
            else -> "$title. $text"
        }
    }

    /** Estimated time to read [text] aloud or on screen. */
    fun readingTimeMs(text: String): Long = max(MIN_NARRATION_MS, text.length * MS_PER_CHAR)

    /** Shortest time a stop stays: until the narration is read and every focus step has been lit once. */
    fun dwellMs(stop: TourStop): Long = max(readingTimeMs(stop.narration), stop.focus.size * HIGHLIGHT_MS)

    /** Duration of the move from timeline position [from] to [to]: none when already there. */
    fun moveMs(from: Float, to: Float): Long = if (abs(to - from) < 0.01f) 0L else MOVE_MS

    /** Cubic ease-in-out for [x] in 0..1. */
    fun ease(x: Float): Float {
        val c = x.coerceIn(0f, 1f)
        return if (c < 0.5f) 4f * c * c * c else 1f - (-2f * c + 2f).pow(3) / 2f
    }

    /** Timeline position [elapsedMs] into an eased move from [from] to [to] that lasts [durationMs]. */
    fun positionAt(from: Float, to: Float, elapsedMs: Long, durationMs: Long): Float {
        if (durationMs <= 0L || elapsedMs >= durationMs) return to
        return from + (to - from) * ease(elapsedMs.toFloat() / durationMs)
    }

    /** Objects lit [elapsedMs] after the narration started: the focus steps in turn, then from the start again. */
    fun highlightAt(stop: TourStop, elapsedMs: Long): Set<String> {
        if (stop.focus.isEmpty()) return emptySet()
        val step = (max(0L, elapsedMs) / HIGHLIGHT_MS).toInt() % stop.focus.size
        return stop.focus[step]
    }

    /** Estimated length of the whole tour when it starts at timeline position [start], using reading times. */
    fun estimatedTotalMs(stops: List<TourStop>, start: Float = 0f): Long {
        var from = start
        return stops.sumOf { stop ->
            val to = stop.momentIndex.toFloat()
            val ms = moveMs(from, to) + dwellMs(stop) + PAUSE_MS
            from = to
            ms
        }
    }
}
