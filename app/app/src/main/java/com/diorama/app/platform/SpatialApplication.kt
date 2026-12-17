package com.diorama.app.platform

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import com.diorama.app.content.SelectionState
import com.diorama.app.content.TimelineState
import com.pico.spatial.ui.foundation.dsl.launch
import com.diorama.app.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) registerDebugTimeline()
    }

    /**
     * Debug builds only: set the timeline or the selection from adb, for screenshots without hand input.
     * `adb shell am broadcast -a com.diorama.app.SET_TIMELINE -p com.diorama.app --ef t 2.5`
     * `adb shell am broadcast -a com.diorama.app.SELECT -p com.diorama.app --es id mc_lifeboat`
     */
    private fun registerDebugTimeline() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    ACTION_SET_TIMELINE -> TimelineState.position.value = intent.getFloatExtra("t", 0f)
                    ACTION_SELECT -> SelectionState.selectedId.value = intent.getStringExtra("id")
                }
            }
        }
        val filter = IntentFilter(ACTION_SET_TIMELINE).apply { addAction(ACTION_SELECT) }
        registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
    }

    private companion object {
        const val ACTION_SET_TIMELINE = "com.diorama.app.SET_TIMELINE"
        const val ACTION_SELECT = "com.diorama.app.SELECT"
    }
}
