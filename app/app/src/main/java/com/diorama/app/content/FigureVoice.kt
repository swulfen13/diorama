package com.diorama.app.content

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.diorama.app.scene.Speech
import com.diorama.app.scene.SpokenLine
import com.diorama.app.scene.ScenePlanResult
import com.diorama.app.scene.Timeline
import com.diorama.app.scene.VoiceKey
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
 * Figures speak: the line of the selected figure at the nearest moment ([line]) and the voice that reads it.
 * Texts of the bundled plans have pre-recorded clips (assets/voice, one expressive voice per speaker, made
 * offline by tools/voice/generate_voices.py); any other text is read by the local Android [TextToSpeech].
 * No network, no key. With neither a clip nor a TTS engine (common on the emulator) the line is only text.
 *
 * Speaking starts when a speaking figure is tapped or the timeline snaps to another moment while it is
 * selected; it stops when the selection is cleared, another (silent) object is tapped, or the plan changes.
 */
object FigureVoice {
    private const val TAG = "FigureVoice"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private lateinit var app: Context
    /** Names of the bundled clips (`<key>.mp3`). */
    private var clips: Set<String> = emptySet()
    private var player: MediaPlayer? = null
    private var playerUtterance: String? = null

    private val _status = MutableStateFlow(VoiceStatus.STARTING)
    val status: StateFlow<VoiceStatus> = _status.asStateFlow()

    /** User toggle in the main window. Off = text only. */
    val enabled = MutableStateFlow(true)

    /** Loudness of the voices, 0..1 (the console's volume slider); applies at once to a clip that is playing. */
    val volume = MutableStateFlow(1f)

    /** Current line of the selected figure, or null. Shared by the speech bubble and the info card. */
    lateinit var line: StateFlow<SpokenLine?>
        private set

    /** Call once from Application.onCreate. */
    fun start(context: Context) {
        if (::line.isInitialized) return
        app = context.applicationContext
        clips = app.assets.list("voice")?.toSet().orEmpty()
        Log.i(TAG, "${clips.size} recorded voice clips")
        if (clips.isNotEmpty()) _status.value = VoiceStatus.READY
        val plans = PlanStore.plan.map { (it ?: PlanStore.current(app)) as? ScenePlanResult.Valid }
            .distinctUntilChanged()
            .map { valid -> valid?.let { it.plan to Timeline.resolve(it.plan) } }
        // Only the nearest moment matters, so dragging the slider between two moments does not restart the voice.
        val moments = TimelineState.position
        line = combine(plans, SelectionState.selectedId, moments) { planAndResolved, id, t ->
            planAndResolved?.let { (plan, resolved) -> Speech.lineAt(plan, resolved, id, t) }
        }.distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, null)

        tts = TextToSpeech(app) { result -> onInit(result) }

        scope.launch { volume.collect { v -> player?.setVolume(v, v) } }

