package com.shift.app

import android.app.Application
import org.maplibre.android.MapLibre

class ShiftApp : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { MapLibre.getInstance(this) }
    }
}
