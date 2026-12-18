package com.diorama.app.platform

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import com.diorama.app.content.FigureVoice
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
     */
    private fun registerDebugTimeline() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    ACTION_SET_TIMELINE -> TimelineState.position.value = intent.getFloatExtra("t", 0f)
                    ACTION_SELECT -> SelectionState.selectedId.value = intent.getStringExtra("id")
                    ACTION_ASK -> intent.getStringExtra("q")?.let { PlanStore.ask(context, it) }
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
        }
        registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
    }

    private companion object {
        const val ACTION_SET_TIMELINE = "com.diorama.app.SET_TIMELINE"
        const val ACTION_SELECT = "com.diorama.app.SELECT"
        const val ACTION_ASK = "com.diorama.app.ASK"
        const val ACTION_TOUR = "com.diorama.app.TOUR"
    }
}
