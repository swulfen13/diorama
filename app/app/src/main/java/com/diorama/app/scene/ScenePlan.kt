package com.diorama.app.scene

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.math.abs

/**
 * Scene plan, format version 1. Describes a miniature scene on a square base plate.
 *
 * Units are meters on a [BASE_SIZE] x [BASE_SIZE] base before the scene is fitted into the window.
 * Axes follow PICO: +X right, +Y up, +Z toward the viewer. `position` is [x, z] relative to the base
 * center; every object stands on the base top, raised by `elevation`.
 */
@Serializable
data class ScenePlan(
    val version: Int,
    val title: String,
    val summary: String = "",
    /** Who wrote the plan, e.g. "Hand-written example plan". Shown in the Sources window. */
    val origin: String = "",
    val ground: Ground = Ground(),
    val objects: List<SceneObject>,
    val sources: List<PlanSource> = emptyList(),
    /** Points on the timeline, in order. Empty = static scene. */
    val moments: List<Moment> = emptyList(),
    /** Optional fact check: key statements with their [FactStatus] and the sources behind them. */
    val claims: List<Claim> = emptyList(),
) {
    companion object {
        const val FORMAT_VERSION = 1
        const val BASE_SIZE = 0.30f
        const val BASE_HALF = BASE_SIZE / 2f
        const val MAX_INFO_LENGTH = 400
        const val MAX_SPEECH_LENGTH = 200
        const val MAX_SPEAKER_LENGTH = 80
        const val MAX_CLAIM_LENGTH = 200
        const val MAX_NARRATION_LENGTH = 900
    }
}

@Serializable
data class Ground(val color: String = "#5C4533")

@Serializable
data class SceneObject(
    val id: String,
    val label: String,
    /** Primitive shape. Ignored when [model] is set; defaults to `box`. */
    val shape: Shape = Shape.BOX,
    /**
     * Optional built-in model kind (see [ModelKind], e.g. "brigantine", "house", "person"). The model is
     * stretched to `size` and drawn in `color`. Takes precedence over `shape`.
     */
    val model: String? = null,
    /**
     * [x, y, z] extent in meters. For `sphere` the diameter is size[0]. For `shape: model` the largest of
     * x/z is the footprint. For a built-in [model] it is the model's box.
     */
    val size: List<Float>,
    /** [x, z] in meters relative to the base center. */
    val position: List<Float> = listOf(0f, 0f),
    /** Meters between the base top and the object's bottom. */
    val elevation: Float = 0f,
    /** Rotation around the vertical axis, degrees. */
    val rotationY: Float = 0f,
    val color: String = "#FFFFFF",
    /** Asset path under src/main/assets, required for `model`. */
    val asset: String? = null,
    /** Optional group id; moment changes addressed to the group apply to every member. */
    val group: String? = null,
    /** Optional short explanation, shown when the object is tapped. */
    val info: String? = null,
    /** Who speaks when a figure is tapped, e.g. "Oliver Deveau, first mate of the Dei Gratia". Defaults to [label]. */
    val speaker: String? = null,
    /**
     * Optional first-person lines, aligned with `moments` (entry i = what the figure says at moment i; null or ""
     * = silent then). May be shorter than `moments`; missing entries are silent. For a plan without moments,
     * entry 0 is the line. See [Speech].
     */
    val speech: List<String?> = emptyList(),
    /** Ids of the [PlanSource]s that back [info]; shown as markers like "[1]". */
    val sourceIds: List<String> = emptyList(),
) {
    /** The built-in model kind, or null for primitives and asset models. Valid after [ScenePlanParser.validate]. */
    val modelKind: ModelKind? get() = model?.let { ModelKind.fromId(it) }
}

/** One point on the timeline. `changes` is keyed by object id or group id. */
@Serializable
data class Moment(
    val date: String = "",
    val title: String,
    val text: String = "",
    val changes: Map<String, ObjectChange> = emptyMap(),
    /** Mood of the scene at this moment (an [Ambience] id: day, dusk, night, storm, fog, ash, darkness). */
    val ambience: String = Ambience.DEFAULT.id,
    /** Ids of the [PlanSource]s that back [text]. */
    val sourceIds: List<String> = emptyList(),
    /**
     * Optional narrator text for the guided tour (a few sentences up to a short documentary paragraph, at most [ScenePlan.MAX_NARRATION_LENGTH]
     * characters). Missing = the tour reads [title] and [text]. See [Tour].
     */
    val narration: String? = null,
    /** Optional object or group ids the tour highlights, one after another, while the narration plays. */
    val focus: List<String> = emptyList(),
)

/**
 * Change relative to the planned layout. Values persist into later moments until changed again.
 * `offset` is [dx, dz] in meters from the object's planned position.
 */
