package com.diorama.app.content

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.diorama.app.scene.Speech
import com.diorama.app.scene.SpokenLine
import com.diorama.app.scene.ScenePlanResult
import com.diorama.app.scene.Timeline
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellableContinuation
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
import kotlinx.coroutines.suspendCancellableCoroutine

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
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) = finish(utteranceId, true)
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = finish(utteranceId, false)
            override fun onError(utteranceId: String?, errorCode: Int) = finish(utteranceId, false)
            override fun onStop(utteranceId: String?, interrupted: Boolean) = finish(utteranceId, false)
        })
        Log.i(TAG, "TextToSpeech ready (engine ${engine.defaultEngine})")
        _status.value = VoiceStatus.READY
    }

    private var lastSpoken: SpokenLine? = null

    /** Utterance id of whatever the engine was last asked to read (a figure's line or a tour narration). */
    @Volatile private var currentUtterance: String? = null

    /** Narrations waiting for the engine to finish, by utterance id. */
    private val pending = ConcurrentHashMap<String, CancellableContinuation<Boolean>>()

    private fun finish(utteranceId: String?, completed: Boolean) {
        val waiting = utteranceId?.let { pending.remove(it) } ?: return
        if (waiting.isActive) waiting.resume(completed)
    }

    /**
     * Reads a narrator text (the guided tour) and suspends until it has been spoken. Returns true when it was read
     * to the end, false right away when there is no engine or the voice is off, or false when it was interrupted
     * (voice switched off, a figure started to speak). Cancelling stops the narration.
     */
    suspend fun narrate(text: String, utteranceId: String): Boolean {
        val engine = tts
        if (engine == null || status.value != VoiceStatus.READY || !enabled.value) return false
        return suspendCancellableCoroutine { cont ->
            pending[utteranceId] = cont
            currentUtterance = utteranceId
            lastSpoken = null
            cont.invokeOnCancellation {
                pending.remove(utteranceId)
                if (currentUtterance == utteranceId) engine.stop()
            }
            if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId) != TextToSpeech.SUCCESS) {
                finish(utteranceId, false)
            }
        }
    }

    private fun say(line: SpokenLine) {
        if (line == lastSpoken) return
        lastSpoken = line
        currentUtterance = "${line.objectId}-${line.momentIndex}"
        Log.i(TAG, "Speaking ${line.objectId} @${line.momentIndex}: ${line.text}")
        tts?.speak(line.text, TextToSpeech.QUEUE_FLUSH, null, currentUtterance)
    }

    /** Stops a figure's line. A running tour narration only stops when the voice is switched off. */
    private fun stop() {
        lastSpoken = null
        val narrating = currentUtterance?.let { pending.containsKey(it) } == true
        if (!narrating || !enabled.value) tts?.stop()
    }
}
