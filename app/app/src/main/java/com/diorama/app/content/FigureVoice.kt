package com.diorama.app.content

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import com.diorama.app.scene.Speech
import com.diorama.app.scene.SpokenLine
import com.diorama.app.scene.ScenePlanResult
import com.diorama.app.scene.Timeline
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** State of the local text-to-speech engine. */
enum class VoiceStatus { STARTING, READY, UNAVAILABLE }

/**
 * Figures speak: the line of the selected figure at the nearest moment ([line]) and the local Android
 * [TextToSpeech] voice that reads it aloud. No network, no key. Without a TTS engine (common on the
 * emulator) the line is only shown as text.
 *
 * Speaking starts when a speaking figure is tapped or the timeline snaps to another moment while it is
 * selected; it stops when the selection is cleared, another (silent) object is tapped, or the plan changes.
 */
object FigureVoice {
    private const val TAG = "FigureVoice"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tts: TextToSpeech? = null

    private val _status = MutableStateFlow(VoiceStatus.STARTING)
    val status: StateFlow<VoiceStatus> = _status.asStateFlow()

    /** User toggle in the main window. Off = text only. */
    val enabled = MutableStateFlow(true)

    /** Current line of the selected figure, or null. Shared by the speech bubble and the info card. */
    lateinit var line: StateFlow<SpokenLine?>
        private set

    /** Call once from Application.onCreate. */
    fun start(context: Context) {
        if (::line.isInitialized) return
        val app = context.applicationContext
        val plans = PlanStore.plan.map { (it ?: PlanStore.current(app)) as? ScenePlanResult.Valid }
            .distinctUntilChanged()
            .map { valid -> valid?.let { it.plan to Timeline.resolve(it.plan) } }
        // Only the nearest moment matters, so dragging the slider between two moments does not restart the voice.
        val moments = TimelineState.position
        line = combine(plans, SelectionState.selectedId, moments) { planAndResolved, id, t ->
            planAndResolved?.let { (plan, resolved) -> Speech.lineAt(plan, resolved, id, t) }
        }.distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, null)

        tts = TextToSpeech(app) { result -> onInit(result) }

        scope.launch {
            combine(line, enabled, status) { l, on, s -> Triple(l, on, s) }.collect { (l, on, s) ->
                if (l == null || !on || s != VoiceStatus.READY) stop() else say(l)
            }
        }
    }

    private fun onInit(result: Int) {
        val engine = tts
        if (result != TextToSpeech.SUCCESS || engine == null) {
            Log.w(TAG, "TextToSpeech init failed ($result) – no engine? Lines are shown as text only.")
            _status.value = VoiceStatus.UNAVAILABLE
            return
        }
        val language = engine.setLanguage(Locale.US)
        if (language == TextToSpeech.LANG_MISSING_DATA || language == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w(TAG, "TextToSpeech ready but English is not available ($language). Lines are shown as text only.")
            _status.value = VoiceStatus.UNAVAILABLE
            return
        }
        Log.i(TAG, "TextToSpeech ready (engine ${engine.defaultEngine})")
        _status.value = VoiceStatus.READY
    }

    private var lastSpoken: SpokenLine? = null

    private fun say(line: SpokenLine) {
        if (line == lastSpoken) return
        lastSpoken = line
        Log.i(TAG, "Speaking ${line.objectId} @${line.momentIndex}: ${line.text}")
        tts?.speak(line.text, TextToSpeech.QUEUE_FLUSH, null, "${line.objectId}-${line.momentIndex}")
    }

    private fun stop() {
        lastSpoken = null
        tts?.stop()
    }
}
