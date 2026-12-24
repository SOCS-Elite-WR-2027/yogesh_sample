package com.chittrack.app

import android.app.Application
import com.chittrack.app.data.local.ChitTrackDatabase
import com.chittrack.app.data.repository.ChitTrackRepository

class ChitTrackApp : Application() {
    val database: ChitTrackDatabase by lazy { ChitTrackDatabase.getInstance(this) }
    val repository: ChitTrackRepository by lazy { ChitTrackRepository(database) }
}