@Serializable
data class ObjectChange(
    val offset: List<Float>? = null,
    val visible: Boolean? = null,
)

@Serializable
enum class Shape {
    @SerialName("box") BOX,
    @SerialName("sphere") SPHERE,
    @SerialName("model") MODEL,
}

@Serializable
data class PlanSource(
    /** Optional id that objects, moments and claims use to cite this source (see [Citations]). */
    val id: String = "",
    val title: String,
    val detail: String = "",
    val url: String = "",
    /** How well established what this source supports is: a [FactStatus] id, default "established". */
    val status: String = FactStatus.DEFAULT.id,
)

/** One statement of the fact check, e.g. a popular theory or a legend, with the sources behind it. */
@Serializable
data class Claim(
    val text: String,
    /** A [FactStatus] id, default "established". */
    val status: String = FactStatus.DEFAULT.id,
    val sourceIds: List<String> = emptyList(),
)

/** RGBA color in 0..1, parsed from "#RRGGBB" or "#RRGGBBAA". */
data class Rgba(val r: Float, val g: Float, val b: Float, val a: Float) {
    /** Linear blend toward [other] by [t] (0 = this, 1 = other). */
    fun mix(other: Rgba, t: Float) = Rgba(r + (other.r - r) * t, g + (other.g - g) * t, b + (other.b - b) * t, a + (other.a - a) * t)

    fun toHex(): String {
        fun c(v: Float) = (v.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
        return "#%02X%02X%02X%02X".format(c(r), c(g), c(b), c(a))
    }

    companion object {
        fun parse(hex: String): Rgba? {
            val digits = hex.removePrefix("#")
            if (digits.length != 6 && digits.length != 8) return null
            val value = digits.toLongOrNull(16) ?: return null
            fun channel(shift: Int) = ((value shr shift) and 0xFF).toFloat() / 255f
            return if (digits.length == 6) {
                Rgba(channel(16), channel(8), channel(0), 1f)
            } else {
                Rgba(channel(24), channel(16), channel(8), channel(0))
            }
        }
    }
}

sealed interface ScenePlanResult {
    data class Valid(val plan: ScenePlan) : ScenePlanResult
    data class Invalid(val errors: List<String>) : ScenePlanResult
}

object ScenePlanParser {
    private val json = Json { ignoreUnknownKeys = true }

    /** Parses and validates a plan. Never throws; problems are returned as [ScenePlanResult.Invalid]. */
    fun parse(text: String): ScenePlanResult {
        val plan = try {
            json.decodeFromString(ScenePlan.serializer(), text)
        } catch (e: SerializationException) {
            return ScenePlanResult.Invalid(listOf("Not a valid scene plan: ${e.message}"))
        } catch (e: IllegalArgumentException) {
            return ScenePlanResult.Invalid(listOf("Not a valid scene plan: ${e.message}"))
        }
        val errors = validate(plan)
        return if (errors.isEmpty()) ScenePlanResult.Valid(plan) else ScenePlanResult.Invalid(errors)
    }

    fun validate(plan: ScenePlan): List<String> {
        val errors = mutableListOf<String>()
        if (plan.version != ScenePlan.FORMAT_VERSION) {
            errors += "Unsupported version ${plan.version}, expected ${ScenePlan.FORMAT_VERSION}"
        }
        if (plan.objects.isEmpty()) errors += "Plan has no objects"
        if (Rgba.parse(plan.ground.color) == null) errors += "ground: invalid color '${plan.ground.color}'"

        val seen = mutableSetOf<String>()
        plan.objects.forEach { obj ->
            val at = "object '${obj.id}'"
            if (obj.id.isBlank()) errors += "An object has an empty id"
            if (!seen.add(obj.id)) errors += "$at: duplicate id"
            if (obj.size.size != 3 || obj.size.any { it <= 0f || !it.isFinite() }) {
                errors += "$at: size must be three positive numbers"
            }
            if (obj.position.size != 2 || obj.position.any { !it.isFinite() }) {
                errors += "$at: position must be [x, z]"
            } else if (obj.position.any { abs(it) > ScenePlan.BASE_HALF }) {
                errors += "$at: position ${obj.position} is outside the base (±${ScenePlan.BASE_HALF} m)"
            }
            if (obj.elevation < 0f || !obj.elevation.isFinite()) errors += "$at: elevation must be >= 0"
            if (Rgba.parse(obj.color) == null) errors += "$at: invalid color '${obj.color}'"
            if (obj.model != null) {
                if (ModelKind.fromId(obj.model) == null) {
                    errors += "$at: unknown model '${obj.model}' (known: ${ModelKind.ids.joinToString()})"
                }
                if (obj.shape == Shape.MODEL) errors += "$at: use either a built-in model or shape 'model' with an asset"
            } else if (obj.shape == Shape.MODEL && obj.asset.isNullOrBlank()) {
                errors += "$at: model needs an asset"
            }
            if ((obj.info?.length ?: 0) > ScenePlan.MAX_INFO_LENGTH) {
                errors += "$at: info is longer than ${ScenePlan.MAX_INFO_LENGTH} characters"
            }
            errors += validateSpeech(plan, obj, at)
        }
        errors += validateSources(plan)
        // Moment positions are only meaningful once every object itself is valid.
        if (errors.isEmpty()) errors += validateMoments(plan)
        return errors
    }

