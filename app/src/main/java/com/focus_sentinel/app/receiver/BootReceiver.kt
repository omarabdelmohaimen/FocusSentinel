package com.focus_sentinel.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.focus_sentinel.app.service.MonitoringService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // On boot, restore any in-progress session state. We do NOT auto-restart the camera
        // without user consent; we restore the session snapshot so the user can resume.
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == "android.intent.action.MY_PACKAGE_REPLACED") {
            // Session restoration is handled by the UI layer on next launch.
        }
    }
}
