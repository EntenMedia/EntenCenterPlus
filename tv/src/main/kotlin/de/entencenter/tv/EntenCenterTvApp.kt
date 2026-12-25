package de.entencenter.tv

import android.app.Application
import de.entencenter.core.data.repository.EntenCenterRepository

class EntenCenterTvApp : Application() {
    val repository: EntenCenterRepository by lazy {
        EntenCenterRepository()
    }
}
