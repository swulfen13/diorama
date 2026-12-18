package com.diorama.app.content

import com.diorama.app.scene.IslandLayout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Stage id of the hologram island (Full Space). */
const val ISLAND_STAGE = "Island"

/**
 * Shared state of the hologram island: whether it should be open, its zoom and its turn. The main window's
 * controls, the island's own gestures and the debug broadcast all change it; the island follows.
 */
object IslandState {
    /** True when the island (Stage) should be open; the main window opens or closes the Stage to match. */
    val wanted = MutableStateFlow(false)

    /** True while the island's content is on screen. */
    val shown = MutableStateFlow(false)

    /** True while the main window is minimized because the island's console replaces it. */
    val mainHidden = MutableStateFlow(false)

    /** Zoom factor, see [IslandLayout]: 1 = table-sized hologram, [IslandLayout.WALK_IN_ZOOM] = walk-in size. */
    val zoom = MutableStateFlow(1f)

    /** Where the island floats on the floor plan: straight ahead, or moved aside when a wall is in the way. */
    val spot = MutableStateFlow(IslandLayout.HOME)

    /** Turn of the island around its vertical axis, in degrees. */
    val yaw = MutableStateFlow(0f)

    /**
     * Where the user put the console by dragging its handle (Stage space), or null while it stands at its
     * automatic place in front of the island. A placed console stays there when the island is zoomed or turned.
     */
    val consolePin = MutableStateFlow<IslandLayout.PanelPose?>(null)

    /** True while the console is folded to a small bar (date, Play, unfold). */
    val consoleCollapsed = MutableStateFlow(false)

    /** Moves the console by a hand drag of ([dx], [dy], [dz]) meters, starting from [current] if it was not placed yet. */
    fun moveConsole(current: IslandLayout.PanelPose, dx: Float, dy: Float, dz: Float) =
        consolePin.update { IslandLayout.movedConsole(it ?: current, dx, dy, dz) }

    fun zoomBy(factor: Float) = zoom.update { IslandLayout.clampZoom(it * factor) }

    fun turnBy(degrees: Float) = yaw.update { IslandLayout.wrapYaw(it + degrees) }

    /** Toggles between the table-sized hologram and walking into the scene. */
    fun toggleWalkIn() = zoom.update { if (it >= IslandLayout.WALK_IN_ZOOM) 1f else IslandLayout.WALK_IN_ZOOM }

    fun reset() {
        zoom.value = 1f
        yaw.value = 0f
        consolePin.value = null
        consoleCollapsed.value = false
    }
}
