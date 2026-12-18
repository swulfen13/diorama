package com.diorama.app.content

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.diorama.app.scene.IslandLayout
import com.pico.spatial.sense.base.AnchorUpdate
import com.pico.spatial.sense.base.TrackingState
import com.pico.spatial.sense.plane.PlaneAnchor
import com.pico.spatial.sense.plane.PlaneOrientation
import com.pico.spatial.sense.plane.PlaneTrackingManager
import com.pico.spatial.sense.base.SemanticLabelType
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.hypot

/**
 * Keeps the hologram island out of the room's walls. While the island is open it reads the walls the headset
 * has scanned (vertical planes from [PlaneTrackingManager], which needs the `SPATIAL_DATA` permission) and moves
 * the island to [IslandLayout.clearSpot] whenever a wall is where the island floats.
 */
object RoomWalls {
    const val PERMISSION = "com.picovr.permission.SPATIAL_DATA"

    private const val TAG = "RoomWalls"

    /** Shortest wall piece (meters) that counts; smaller vertical planes are left out. */
    private const val MIN_WALL_LENGTH = 0.15f

    /** Extra walls for testing on the emulator, which has no room (set by the debug broadcast). */
    val testWalls = MutableStateFlow<List<IslandLayout.Wall>>(emptyList())

    fun granted(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, PERMISSION) == PackageManager.PERMISSION_GRANTED

    /** Runs while the island is open: follows the scanned walls and the test walls and moves the island out of them. */
    suspend fun watch(context: Context): Unit = coroutineScope {
        val scanned = mutableMapOf<UUID, IslandLayout.Wall>()
        fun react() {
            val walls = scanned.values + testWalls.value
            val current = IslandState.spot.value
            if (IslandLayout.isClear(current, walls)) return
            val spot = IslandLayout.clearSpot(walls)
            Log.i(TAG, "${walls.size} walls; island moves from $current to $spot")
            IslandState.spot.value = spot
        }
        launch { testWalls.collect { react() } }
        while (!granted(context)) delay(1000)
        try {
            launch {
                PlaneTrackingManager.anchorUpdates().collect { update ->
                    val id = update.anchor.anchorUUID
                    when (update.event) {
                        AnchorUpdate.Event.ADDED, AnchorUpdate.Event.UPDATED ->
                            wallOf(update.anchor)?.let { scanned[id] = it } ?: scanned.remove(id)
                        AnchorUpdate.Event.REMOVED -> scanned.remove(id)
                        else -> return@collect
                    }
                    react()
                }
            }
            PlaneTrackingManager.start()
            if (PlaneTrackingManager.state == TrackingState.RUNNING) {
                PlaneTrackingManager.loadAllAnchors().forEach { a -> wallOf(a)?.let { scanned[a.anchorUUID] = it } }
                Log.i(TAG, "${scanned.size} walls scanned")
                react()
            } else {
                Log.w(TAG, "Plane tracking is ${PlaneTrackingManager.state}")
            }
            kotlinx.coroutines.awaitCancellation()
        } finally {
            PlaneTrackingManager.stop()
        }
    }

    /**
     * A vertical plane seen from above: its outline turned into Stage space and flattened onto the floor,
     * reduced to the line between its two farthest points. Null for floors, tables, people and tiny pieces.
     */
    private fun wallOf(anchor: PlaneAnchor): IslandLayout.Wall? {
        if (anchor.planeOrientation != PlaneOrientation.VERTICAL) return null
        if (anchor.semantics == SemanticLabelType.HUMAN) return null
        val q = anchor.transform.rotation.toQuat()
        val p = anchor.transform.position
        val points = anchor.vertices.map { v -> q.rotateVector(v).let { (it.x + p.x) to (it.z + p.z) } }
        var best: IslandLayout.Wall? = null
        var bestLength = MIN_WALL_LENGTH
        for (i in points.indices) for (j in i + 1 until points.size) {
            val (ax, az) = points[i]
            val (bx, bz) = points[j]
            val length = hypot(bx - ax, bz - az)
            if (length > bestLength) {
                bestLength = length
                best = IslandLayout.Wall(ax, az, bx, bz)
            }
        }
        return best
    }
}
