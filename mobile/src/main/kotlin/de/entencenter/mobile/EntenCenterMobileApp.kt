package de.entencenter.mobile

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class EntenCenterMobileApp : Application() {
    override fun onCreate() {
        super.onCreate()
    }
}
