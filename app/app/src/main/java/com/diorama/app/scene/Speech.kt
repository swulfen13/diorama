package com.diorama.app.scene

/** A first-person line a figure says at one moment. [speaker] is the figure's speaker name (or its label). */
data class SpokenLine(val objectId: String, val speaker: String, val text: String, val momentIndex: Int)

/**
 * Which line a tapped figure says, independent of the 3D engine and of text-to-speech.
 *
 * Lines are aligned with the plan's moments; the figure answers for the moment nearest to the timeline
 * position. A figure that is hidden at that moment (e.g. a crew that has vanished) says nothing.
 */
object Speech {

    /** True if [obj] has at least one non-blank line. */
    fun speaks(obj: SceneObject): Boolean = obj.speech.any { !it.isNullOrBlank() }

    /**
     * Line of object [objectId] at timeline position [t], or null when the object does not exist, is silent at
     * the nearest moment, or is hidden then. [resolved] comes from [Timeline.resolve] for the same plan.
     */
    fun lineAt(plan: ScenePlan, resolved: List<Map<String, ObjectState>>, objectId: String?, t: Float): SpokenLine? {
        val obj = plan.objects.firstOrNull { it.id == objectId } ?: return null
        val index = Timeline.nearestMoment(plan.moments.size, t)
        val text = obj.speech.getOrNull(index)?.trim()
        if (text.isNullOrEmpty()) return null
        val visible = resolved.getOrNull(index)?.get(obj.id)?.visible ?: true
        if (!visible) return null
        val speaker = obj.speaker?.takeIf { it.isNotBlank() } ?: obj.label
        return SpokenLine(obj.id, speaker, text, index)
    }
}
