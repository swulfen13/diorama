package com.diorama.app.platform

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import com.diorama.app.content.FigureVoice
import com.diorama.app.content.IslandState
import com.diorama.app.content.RoomWalls
import com.diorama.app.content.NarratorTour
import com.diorama.app.content.PlanStore
import com.diorama.app.content.SelectionState
import com.diorama.app.content.TimelineState
import com.pico.spatial.ui.foundation.dsl.launch
import com.diorama.app.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FigureVoice.start(this)
        launch(::mainApp)
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) registerDebugTimeline()
    }

    /**
     * Debug builds only: set the timeline, the selection or ask a question from adb, for screenshots without hand input.
     * `adb shell am broadcast -a com.diorama.app.SET_TIMELINE -p com.diorama.app --ef t 2.5`
     * `adb shell am broadcast -a com.diorama.app.SELECT -p com.diorama.app --es id mc_lifeboat`
     * `adb shell am broadcast -a com.diorama.app.ASK -p com.diorama.app --es q "pompeii"` (asks a question)
     * `adb shell am broadcast -a com.diorama.app.TOUR -p com.diorama.app --es action start` (or `stop`: narrator tour)
     * `adb shell am broadcast -a com.diorama.app.ISLAND -p com.diorama.app --es action open` (or `close`; or
     *  `--ef zoom 2 --ef yaw 90`: hologram island)
     */
    private fun registerDebugTimeline() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    ACTION_SET_TIMELINE -> TimelineState.position.value = intent.getFloatExtra("t", 0f)
                    ACTION_SELECT -> SelectionState.selectedId.value = intent.getStringExtra("id")
                    ACTION_ASK -> intent.getStringExtra("q")?.let { PlanStore.ask(context, it) }
                    ACTION_ISLAND -> {
                        when (intent.getStringExtra("action")) {
                            "open" -> IslandState.wanted.value = true
                            "close" -> IslandState.wanted.value = false
                        }
                        if (intent.hasExtra("zoom")) IslandState.zoom.value = com.diorama.app.scene.IslandLayout.clampZoom(intent.getFloatExtra("zoom", 1f))
                        if (intent.hasExtra("yaw")) IslandState.yaw.value = com.diorama.app.scene.IslandLayout.wrapYaw(intent.getFloatExtra("yaw", 0f))
                        // A test wall across the view, wall_z meters ahead (wall_half wide each side); wall_z <= 0 clears.
                        if (intent.hasExtra("wall_z")) {
                            val z = intent.getFloatExtra("wall_z", 0f)
                            val half = intent.getFloatExtra("wall_half", 3f)
                            RoomWalls.testWalls.value =
                                if (z > 0f) listOf(com.diorama.app.scene.IslandLayout.Wall(-half, -z, half, -z)) else emptyList()
                        }
                        when (intent.getStringExtra("console")) {
                            "fold" -> IslandState.consoleCollapsed.value = true
                            "unfold" -> IslandState.consoleCollapsed.value = false
                            "home" -> IslandState.consolePin.value = null
                        }
                        if (intent.hasExtra("console_dx") || intent.hasExtra("console_dy") || intent.hasExtra("console_dz")) {
                            val layout = com.diorama.app.scene.IslandLayout
                            IslandState.moveConsole(
                                layout.consolePose(IslandState.zoom.value, IslandState.spot.value),
                                intent.getFloatExtra("console_dx", 0f),
                                intent.getFloatExtra("console_dy", 0f),
                                intent.getFloatExtra("console_dz", 0f),
                            )
                        }
                    }
                    ACTION_TOUR -> when (intent.getStringExtra("action")) {
                        "stop" -> NarratorTour.stop("debug broadcast")
                        else -> NarratorTour.startCurrent(context)
                    }
                }
            }
        }
        val filter = IntentFilter(ACTION_SET_TIMELINE).apply {
            addAction(ACTION_SELECT)
            addAction(ACTION_ASK)
            addAction(ACTION_TOUR)
            addAction(ACTION_ISLAND)
        }
        registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
    }

    private companion object {
        const val ACTION_SET_TIMELINE = "com.diorama.app.SET_TIMELINE"
        const val ACTION_SELECT = "com.diorama.app.SELECT"
        const val ACTION_ASK = "com.diorama.app.ASK"
        const val ACTION_TOUR = "com.diorama.app.TOUR"
        const val ACTION_ISLAND = "com.diorama.app.ISLAND"
    }
}
