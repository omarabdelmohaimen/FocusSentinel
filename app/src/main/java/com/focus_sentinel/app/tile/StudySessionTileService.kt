package com.focus_sentinel.app.tile

import android.service.quicksettings.TileService
import com.focus_sentinel.app.service.MonitoringService

class StudySessionTileService : TileService() {
    override fun onStart() {
        super.onStart()
        // Launch the focus session activity
        val intent = Intent(this, com.focus_sentinel.app.ui.session.FocusSessionActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivityAndCollapse(intent)
    }
}