    private fun validateSources(plan: ScenePlan): List<String> {
        val errors = mutableListOf<String>()
        val ids = mutableSetOf<String>()
        plan.sources.forEachIndexed { i, source ->
            val at = "source ${i + 1} '${source.title}'"
            if (source.id.isNotEmpty() && !ids.add(source.id)) errors += "$at: duplicate source id '${source.id}'"
            if (FactStatus.fromId(source.status) == null) errors += "$at: ${unknownStatus(source.status)}"
        }
        fun checkRefs(at: String, refs: List<String>) {
            refs.filter { it !in ids }.forEach { errors += "$at: unknown source id '$it'" }
        }
        plan.objects.forEach { checkRefs("object '${it.id}'", it.sourceIds) }
        plan.moments.forEachIndexed { i, moment -> checkRefs("moment ${i + 1} '${moment.title}'", moment.sourceIds) }
        plan.claims.forEachIndexed { i, claim ->
            val at = "claim ${i + 1}"
            if (claim.text.isBlank()) errors += "$at: empty text"
            if (claim.text.length > ScenePlan.MAX_CLAIM_LENGTH) {
                errors += "$at: text is longer than ${ScenePlan.MAX_CLAIM_LENGTH} characters"
            }
            if (FactStatus.fromId(claim.status) == null) errors += "$at: ${unknownStatus(claim.status)}"
            checkRefs(at, claim.sourceIds)
        }
        return errors
    }

    private fun unknownStatus(id: String) = "unknown status '$id' (known: ${FactStatus.ids.joinToString()})"

    private fun validateSpeech(plan: ScenePlan, obj: SceneObject, at: String): List<String> {
        val errors = mutableListOf<String>()
        val maxLines = maxOf(1, plan.moments.size)
        if (obj.speech.size > maxLines) {
            errors += "$at: speech has ${obj.speech.size} lines but the plan has only $maxLines moment(s)"
        }
        obj.speech.forEachIndexed { i, line ->
            if ((line?.length ?: 0) > ScenePlan.MAX_SPEECH_LENGTH) {
                errors += "$at: speech line ${i + 1} is longer than ${ScenePlan.MAX_SPEECH_LENGTH} characters"
            }
        }
        if ((obj.speaker?.length ?: 0) > ScenePlan.MAX_SPEAKER_LENGTH) {
            errors += "$at: speaker is longer than ${ScenePlan.MAX_SPEAKER_LENGTH} characters"
        }
        return errors
    }

    private fun validateMoments(plan: ScenePlan): List<String> {
        val errors = mutableListOf<String>()
        val targets = plan.objects.map { it.id }.toSet() + plan.objects.mapNotNull { it.group }.toSet()
        plan.moments.forEachIndexed { i, moment ->
            val at = "moment ${i + 1} '${moment.title}'"
            if (Ambience.fromId(moment.ambience) == null) {
                errors += "$at: unknown ambience '${moment.ambience}' (known: ${Ambience.ids.joinToString()})"
            }
            if ((moment.narration?.length ?: 0) > ScenePlan.MAX_NARRATION_LENGTH) {
                errors += "$at: narration is longer than ${ScenePlan.MAX_NARRATION_LENGTH} characters"
            }
            moment.focus.filter { it !in targets }.forEach { errors += "$at: focus names unknown object or group '$it'" }
            moment.changes.forEach { (key, change) ->
                if (key !in targets) errors += "$at: unknown object or group '$key'"
                val offset = change.offset
                if (offset != null && (offset.size != 2 || offset.any { !it.isFinite() })) {
                    errors += "$at: offset for '$key' must be [dx, dz]"
                }
            }
        }
        if (errors.isNotEmpty()) return errors

        // Every object must stay on the base at every moment.
        Timeline.resolve(plan).forEachIndexed { i, states ->
            plan.objects.forEach { obj ->
                val state = states.getValue(obj.id)
                if (abs(state.x) > ScenePlan.BASE_HALF || abs(state.z) > ScenePlan.BASE_HALF) {
                    errors += "moment ${i + 1}: object '${obj.id}' moves off the base to [${state.x}, ${state.z}]"
                }
            }
        }
        return errors
    }
}
