package de.entencenter.mobile

import android.app.Application
import de.entencenter.core.data.repository.EntenCenterRepository

class EntenCenterMobileApp : Application() {
    val repository: EntenCenterRepository by lazy {
        EntenCenterRepository()
    }
}