        scope.launch {
            combine(line, enabled, status) { l, on, s -> Triple(l, on, s) }.collect { (l, on, s) ->
                if (l == null || !on || s != VoiceStatus.READY) stop() else say(l)
            }
        }
    }

    private fun onInit(result: Int) {
        val engine = tts
        if (result != TextToSpeech.SUCCESS || engine == null) {
            Log.w(TAG, "TextToSpeech init failed ($result) – no engine? Only recorded clips are spoken.")
            if (clips.isEmpty()) _status.value = VoiceStatus.UNAVAILABLE
            return
        }
        val language = engine.setLanguage(Locale.US)
        if (language == TextToSpeech.LANG_MISSING_DATA || language == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w(TAG, "TextToSpeech ready but English is not available ($language). Only recorded clips are spoken.")
            if (clips.isEmpty()) _status.value = VoiceStatus.UNAVAILABLE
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
        ttsReady = true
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
        if (!enabled.value) return false
        val hasClip = hasClip(text)
        val engine = tts
        if (!hasClip && (engine == null || !ttsReady)) return false
        narrationId = utteranceId
        narrationStartMs = SystemClock.elapsedRealtime()
        narrationEstimateMs = (text.length * TTS_MS_PER_CHAR).coerceAtLeast(1L)
        return suspendCancellableCoroutine { cont ->
            pending[utteranceId] = cont
            currentUtterance = utteranceId
            lastSpoken = null
            cont.invokeOnCancellation {
                pending.remove(utteranceId)
                if (currentUtterance == utteranceId) silence()
            }
            val started = if (hasClip) playClip(text, utteranceId)
            else engine?.speak(text, TextToSpeech.QUEUE_FLUSH, ttsParams(), utteranceId) == TextToSpeech.SUCCESS
            if (!started) finish(utteranceId, false)
        }
    }

    private var narrationId: String? = null
    private var narrationStartMs = 0L
    private var narrationEstimateMs = 1L

    /** Rough speaking time per character of the TTS engine, for subtitles when there is no recorded clip. */
    private const val TTS_MS_PER_CHAR = 65L

    /**
     * How far (0..1) the narration being read has got: the recorded clip's position, or an estimate for the
     * TTS engine. Null while no narration is being read. For subtitles that follow the voice.
     */
    fun narrationProgress(): Float? {
        val id = narrationId ?: return null
        if (currentUtterance != id || !pending.containsKey(id)) return null
        player?.takeIf { playerUtterance == id }?.let { p ->
            runCatching { p.currentPosition.toFloat() / p.duration.coerceAtLeast(1) }.getOrNull()?.let { return it.coerceIn(0f, 1f) }
        }
        return ((SystemClock.elapsedRealtime() - narrationStartMs).toFloat() / narrationEstimateMs).coerceIn(0f, 1f)
    }

    private fun ttsParams() = android.os.Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.value) }

    private fun hasClip(text: String) = "${VoiceKey.of(text)}.mp3" in clips

    /** Plays the recorded clip of [text]; [finish] is called with [utteranceId] when it ends. */
    private fun playClip(text: String, utteranceId: String): Boolean {
        silence()
        return try {
            val mp = MediaPlayer()
            app.assets.openFd(VoiceKey.assetPath(text)).use { fd -> mp.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length) }
            mp.setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
            )
            mp.setOnCompletionListener { done ->
                if (player === done) { done.release(); player = null; playerUtterance = null }
                finish(utteranceId, true)
            }
            mp.setOnErrorListener { failed, what, extra ->
                Log.w(TAG, "Clip $utteranceId failed ($what/$extra)")
                if (player === failed) { failed.release(); player = null; playerUtterance = null }
                finish(utteranceId, false)
                true
            }
            mp.prepare()
            mp.setVolume(volume.value, volume.value)
            mp.start()
            player = mp
            playerUtterance = utteranceId
            Log.i(TAG, "Playing clip ${VoiceKey.of(text)} for $utteranceId (${mp.duration} ms)")
            true
        } catch (e: Exception) {
            Log.w(TAG, "Could not play clip for $utteranceId", e)
            false
        }
    }

    /** Stops whatever is being spoken: a recorded clip or the TTS engine. */
    private fun silence() {
        val interrupted = playerUtterance
        player?.let { it.stop(); it.release() }
        player = null
        playerUtterance = null
        // A stopped MediaPlayer reports nothing, so a narration waiting for its clip is released here.
        finish(interrupted, false)
        tts?.stop()
    }

    private fun say(line: SpokenLine) {
        if (line == lastSpoken) return
        lastSpoken = line
        currentUtterance = "${line.objectId}-${line.momentIndex}"
        Log.i(TAG, "Speaking ${line.objectId} @${line.momentIndex}: ${line.text}")
        val id = currentUtterance ?: return
        if (hasClip(line.text)) playClip(line.text, id)
        else if (ttsReady) tts?.speak(line.text, TextToSpeech.QUEUE_FLUSH, ttsParams(), id)
    }

    /** Stops a figure's line. A running tour narration only stops when the voice is switched off. */
    private fun stop() {
        lastSpoken = null
        val narrating = currentUtterance?.let { pending.containsKey(it) } == true
        if (!narrating || !enabled.value) silence()
    }
}
