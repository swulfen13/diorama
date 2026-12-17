package com.diorama.app.scene

import kotlin.math.floor

/** Where an object is at one point on the timeline: center [x, z] on the base, and whether it is shown. */
data class ObjectState(val x: Float, val z: Float, val visible: Boolean)

/**
 * Timeline math, independent of the 3D engine.
 *
 * Position `t` runs from 0 (first moment) to `moments.size - 1` (last moment). Between two moments
 * positions are interpolated linearly; visibility switches at the halfway point.
 */
object Timeline {

    /** Object states at each moment. Without moments, a single state = the planned layout. */
    fun resolve(plan: ScenePlan): List<Map<String, ObjectState>> {
        val offsets = plan.objects.associate { it.id to (0f to 0f) }.toMutableMap()
        val visible = plan.objects.associate { it.id to true }.toMutableMap()
        val membersOf = plan.objects.groupBy { it.group }.filterKeys { it != null }

        fun snapshot() = plan.objects.associate { obj ->
            val (dx, dz) = offsets.getValue(obj.id)
            obj.id to ObjectState(obj.position[0] + dx, obj.position[1] + dz, visible.getValue(obj.id))
        }

        if (plan.moments.isEmpty()) return listOf(snapshot())
        return plan.moments.map { moment ->
            moment.changes.forEach { (key, change) ->
                val ids = membersOf[key]?.map { it.id } ?: listOf(key)
                ids.forEach { id ->
                    change.offset?.let { offsets[id] = it[0] to it[1] }
                    change.visible?.let { visible[id] = it }
                }
            }
            snapshot()
        }
    }

    /** States at timeline position [t], clamped to the valid range. */
    fun stateAt(resolved: List<Map<String, ObjectState>>, t: Float): Map<String, ObjectState> {
        if (resolved.size == 1) return resolved[0]
        val clamped = t.coerceIn(0f, (resolved.size - 1).toFloat())
        val i = floor(clamped).toInt().coerceAtMost(resolved.size - 2)
        val f = clamped - i
        val from = resolved[i]
        val to = resolved[i + 1]
        return from.mapValues { (id, a) ->
            val b = to.getValue(id)
            ObjectState(
                x = a.x + (b.x - a.x) * f,
                z = a.z + (b.z - a.z) * f,
                visible = if (f < 0.5f) a.visible else b.visible,
            )
        }
    }

    /** Index of the moment nearest to [t]. */
    fun nearestMoment(momentCount: Int, t: Float): Int =
        if (momentCount == 0) 0 else Math.round(t).coerceIn(0, momentCount - 1)
}
