package com.diorama.app.content

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import com.diorama.app.scene.Subtitles
import com.diorama.app.scene.Tour
import kotlinx.coroutines.delay

/**
 * The part of a narration being spoken right now: the whole [text] when it is short, otherwise the subtitle
 * chunk (see [Subtitles]) that follows the voice's progress, or the reading time when the voice is off.
 */
@Composable
fun rememberSpokenPart(text: String): String {
    val chunks = remember(text) { Subtitles.chunks(text) }
    val index by produceState(0, text) {
        if (chunks.size <= 1) return@produceState
        val start = SystemClock.elapsedRealtime()
        val reading = Tour.readingTimeMs(text).toFloat()
        while (true) {
            val progress = FigureVoice.narrationProgress() ?: ((SystemClock.elapsedRealtime() - start) / reading)
            value = Subtitles.indexAt(chunks, progress)
            delay(200)
        }
    }
    return chunks.getOrNull(index) ?: text
}
